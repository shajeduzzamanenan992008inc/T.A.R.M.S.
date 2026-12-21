package com.tarms.app.networking.webrtc

import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjection
import com.tarms.app.domain.model.WebRtcIceServerConfig
import com.tarms.app.domain.model.WebRtcPeerConnectionState
import dagger.hilt.android.qualifiers.ApplicationContext
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.ScreenCapturerAndroid
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoCapturer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

data class CaptureProfile(
    val width: Int = 720,
    val height: Int = 1280,
    val fps: Int = 15,
)

data class LocalIceCandidatePayload(
    val sdpMid: String,
    val sdpMLineIndex: Int,
    val candidate: String,
)

interface WebRtcMediaCallbacks {
    fun onLocalOfferCreated(offerSdp: String)
    fun onLocalIceCandidate(candidate: LocalIceCandidatePayload)
    fun onPeerConnectionStateChanged(state: WebRtcPeerConnectionState)
    fun onError(message: String)
    fun onProjectionStopped()
}

/**
 * Abstracts the native WebRTC media engine (`MediaProjection` → `VirtualDisplay` →
 * hardware/software video encoder → `VideoTrack` → `PeerConnection`) so lifecycle,
 * consent, error, reconnect, and cleanup invariants can be thoroughly unit tested.
 */
interface WebRtcMediaBackend {
    fun startCaptureAndCreateOffer(
        projectionData: Intent,
        iceServers: List<WebRtcIceServerConfig>,
        profile: CaptureProfile,
        callbacks: WebRtcMediaCallbacks,
    )

    fun applyRemoteAnswer(answerSdp: String): Boolean
    fun addRemoteIceCandidate(candidate: LocalIceCandidatePayload): Boolean
    fun restartIce(): Boolean
    fun stopAndRelease()
}

/**
 * Production native Android WebRTC backend backed by `io.getstream:stream-webrtc-android:1.3.10`.
 *
 * Pipeline:
 * MediaProjection consent Intent → [ScreenCapturerAndroid] (creates Android VirtualDisplay) →
 * [SurfaceTextureHelper] → [VideoSource] (`isScreencast = true`) → [DefaultVideoEncoderFactory]
 * (VP8 / H.264) → [VideoTrack] → [PeerConnection] (Unified Plan, STUN/TURN ICE).
 *
 * Security & privacy invariants:
 * - Zero disk recording; frames never touch storage or the AI command interpreter.
 * - Requires a fresh owner-granted `MediaProjection` Intent per session.
 * - Releases VirtualDisplay, encoder, PeerConnection, and EGL resources deterministically on stop.
 */
@Singleton
class AndroidWebRtcMediaBackend @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : WebRtcMediaBackend {

    private val initialized = AtomicBoolean(false)
    private val lock = Any()

    private var eglBase: EglBase? = null
    private var peerConnectionFactory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null
    private var videoCapturer: VideoCapturer? = null
    private var videoSource: VideoSource? = null
    private var videoTrack: VideoTrack? = null
    private var activeCallbacks: WebRtcMediaCallbacks? = null

    private fun ensureFactoryInitialized(): PeerConnectionFactory {
        if (initialized.compareAndSet(false, true)) {
            val initOptions = PeerConnectionFactory.InitializationOptions
                .builder(context.applicationContext)
                .setEnableInternalTracer(false)
                .createInitializationOptions()
            PeerConnectionFactory.initialize(initOptions)
        }
        val existingEgl = eglBase ?: EglBase.create().also { eglBase = it }
        val existingFactory = peerConnectionFactory
        if (existingFactory != null) return existingFactory

        val encoderFactory = DefaultVideoEncoderFactory(
            existingEgl.eglBaseContext,
            /* enableIntelVp8Encoder = */ true,
            /* enableH264HighProfile = */ false,
        )
        val decoderFactory = DefaultVideoDecoderFactory(existingEgl.eglBaseContext)
        return PeerConnectionFactory.builder()
            .setVideoEncoderFactory(encoderFactory)
            .setVideoDecoderFactory(decoderFactory)
            .createPeerConnectionFactory()
            .also { peerConnectionFactory = it }
    }

    override fun startCaptureAndCreateOffer(
        projectionData: Intent,
        iceServers: List<WebRtcIceServerConfig>,
        profile: CaptureProfile,
        callbacks: WebRtcMediaCallbacks,
    ) {
        synchronized(lock) {
            stopAndReleaseLocked()
            activeCallbacks = callbacks
            callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.INITIALIZING)

            try {
                val factory = ensureFactoryInitialized()
                val egl = eglBase ?: throw IllegalStateException("EGL context failed to initialize.")

                val projectionCallback = object : MediaProjection.Callback() {
                    override fun onStop() {
                        val cb = activeCallbacks
                        stopAndRelease()
                        cb?.onProjectionStopped()
                    }
                }

                // ScreenCapturerAndroid creates the real VirtualDisplay inside WebRTC using the
                // owner-consented MediaProjection Intent and stops immediately on system revoke.
                val capturer = ScreenCapturerAndroid(projectionData, projectionCallback)
                val helper = SurfaceTextureHelper.create("TarmsScreenCapture", egl.eglBaseContext)
                    ?: throw IllegalStateException("Failed to create SurfaceTextureHelper.")
                val source = factory.createVideoSource(/* isScreencast = */ true)

                capturer.initialize(helper, context.applicationContext, source.capturerObserver)
                capturer.startCapture(profile.width, profile.height, profile.fps)

                val track = factory.createVideoTrack(VIDEO_TRACK_ID, source).apply {
                    setEnabled(true)
                }

                videoCapturer = capturer
                surfaceTextureHelper = helper
                videoSource = source
                videoTrack = track

                callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.CAPTURING)

                val rtcIceServers = iceServers.flatMap { server ->
                    server.urls.filter { it.isNotBlank() }.map { url ->
                        val builder = PeerConnection.IceServer.builder(url)
                        if (server.username.isNotBlank()) builder.setUsername(server.username)
                        if (server.credential.isNotBlank()) builder.setPassword(server.credential)
                        builder.createIceServer()
                    }
                }.ifEmpty {
                    listOf(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer())
                }

                val rtcConfig = PeerConnection.RTCConfiguration(rtcIceServers).apply {
                    sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
                    continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
                }

                val pc = factory.createPeerConnection(
                    rtcConfig,
                    object : PeerConnection.Observer {
                        override fun onSignalingChange(newState: PeerConnection.SignalingState?) = Unit
                        override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                            when (newState) {
                                PeerConnection.IceConnectionState.CONNECTED,
                                PeerConnection.IceConnectionState.COMPLETED,
                                -> callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.CONNECTED)
                                PeerConnection.IceConnectionState.DISCONNECTED ->
                                    callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.RECONNECTING)
                                PeerConnection.IceConnectionState.FAILED ->
                                    callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.FAILED)
                                PeerConnection.IceConnectionState.CLOSED ->
                                    callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.CLOSED)
                                else -> Unit
                            }
                        }

                        override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
                        override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) = Unit

                        override fun onIceCandidate(candidate: IceCandidate?) {
                            if (candidate != null) {
                                callbacks.onLocalIceCandidate(
                                    LocalIceCandidatePayload(
                                        sdpMid = candidate.sdpMid ?: "0",
                                        sdpMLineIndex = candidate.sdpMLineIndex,
                                        candidate = candidate.sdp,
                                    ),
                                )
                            }
                        }

                        override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
                        override fun onAddStream(stream: MediaStream?) = Unit
                        override fun onRemoveStream(stream: MediaStream?) = Unit
                        override fun onDataChannel(dataChannel: DataChannel?) = Unit
                        override fun onRenegotiationNeeded() = Unit
                        override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) = Unit
                        override fun onTrack(transceiver: RtpTransceiver?) = Unit

                        override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {
                            when (newState) {
                                PeerConnection.PeerConnectionState.CONNECTING ->
                                    callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.NEGOTIATING)
                                PeerConnection.PeerConnectionState.CONNECTED ->
                                    callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.CONNECTED)
                                PeerConnection.PeerConnectionState.DISCONNECTED ->
                                    callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.RECONNECTING)
                                PeerConnection.PeerConnectionState.FAILED ->
                                    callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.FAILED)
                                PeerConnection.PeerConnectionState.CLOSED ->
                                    callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.CLOSED)
                                else -> Unit
                            }
                        }
                    },
                ) ?: throw IllegalStateException("PeerConnection creation failed.")

                peerConnection = pc
                pc.addTransceiver(
                    track,
                    RtpTransceiver.RtpTransceiverInit(RtpTransceiver.RtpTransceiverDirection.SEND_ONLY),
                )

                callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.NEGOTIATING)
                val constraints = MediaConstraints().apply {
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "false"))
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
                }

                pc.createOffer(
                    object : SdpObserver {
                        override fun onCreateSuccess(sdp: SessionDescription?) {
                            if (sdp == null || sdp.description.isBlank()) {
                                callbacks.onError("WebRTC produced an empty SDP offer.")
                                callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.FAILED)
                                return
                            }
                            pc.setLocalDescription(
                                object : SdpObserver {
                                    override fun onCreateSuccess(p0: SessionDescription?) = Unit
                                    override fun onSetSuccess() {
                                        callbacks.onLocalOfferCreated(sdp.description)
                                    }
                                    override fun onCreateFailure(error: String?) = Unit
                                    override fun onSetFailure(error: String?) {
                                        callbacks.onError("Failed to set local SDP description: ${error ?: "unknown"}")
                                        callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.FAILED)
                                    }
                                },
                                sdp,
                            )
                        }

                        override fun onSetSuccess() = Unit
                        override fun onCreateFailure(error: String?) {
                            callbacks.onError("Failed to create WebRTC SDP offer: ${error ?: "unknown"}")
                            callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.FAILED)
                        }

                        override fun onSetFailure(error: String?) = Unit
                    },
                    constraints,
                )
            } catch (e: Exception) {
                val msg = e.message ?: "Failed to initialize WebRTC screen capture pipeline."
                stopAndReleaseLocked()
                callbacks.onError(msg)
                callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.FAILED)
            }
        }
    }

    override fun applyRemoteAnswer(answerSdp: String): Boolean {
        synchronized(lock) {
            val pc = peerConnection ?: return false
            if (answerSdp.isBlank() || !answerSdp.contains("v=0")) return false
            return runCatching {
                val desc = SessionDescription(SessionDescription.Type.ANSWER, answerSdp)
                pc.setRemoteDescription(
                    object : SdpObserver {
                        override fun onCreateSuccess(p0: SessionDescription?) = Unit
                        override fun onSetSuccess() = Unit
                        override fun onCreateFailure(error: String?) = Unit
                        override fun onSetFailure(error: String?) {
                            activeCallbacks?.onError("Failed to set remote SDP answer: ${error ?: "unknown"}")
                            activeCallbacks?.onPeerConnectionStateChanged(WebRtcPeerConnectionState.FAILED)
                        }
                    },
                    desc,
                )
                true
            }.getOrDefault(false)
        }
    }

    override fun addRemoteIceCandidate(candidate: LocalIceCandidatePayload): Boolean {
        synchronized(lock) {
            val pc = peerConnection ?: return false
            if (candidate.candidate.isBlank()) return false
            return runCatching {
                pc.addIceCandidate(
                    IceCandidate(
                        candidate.sdpMid,
                        candidate.sdpMLineIndex,
                        candidate.candidate,
                    ),
                )
            }.getOrDefault(false)
        }
    }

    override fun restartIce(): Boolean {
        synchronized(lock) {
            val pc = peerConnection ?: return false
            return runCatching {
                pc.restartIce()
                true
            }.getOrDefault(false)
        }
    }

    override fun stopAndRelease() {
        synchronized(lock) {
            stopAndReleaseLocked()
        }
    }

    private fun stopAndReleaseLocked() {
        activeCallbacks = null
        runCatching { videoCapturer?.stopCapture() }
        runCatching { videoCapturer?.dispose() }
        videoCapturer = null

        runCatching { videoTrack?.setEnabled(false) }
        runCatching { videoTrack?.dispose() }
        videoTrack = null

        runCatching { videoSource?.dispose() }
        videoSource = null

        runCatching { surfaceTextureHelper?.dispose() }
        surfaceTextureHelper = null

        runCatching { peerConnection?.close() }
        runCatching { peerConnection?.dispose() }
        peerConnection = null

        runCatching { peerConnectionFactory?.dispose() }
        peerConnectionFactory = null

        runCatching { eglBase?.release() }
        eglBase = null
    }

    companion object {
        const val VIDEO_TRACK_ID = "tarms-screen-video-0"
    }
}
