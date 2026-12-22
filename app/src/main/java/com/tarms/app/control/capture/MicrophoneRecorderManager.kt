package com.tarms.app.control.capture

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import androidx.core.net.toUri
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.tarms.app.core.common.TimeProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

data class MicrophoneRecorderState(
    val micPermissionGranted: Boolean = false,
    val hasMicrophoneHardware: Boolean = true,
    val isRecording: Boolean = false,
    val isPlaying: Boolean = false,
    val inputLevel: Float = 0f,
    val durationMs: Long = 0L,
    val lastClipUri: String? = null,
    val lastClipName: String? = null,
    val lastStatus: String = "Ready for foreground microphone check and voice clip recording (max 15s).",
    val lastError: String? = null,
)

/**
 * Owner-initiated foreground microphone hardware tester & short WAV recorder/player.
 * Uses [AudioRecord] directly (works even when Google SpeechRecognizer is unavailable on
 * emulators or de-Googled devices). Always stops cleanly on pause, stop, or dispose.
 */
@Singleton
class MicrophoneRecorderManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val timeProvider: TimeProvider,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutableState = MutableStateFlow(
        MicrophoneRecorderState(
            micPermissionGranted = hasMicPermission(),
            hasMicrophoneHardware = detectMicHardware(),
        ),
    )
    val state: StateFlow<MicrophoneRecorderState> = mutableState.asStateFlow()

    private val recordingFlag = AtomicBoolean(false)
    private var recordingJob: Job? = null
    @Volatile
    private var mediaPlayer: MediaPlayer? = null
    @Volatile
    private var lastClipFile: File? = null

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun detectMicHardware(): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)

    fun refreshPermissions() {
        mutableState.value = mutableState.value.copy(
            micPermissionGranted = hasMicPermission(),
            hasMicrophoneHardware = detectMicHardware(),
        )
    }

    fun onMicPermissionResult(granted: Boolean) {
        mutableState.value = mutableState.value.copy(
            micPermissionGranted = granted && hasMicPermission(),
            lastStatus = if (granted) {
                "Microphone permission granted. Tap Record / Test Mic to verify live input."
            } else {
                "Microphone permission denied. Grant RECORD_AUDIO to test or record audio."
            },
            lastError = if (granted) null else "RECORD_AUDIO permission was denied.",
        )
    }

    fun startRecording() {
        if (recordingFlag.get()) return
        stopPlayback()

        if (!detectMicHardware()) {
            mutableState.value = mutableState.value.copy(
                hasMicrophoneHardware = false,
                lastError = "No microphone hardware detected on this device.",
                lastStatus = "Microphone unavailable.",
            )
            return
        }
        if (!hasMicPermission()) {
            mutableState.value = mutableState.value.copy(
                micPermissionGranted = false,
                lastError = "Microphone permission is required before recording.",
                lastStatus = "Grant microphone access to test live input.",
            )
            return
        }

        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuffer <= 0) {
            mutableState.value = mutableState.value.copy(
                lastError = "Device does not support 16kHz mono PCM recording.",
                lastStatus = "Microphone configuration failed.",
            )
            return
        }

        val bufferSize = maxOf(minBuffer * 2, SAMPLE_RATE_HZ / 5 * 2)
        val audioRecord = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
            )
        } catch (e: SecurityException) {
            mutableState.value = mutableState.value.copy(
                micPermissionGranted = false,
                lastError = e.message ?: "Microphone permission denied by Android.",
                lastStatus = "Microphone permission required.",
            )
            return
        } catch (e: Exception) {
            mutableState.value = mutableState.value.copy(
                lastError = e.message ?: "Unable to initialize AudioRecord.",
                lastStatus = "Microphone initialization failed.",
            )
            return
        }

        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { audioRecord.release() }
            mutableState.value = mutableState.value.copy(
                lastError = "Microphone hardware could not be initialized (it may be busy).",
                lastStatus = "Microphone busy or unavailable.",
            )
            return
        }

        val dir = File(context.cacheDir, CAPTURES_DIR).apply { mkdirs() }
        val fileName = "TARMS_MIC_${timestampSlug()}.wav"
        val outFile = File(dir, fileName)

        recordingFlag.set(true)
        mutableState.value = mutableState.value.copy(
            micPermissionGranted = true,
            isRecording = true,
            inputLevel = 0f,
            durationMs = 0L,
            lastStatus = "Recording foreground audio check… speak into the microphone.",
            lastError = null,
        )

        recordingJob = scope.launch {
            var totalAudioBytes = 0L
            val startedAtMs = timeProvider.nowEpochMs()
            var raf: RandomAccessFile? = null
            var failedMessage: String? = null
            var peakRms = 0f

            try {
                raf = RandomAccessFile(outFile, "rw")
                raf.setLength(0L)
                raf.write(ByteArray(WAV_HEADER_SIZE))

                audioRecord.startRecording()
                val readBuffer = ShortArray(bufferSize / 2)
                val byteBuffer = ByteBuffer.allocate(readBuffer.size * 2).order(ByteOrder.LITTLE_ENDIAN)

                while (recordingFlag.get()) {
                    val elapsedMs = (timeProvider.nowEpochMs() - startedAtMs).coerceAtLeast(0L)
                    if (elapsedMs >= MAX_DURATION_MS) {
                        recordingFlag.set(false)
                        break
                    }
                    val samplesRead = audioRecord.read(readBuffer, 0, readBuffer.size)
                    if (samplesRead > 0) {
                        var sumSquares = 0.0
                        byteBuffer.clear()
                        for (i in 0 until samplesRead) {
                            val s = readBuffer[i]
                            byteBuffer.putShort(s)
                            sumSquares += s.toDouble() * s.toDouble()
                        }
                        raf.write(byteBuffer.array(), 0, samplesRead * 2)
                        totalAudioBytes += samplesRead * 2L

                        val rms = sqrt(sumSquares / samplesRead).toFloat()
                        val normalized = ((rms / Short.MAX_VALUE) * 3.8f).coerceIn(0f, 1f)
                        if (normalized > peakRms) peakRms = normalized

                        mutableState.value = mutableState.value.copy(
                            inputLevel = normalized,
                            durationMs = elapsedMs,
                        )
                    } else if (samplesRead < 0) {
                        failedMessage = "AudioRecord read error code: $samplesRead"
                        break
                    }
                }

                writeWavHeader(
                    raf = raf,
                    totalAudioBytes = totalAudioBytes,
                    sampleRate = SAMPLE_RATE_HZ,
                    channels = 1,
                    bitsPerSample = 16,
                )
            } catch (e: SecurityException) {
                failedMessage = e.message ?: "Microphone access was revoked."
            } catch (e: Exception) {
                failedMessage = e.message ?: "Microphone recording failed."
            } finally {
                recordingFlag.set(false)
                runCatching {
                    if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        audioRecord.stop()
                    }
                }
                runCatching { audioRecord.release() }
                runCatching { raf?.close() }
            }

            val finalDurationMs = (timeProvider.nowEpochMs() - startedAtMs).coerceAtLeast(0L)
            if (failedMessage != null || totalAudioBytes == 0L || !outFile.exists()) {
                runCatching { outFile.delete() }
                mutableState.value = mutableState.value.copy(
                    isRecording = false,
                    inputLevel = 0f,
                    durationMs = finalDurationMs,
                    lastStatus = "Microphone recording did not produce audio.",
                    lastError = failedMessage ?: "No audio samples were received from the microphone.",
                )
            } else {
                val uri = runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                }.getOrNull()
                lastClipFile = outFile
                val signalNote = if (peakRms < 0.02f) {
                    "Clip saved (${formatDuration(finalDurationMs)}). Very low signal detected — check mic or emulator input."
                } else {
                    "Clip saved (${formatDuration(finalDurationMs)}). Microphone input confirmed."
                }
                mutableState.value = mutableState.value.copy(
                    isRecording = false,
                    inputLevel = 0f,
                    durationMs = finalDurationMs,
                    lastClipUri = uri?.toString(),
                    lastClipName = fileName,
                    lastStatus = signalNote,
                    lastError = null,
                )
            }
        }
    }

    fun stopRecording() {
        if (!recordingFlag.get()) return
        recordingFlag.set(false)
        mutableState.value = mutableState.value.copy(
            lastStatus = "Finalizing audio clip…",
        )
    }

    fun togglePlayLastClip() {
        if (mutableState.value.isPlaying) {
            stopPlayback()
            return
        }
        if (recordingFlag.get()) {
            stopRecording()
        }
        val rawUri = mutableState.value.lastClipUri ?: return
        val uri = runCatching { rawUri.toUri() }.getOrNull() ?: return

        stopPlayback()
        try {
            val player = MediaPlayer().apply {
                setDataSource(context, uri)
                setOnCompletionListener {
                    stopPlayback()
                    mutableState.value = mutableState.value.copy(
                        lastStatus = "Finished playing ${mutableState.value.lastClipName ?: "audio clip"}.",
                    )
                }
                setOnErrorListener { _, what, extra ->
                    stopPlayback()
                    mutableState.value = mutableState.value.copy(
                        lastError = "Unable to play recorded clip (code $what/$extra).",
                    )
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            mutableState.value = mutableState.value.copy(
                isPlaying = true,
                lastStatus = "Playing ${mutableState.value.lastClipName ?: "audio clip"}…",
                lastError = null,
            )
        } catch (e: Exception) {
            stopPlayback()
            mutableState.value = mutableState.value.copy(
                lastError = e.message ?: "Unable to play recorded clip.",
            )
        }
    }

    fun stopPlayback() {
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
        if (mutableState.value.isPlaying) {
            mutableState.value = mutableState.value.copy(isPlaying = false)
        }
    }

    fun buildShareClipIntent(): Intent? {
        val rawUri = mutableState.value.lastClipUri ?: return null
        val uri = runCatching { rawUri.toUri() }.getOrNull() ?: return null
        return Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun release() {
        recordingFlag.set(false)
        stopPlayback()
    }

    private fun writeWavHeader(
        raf: RandomAccessFile,
        totalAudioBytes: Long,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
    ) {
        val totalDataLen = totalAudioBytes + 36L
        val byteRate = sampleRate * channels * bitsPerSample / 8L
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val header = ByteBuffer.allocate(WAV_HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN)

        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(totalDataLen.toInt())
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // Subchunk1Size for PCM
        header.putShort(1) // AudioFormat = 1 (PCM)
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate.toInt())
        header.putShort(blockAlign)
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(totalAudioBytes.toInt())

        raf.seek(0L)
        raf.write(header.array())
    }

    private fun timestampSlug(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timeProvider.nowEpochMs()))

    private fun formatDuration(ms: Long): String {
        val seconds = ms / 1000.0
        return String.format(Locale.US, "%.1fs", seconds)
    }

    companion object {
        private const val CAPTURES_DIR = "captures"
        private const val SAMPLE_RATE_HZ = 16_000
        private const val MAX_DURATION_MS = 15_000L
        private const val WAV_HEADER_SIZE = 44
    }
}
