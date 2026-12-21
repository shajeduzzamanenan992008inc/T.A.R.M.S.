package com.tarms.app.presentation.screens.intelligence

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Size
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tarms.app.control.capture.CameraLens
import kotlin.math.abs

/**
 * Full-screen owner-initiated Camera2 preview and capture dialog supporting deterministic
 * Front and Back lens switching without relying on external OEM camera intent extras.
 */
@Composable
fun InAppCameraDialog(
    initialLens: CameraLens,
    hasBackCamera: Boolean,
    hasFrontCamera: Boolean,
    onLensChanged: (CameraLens) -> Unit,
    onPhotoCaptured: (ByteArray, CameraLens) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var activeLens by remember { mutableStateOf(initialLens) }
    var isOpening by remember { mutableStateOf(true) }
    var isCapturing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var pausedByLifecycle by remember { mutableStateOf(false) }

    val canFlip = hasBackCamera && hasFrontCamera

    val controller = remember(context) {
        Camera2SessionController(
            context = context,
            onOpened = {
                isOpening = false
                errorMessage = null
            },
            onError = { msg ->
                isOpening = false
                isCapturing = false
                errorMessage = msg
                onError(msg)
            },
            onJpegCaptured = { bytes, lens ->
                isCapturing = false
                onPhotoCaptured(bytes, lens)
                onDismiss()
            },
        )
    }

    DisposableEffect(lifecycleOwner, controller) {
        controller.startBackgroundThread()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                -> {
                    pausedByLifecycle = true
                    controller.closeCamera()
                }
                Lifecycle.Event.ON_RESUME -> {
                    pausedByLifecycle = false
                    val tv = textureViewRef
                    if (tv != null && tv.isAvailable) {
                        isOpening = true
                        controller.openCamera(tv, activeLens)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.release()
        }
    }

    LaunchedEffect(activeLens, textureViewRef, pausedByLifecycle) {
        val tv = textureViewRef ?: return@LaunchedEffect
        if (!pausedByLifecycle && tv.isAvailable) {
            isOpening = true
            errorMessage = null
            controller.openCamera(tv, activeLens)
        }
    }

    Dialog(
        onDismissRequest = {
            controller.closeCamera()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("in_app_camera_dialog"),
            color = Color.Black,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).apply {
                            textureViewRef = this
                            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                override fun onSurfaceTextureAvailable(
                                    surface: SurfaceTexture,
                                    width: Int,
                                    height: Int,
                                ) {
                                    if (!pausedByLifecycle) {
                                        isOpening = true
                                        controller.openCamera(this@apply, activeLens)
                                    }
                                }

                                override fun onSurfaceTextureSizeChanged(
                                    surface: SurfaceTexture,
                                    width: Int,
                                    height: Int,
                                ) {
                                    controller.configureTransform(this@apply, width, height)
                                }

                                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                    controller.closeCamera()
                                    return true
                                }

                                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("camera_dialog_preview"),
                )

                // Top overlay bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = "${activeLens.label} Camera",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("camera_dialog_lens_label"),
                        )
                    }

                    IconButton(
                        onClick = {
                            controller.closeCamera()
                            onDismiss()
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.55f),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .semantics { contentDescription = "Close camera preview" }
                            .testTag("camera_dialog_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close camera",
                        )
                    }
                }

                // Center loading or error overlay
                when {
                    errorMessage != null -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp)
                                .testTag("camera_dialog_error_banner"),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "Camera Error",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                    isOpening -> {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }

                // Bottom controls bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .navigationBarsPadding()
                        .padding(horizontal = 28.dp, vertical = 20.dp)
                        .align(Alignment.BottomCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Spacer/placeholder keeps shutter centered
                    Box(modifier = Modifier.size(48.dp))

                    // Shutter button
                    FilledIconButton(
                        onClick = {
                            if (!isOpening && !isCapturing && errorMessage == null) {
                                isCapturing = true
                                controller.captureStillPhoto(activeLens)
                            }
                        },
                        enabled = !isOpening && !isCapturing && errorMessage == null,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black,
                            disabledContainerColor = Color.White.copy(alpha = 0.4f),
                        ),
                        modifier = Modifier
                            .size(72.dp)
                            .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .semantics { contentDescription = "Take photo with ${activeLens.label} camera" }
                            .testTag("camera_dialog_shutter_button"),
                    ) {
                        if (isCapturing) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = "Capture photo",
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }

                    // Front / Back Flip button
                    IconButton(
                        onClick = {
                            if (!canFlip || isCapturing) return@IconButton
                            val next = if (activeLens == CameraLens.BACK) CameraLens.FRONT else CameraLens.BACK
                            activeLens = next
                            onLensChanged(next)
                        },
                        enabled = canFlip && !isCapturing,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.55f),
                            contentColor = Color.White,
                            disabledContentColor = Color.White.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .semantics {
                                contentDescription = if (canFlip) {
                                    "Switch to ${if (activeLens == CameraLens.BACK) "front" else "back"} camera"
                                } else {
                                    "Camera switch unavailable"
                                }
                            }
                            .testTag("camera_dialog_flip_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Cameraswitch,
                            contentDescription = "Flip front or back camera",
                        )
                    }
                }
            }
        }
    }
}

private class Camera2SessionController(
    private val context: Context,
    private val onOpened: () -> Unit,
    private val onError: (String) -> Unit,
    private val onJpegCaptured: (ByteArray, CameraLens) -> Unit,
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val mainHandler = Handler(context.mainLooper)

    private var backgroundThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null

    @Volatile
    private var cameraDevice: CameraDevice? = null
    @Volatile
    private var captureSession: CameraCaptureSession? = null
    @Volatile
    private var imageReader: ImageReader? = null
    @Volatile
    private var previewSize: Size = Size(1280, 960)
    @Volatile
    private var sensorOrientation: Int = 90
    @Volatile
    private var currentLens: CameraLens = CameraLens.BACK
    @Volatile
    private var isClosedByHost: Boolean = false

    fun startBackgroundThread() {
        isClosedByHost = false
        if (backgroundThread != null) return
        val thread = HandlerThread("TarmsCamera2Thread").apply { start() }
        backgroundThread = thread
        backgroundHandler = Handler(thread.looper)
    }

    @SuppressLint("MissingPermission")
    fun openCamera(textureView: TextureView, lens: CameraLens) {
        closeCamera()
        isClosedByHost = false
        currentLens = lens
        val manager = cameraManager ?: run {
            postError("Camera service is unavailable on this device.")
            return
        }
        val handler = backgroundHandler ?: run {
            startBackgroundThread()
            backgroundHandler
        } ?: return

        val cameraId = resolveCameraId(manager, lens) ?: run {
            postError("${lens.label} camera is not available on this device.")
            return
        }

        try {
            val characteristics = manager.getCameraCharacteristics(cameraId)
            sensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
            val map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val previewChoices = map?.getOutputSizes(SurfaceTexture::class.java).orEmpty().toList()
            val jpegChoices = map?.getOutputSizes(ImageFormat.JPEG).orEmpty().toList()

            previewSize = chooseOptimalSize(previewChoices, maxWidth = 1280, maxHeight = 960)
            val jpegSize = chooseOptimalSize(jpegChoices, maxWidth = 1920, maxHeight = 1440)

            val reader = ImageReader.newInstance(jpegSize.width, jpegSize.height, ImageFormat.JPEG, 2)
            reader.setOnImageAvailableListener({ ir ->
                val image = runCatching { ir.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                try {
                    val buffer = image.planes[0].buffer
                    val bytes = ByteArray(buffer.remaining())
                    buffer.get(bytes)
                    val capturedLens = currentLens
                    mainHandler.post { onJpegCaptured(bytes, capturedLens) }
                } catch (e: Exception) {
                    postError(e.message ?: "Failed to read captured photo bytes.")
                } finally {
                    image.close()
                }
            }, handler)
            imageReader = reader

            configureTransform(textureView, textureView.width, textureView.height)

            manager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(device: CameraDevice) {
                        if (isClosedByHost) {
                            device.close()
                            return
                        }
                        cameraDevice = device
                        createPreviewSession(device, textureView, reader, handler)
                    }

                    override fun onDisconnected(device: CameraDevice) {
                        device.close()
                        if (cameraDevice === device) cameraDevice = null
                        if (!isClosedByHost) {
                            postError("Camera disconnected.")
                        }
                    }

                    override fun onError(device: CameraDevice, error: Int) {
                        device.close()
                        if (cameraDevice === device) cameraDevice = null
                        postError("Unable to open ${lens.label.lowercase()} camera (error $error).")
                    }
                },
                handler,
            )
        } catch (e: SecurityException) {
            postError(e.message ?: "Camera permission is required.")
        } catch (e: Exception) {
            postError(e.message ?: "Unable to initialize ${lens.label.lowercase()} camera.")
        }
    }

    private fun createPreviewSession(
        device: CameraDevice,
        textureView: TextureView,
        reader: ImageReader,
        handler: Handler,
    ) {
        val surfaceTexture = textureView.surfaceTexture ?: run {
            postError("Preview surface is not ready.")
            return
        }
        surfaceTexture.setDefaultBufferSize(previewSize.width, previewSize.height)
        val previewSurface = Surface(surfaceTexture)

        try {
            val previewRequestBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(previewSurface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
            }

            @Suppress("DEPRECATION")
            device.createCaptureSession(
                listOf(previewSurface, reader.surface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        if (isClosedByHost || cameraDevice == null) {
                            runCatching { session.close() }
                            return
                        }
                        captureSession = session
                        runCatching {
                            session.setRepeatingRequest(previewRequestBuilder.build(), null, handler)
                            mainHandler.post { onOpened() }
                        }.onFailure { err ->
                            postError(err.message ?: "Failed to start camera preview.")
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        postError("Failed to configure camera preview session.")
                    }
                },
                handler,
            )
        } catch (e: Exception) {
            postError(e.message ?: "Failed to create camera preview session.")
        }
    }

    fun captureStillPhoto(lens: CameraLens) {
        val device = cameraDevice ?: run {
            postError("Camera is not ready yet.")
            return
        }
        val session = captureSession ?: run {
            postError("Camera session is not ready yet.")
            return
        }
        val reader = imageReader ?: run {
            postError("Image capture buffer is unavailable.")
            return
        }
        val handler = backgroundHandler ?: return

        try {
            val builder = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                addTarget(reader.surface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(CaptureRequest.JPEG_ORIENTATION, computeJpegOrientation(lens))
            }
            session.capture(builder.build(), null, handler)
        } catch (e: Exception) {
            postError(e.message ?: "Failed to capture photo.")
        }
    }

    fun configureTransform(textureView: TextureView, viewWidth: Int, viewHeight: Int) {
        if (viewWidth <= 0 || viewHeight <= 0) return
        val rotation = currentDisplayRotation()
        val matrix = Matrix()
        val viewRect = RectF(0f, 0f, viewWidth.toFloat(), viewHeight.toFloat())
        val bufferRect = RectF(0f, 0f, previewSize.height.toFloat(), previewSize.width.toFloat())
        val centerX = viewRect.centerX()
        val centerY = viewRect.centerY()

        if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) {
            bufferRect.offset(centerX - bufferRect.centerX(), centerY - bufferRect.centerY())
            matrix.setRectToRect(viewRect, bufferRect, Matrix.ScaleToFit.FILL)
            val scale = maxOf(
                viewHeight.toFloat() / previewSize.height,
                viewWidth.toFloat() / previewSize.width,
            )
            matrix.postScale(scale, scale, centerX, centerY)
            matrix.postRotate((90 * (rotation - 2)).toFloat(), centerX, centerY)
        } else if (rotation == Surface.ROTATION_180) {
            matrix.postRotate(180f, centerX, centerY)
        }
        mainHandler.post { textureView.setTransform(matrix) }
    }

    fun closeCamera() {
        isClosedByHost = true
        runCatching { captureSession?.close() }
        captureSession = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        runCatching { imageReader?.close() }
        imageReader = null
    }

    fun release() {
        closeCamera()
        backgroundThread?.quitSafely()
        runCatching { backgroundThread?.join(500L) }
        backgroundThread = null
        backgroundHandler = null
    }

    private fun resolveCameraId(manager: CameraManager, lens: CameraLens): String? {
        val targetFacing = if (lens == CameraLens.FRONT) {
            CameraCharacteristics.LENS_FACING_FRONT
        } else {
            CameraCharacteristics.LENS_FACING_BACK
        }
        return runCatching {
            manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == targetFacing
            }
        }.getOrNull()
    }

    private fun chooseOptimalSize(choices: List<Size>, maxWidth: Int, maxHeight: Int): Size {
        if (choices.isEmpty()) return Size(1280, 960)
        val withinBounds = choices.filter { it.width <= maxWidth && it.height <= maxHeight }
        val pool = if (withinBounds.isNotEmpty()) withinBounds else choices
        val targetRatio = 4.0 / 3.0
        return pool.sortedWith(
            compareBy<Size> { abs((it.width.toDouble() / it.height.coerceAtLeast(1)) - targetRatio) }
                .thenByDescending { it.width.toLong() * it.height.toLong() },
        ).first()
    }

    private fun computeJpegOrientation(lens: CameraLens): Int {
        val rotationDegrees = when (currentDisplayRotation()) {
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }
        return if (lens == CameraLens.FRONT) {
            (sensorOrientation + rotationDegrees) % 360
        } else {
            (sensorOrientation - rotationDegrees + 360) % 360
        }
    }

    @Suppress("DEPRECATION")
    private fun currentDisplayRotation(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { context.display?.rotation }.getOrNull() ?: Surface.ROTATION_0
        } else {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
        }
    }

    private fun postError(message: String) {
        mainHandler.post { onError(message) }
    }
}
