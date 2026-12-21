package com.tarms.app.control.capture

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.tarms.app.core.common.TimeProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class CaptureKind(val label: String) {
    SCREENSHOT("Screenshot"),
    CAMERA_PHOTO("Camera Photo"),
}

data class DeviceCaptureState(
    val isCapturingScreenshot: Boolean = false,
    val isCapturingCamera: Boolean = false,
    val cameraPermissionGranted: Boolean = false,
    val hasCameraHardware: Boolean = true,
    val lastCapturedUri: String? = null,
    val lastCapturedLabel: String? = null,
    val lastCapturedKind: CaptureKind? = null,
    val lastCapturedAtEpochMs: Long? = null,
    val lastStatus: String = "Ready for owner-approved screenshot, camera photo, or screen share.",
    val lastError: String? = null,
)

/**
 * Owner-initiated real device capture manager for screenshots (Accessibility API 30+ or
 * MediaProjection single-frame fallback) and camera capture (`TakePicture` + `FileProvider` +
 * MediaStore gallery save). Never uses broad storage permissions or background silent capture.
 */
@Singleton
class DeviceCaptureManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val timeProvider: TimeProvider,
) {
    private val mutableState = MutableStateFlow(
        DeviceCaptureState(
            cameraPermissionGranted = hasCameraPermission(),
            hasCameraHardware = hasCameraHardware(),
        ),
    )
    val state: StateFlow<DeviceCaptureState> = mutableState.asStateFlow()

    @Volatile
    private var pendingCameraFile: File? = null

    @Volatile
    private var pendingCameraUri: Uri? = null

    fun refreshPermissions() {
        mutableState.value = mutableState.value.copy(
            cameraPermissionGranted = hasCameraPermission(),
            hasCameraHardware = hasCameraHardware(),
        )
    }

    fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    fun hasCameraHardware(): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    fun markScreenshotStarted(message: String = "Capturing screen…") {
        mutableState.value = mutableState.value.copy(
            isCapturingScreenshot = true,
            lastStatus = message,
            lastError = null,
        )
    }

    fun markScreenshotFailed(error: String) {
        mutableState.value = mutableState.value.copy(
            isCapturingScreenshot = false,
            lastStatus = "Screenshot failed.",
            lastError = error,
        )
    }

    fun markCameraError(error: String) {
        mutableState.value = mutableState.value.copy(
            isCapturingCamera = false,
            lastStatus = "Camera action failed.",
            lastError = error,
        )
    }

    fun markCameraPermissionResult(granted: Boolean) {
        mutableState.value = mutableState.value.copy(
            cameraPermissionGranted = granted,
            lastStatus = if (granted) {
                "Camera permission granted. Ready to take a photo."
            } else {
                "Camera permission denied. Grant permission to capture photos."
            },
            lastError = if (granted) null else "CAMERA permission was denied.",
        )
    }

    fun createPendingCameraOutputUri(): Uri? {
        if (!hasCameraHardware()) {
            markCameraError("No camera hardware detected on this device.")
            return null
        }
        return try {
            val dir = File(context.cacheDir, CAPTURES_DIR).apply { mkdirs() }
            val timestamp = timestampSlug()
            val file = File(dir, "TARMS_PHOTO_$timestamp.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            pendingCameraFile = file
            pendingCameraUri = uri
            mutableState.value = mutableState.value.copy(
                isCapturingCamera = true,
                lastStatus = "Opening camera for photo capture…",
                lastError = null,
            )
            uri
        } catch (e: Exception) {
            markCameraError(e.message ?: "Unable to prepare camera output file.")
            null
        }
    }

    fun commitPendingCameraPhoto(success: Boolean): Result<Uri> {
        val file = pendingCameraFile
        val cacheUri = pendingCameraUri
        pendingCameraFile = null
        pendingCameraUri = null

        if (!success || file == null || !file.exists() || file.length() == 0L) {
            runCatching { file?.delete() }
            mutableState.value = mutableState.value.copy(
                isCapturingCamera = false,
                lastStatus = "Camera capture cancelled.",
                lastError = if (success) "Camera returned an empty photo file." else null,
            )
            return Result.failure(IllegalStateException("Camera capture cancelled or empty."))
        }

        val displayName = file.name
        return try {
            val savedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveStreamToMediaStore(
                    displayName = displayName,
                    mimeType = "image/jpeg",
                    writeBlock = { out -> file.inputStream().use { it.copyTo(out) } },
                ).also {
                    runCatching { file.delete() }
                }
            } else {
                cacheUri ?: throw IllegalStateException("Missing FileProvider URI.")
            }
            mutableState.value = mutableState.value.copy(
                isCapturingCamera = false,
                lastCapturedUri = savedUri.toString(),
                lastCapturedLabel = displayName,
                lastCapturedKind = CaptureKind.CAMERA_PHOTO,
                lastCapturedAtEpochMs = timeProvider.nowEpochMs(),
                lastStatus = "Photo saved: Pictures/$GALLERY_FOLDER/$displayName",
                lastError = null,
            )
            Result.success(savedUri)
        } catch (e: Exception) {
            // Fallback: keep readable cache URI if MediaStore insert fails on constrained devices
            if (cacheUri != null && file.exists() && file.length() > 0L) {
                mutableState.value = mutableState.value.copy(
                    isCapturingCamera = false,
                    lastCapturedUri = cacheUri.toString(),
                    lastCapturedLabel = displayName,
                    lastCapturedKind = CaptureKind.CAMERA_PHOTO,
                    lastCapturedAtEpochMs = timeProvider.nowEpochMs(),
                    lastStatus = "Photo saved in app cache: $displayName",
                    lastError = null,
                )
                return Result.success(cacheUri)
            }
            val msg = e.message ?: "Unable to save camera photo."
            markCameraError(msg)
            Result.failure(e)
        }
    }

    fun saveBitmapAsScreenshot(bitmap: Bitmap, sourceLabel: String): Result<Uri> {
        val displayName = "TARMS_SCREEN_${timestampSlug()}.png"
        return try {
            val savedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveStreamToMediaStore(
                    displayName = displayName,
                    mimeType = "image/png",
                    writeBlock = { out ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                            throw IllegalStateException("PNG compression failed.")
                        }
                    },
                )
            } else {
                val dir = File(context.cacheDir, CAPTURES_DIR).apply { mkdirs() }
                val file = File(dir, displayName)
                FileOutputStream(file).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        throw IllegalStateException("PNG compression failed.")
                    }
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
            mutableState.value = mutableState.value.copy(
                isCapturingScreenshot = false,
                lastCapturedUri = savedUri.toString(),
                lastCapturedLabel = "$displayName (${bitmap.width}×${bitmap.height})",
                lastCapturedKind = CaptureKind.SCREENSHOT,
                lastCapturedAtEpochMs = timeProvider.nowEpochMs(),
                lastStatus = "Screenshot saved via $sourceLabel: ${bitmap.width}×${bitmap.height}",
                lastError = null,
            )
            Result.success(savedUri)
        } catch (e: Exception) {
            val msg = e.message ?: "Unable to save screenshot."
            markScreenshotFailed(msg)
            Result.failure(e)
        }
    }

    fun buildOpenCameraIntent(): Intent? {
        val pm = context.packageManager
        val candidates = listOf(
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
            Intent(MediaStore.ACTION_IMAGE_CAPTURE),
        )
        for (intent in candidates) {
            if (intent.resolveActivity(pm) != null) {
                return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return null
    }

    fun buildShareCaptureIntent(): Intent? {
        val rawUri = mutableState.value.lastCapturedUri ?: return null
        val uri = runCatching { Uri.parse(rawUri) }.getOrNull() ?: return null
        val mime = if (mutableState.value.lastCapturedKind == CaptureKind.CAMERA_PHOTO) "image/jpeg" else "image/png"
        return Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun buildViewCaptureIntent(): Intent? {
        val rawUri = mutableState.value.lastCapturedUri ?: return null
        val uri = runCatching { Uri.parse(rawUri) }.getOrNull() ?: return null
        val mime = if (mutableState.value.lastCapturedKind == CaptureKind.CAMERA_PHOTO) "image/jpeg" else "image/png"
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun saveStreamToMediaStore(
        displayName: String,
        mimeType: String,
        writeBlock: (java.io.OutputStream) -> Unit,
    ): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$GALLERY_FOLDER")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("MediaStore failed to create image entry.")
        try {
            resolver.openOutputStream(uri)?.use(writeBlock)
                ?: throw IllegalStateException("MediaStore returned null output stream.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val ready = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                resolver.update(uri, ready, null, null)
            }
            return uri
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
    }

    private fun timestampSlug(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timeProvider.nowEpochMs()))

    companion object {
        private const val CAPTURES_DIR = "captures"
        private const val GALLERY_FOLDER = "T.A.R.M.S."
    }
}
