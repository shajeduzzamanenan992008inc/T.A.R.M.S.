package com.tarms.app.presentation.screens.intelligence

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.net.toUri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ScreenShare
import androidx.compose.material.icons.automirrored.outlined.StopScreenShare
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.tarms.app.control.capture.CameraLens
import com.tarms.app.control.capture.DeviceCaptureState
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.formatTimestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dedicated owner-approved Device Capture Hub combining:
 * 1. Live Screen Share (`MediaProjection` + foreground service + WebRTC or local capture)
 * 2. Screenshot (`AccessibilityService.takeScreenshot()` on API 30+ or `MediaProjection` fallback)
 * 3. Camera Photo (`CAMERA` runtime permission + `TakePicture` via `FileProvider` + Open Camera)
 */
@Composable
fun DeviceCaptureSection(
    isScreenSharing: Boolean,
    isScreenSharePending: Boolean,
    isLocalScreenCapture: Boolean,
    screenShareStatus: String,
    screenShareError: String?,
    screenShareFrames: Long,
    screenShareResolution: String?,
    captureState: DeviceCaptureState,
    onRequestScreenShare: () -> Unit,
    onStopScreenShare: () -> Unit,
    onTakeScreenshot: () -> Unit,
    onTakePhoto: () -> Unit,
    onOpenCameraApp: () -> Unit,
    onShareCapture: () -> Unit,
    onViewCapture: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectCameraLens: (CameraLens) -> Unit = {},
) {
    val context = LocalContext.current
    var previewBitmap by remember(captureState.lastCapturedUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(captureState.lastCapturedUri) {
        val rawUri = captureState.lastCapturedUri
        previewBitmap = if (rawUri.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val uri = rawUri.toUri()
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeStream(stream, null, options)
                    }
                }.getOrNull()
            }
        }
    }

    val shareBadge = when {
        isScreenSharing && !isLocalScreenCapture -> "LIVE" to StatusTone.SUCCESS
        isScreenSharing && isLocalScreenCapture -> "LOCAL LIVE" to StatusTone.SUCCESS
        isScreenSharePending -> "STARTING" to StatusTone.INFO
        !screenShareError.isNullOrBlank() -> "ERROR" to StatusTone.ERROR
        else -> "OFF" to StatusTone.NEUTRAL
    }

    TARMSCard(
        highlighted = isScreenSharing,
        modifier = modifier.testTag("ai_control_capture_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TARMSSectionHeader(
                title = "Screen, Screenshot & Camera",
                subtitle = "OWNER-APPROVED MEDIA CAPTURE",
                icon = Icons.Outlined.PhotoCamera,
                modifier = Modifier.weight(1f),
            )
            TARMSStatusIndicator(
                label = shareBadge.first,
                tone = shareBadge.second,
                pulse = isScreenSharing,
            )
        }

        if (screenShareStatus.isNotBlank()) {
            Text(
                text = screenShareStatus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isScreenSharing && (!screenShareResolution.isNullOrBlank() || screenShareFrames > 0L)) {
            KeyValueRow(
                key = "Capture Telemetry",
                value = "${screenShareResolution ?: "Active"} · $screenShareFrames frames",
                monospaceValue = true,
            )
        }
        screenShareError?.takeIf { it.isNotBlank() }?.let { err ->
            Text(
                text = "Screen share error: $err",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("capture_screenshare_error"),
            )
        }

        TARMSActionRow(
            first = { mod ->
                TARMSButton(
                    label = when {
                        isScreenSharing -> "Stop Share"
                        isScreenSharePending -> "Starting…"
                        else -> "Share Screen"
                    },
                    onClick = if (isScreenSharing || isScreenSharePending) onStopScreenShare else onRequestScreenShare,
                    style = if (isScreenSharing) TarmsButtonStyle.DANGER else TarmsButtonStyle.PRIMARY,
                    icon = if (isScreenSharing) {
                        Icons.AutoMirrored.Outlined.StopScreenShare
                    } else {
                        Icons.AutoMirrored.Outlined.ScreenShare
                    },
                    modifier = mod,
                    testTag = "capture_share_screen_button",
                )
            },
            second = { mod ->
                TARMSButton(
                    label = if (captureState.isCapturingScreenshot) "Capturing…" else "Screenshot",
                    onClick = onTakeScreenshot,
                    enabled = !captureState.isCapturingScreenshot,
                    style = TarmsButtonStyle.SECONDARY,
                    icon = Icons.Outlined.Screenshot,
                    modifier = mod,
                    testTag = "capture_screenshot_button",
                )
            },
        )

        if (captureState.hasCameraHardware) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Camera Lens:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilterChip(
                    selected = captureState.selectedLens == CameraLens.BACK,
                    onClick = { onSelectCameraLens(CameraLens.BACK) },
                    enabled = captureState.hasBackCamera,
                    label = { Text("Back") },
                    modifier = Modifier.testTag("capture_lens_back_button"),
                )
                FilterChip(
                    selected = captureState.selectedLens == CameraLens.FRONT,
                    onClick = { onSelectCameraLens(CameraLens.FRONT) },
                    enabled = captureState.hasFrontCamera,
                    label = { Text("Front") },
                    modifier = Modifier.testTag("capture_lens_front_button"),
                )
            }
        }

        TARMSActionRow(
            first = { mod ->
                TARMSButton(
                    label = when {
                        !captureState.hasCameraHardware -> "No Camera"
                        captureState.isCapturingCamera -> "Opening…"
                        captureState.cameraPermissionGranted -> "Take ${captureState.selectedLens.label} Photo"
                        else -> "Allow & Photo"
                    },
                    onClick = onTakePhoto,
                    enabled = captureState.hasCameraHardware && !captureState.isCapturingCamera,
                    style = TarmsButtonStyle.SECONDARY,
                    icon = Icons.Outlined.CameraAlt,
                    modifier = mod,
                    testTag = "capture_take_photo_button",
                )
            },
            second = { mod ->
                TARMSButton(
                    label = "Open Camera",
                    onClick = onOpenCameraApp,
                    enabled = captureState.hasCameraHardware,
                    style = TarmsButtonStyle.SUBTLE,
                    icon = Icons.AutoMirrored.Outlined.OpenInNew,
                    modifier = mod,
                    testTag = "capture_open_camera_button",
                )
            },
        )

        if (captureState.isCapturingScreenshot || captureState.isCapturingCamera) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text(
                    text = captureState.lastStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (captureState.lastStatus.isNotBlank()) {
            Text(
                text = captureState.lastStatus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        captureState.lastError?.takeIf { it.isNotBlank() }?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("capture_error_text"),
            )
        }

        if (!captureState.lastCapturedUri.isNullOrBlank()) {
            val bmp = previewBitmap
            if (bmp != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = captureState.lastCapturedLabel ?: "Captured preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .testTag("capture_preview_image"),
                    )
                }
            }
            captureState.lastCapturedKind?.let { kind ->
                KeyValueRow(
                    key = "Latest ${kind.label}",
                    value = captureState.lastCapturedLabel ?: "Saved",
                )
            }
            captureState.lastCapturedAtEpochMs?.let { ts ->
                KeyValueRow(key = "Captured At", value = formatTimestamp(ts), monospaceValue = true)
            }
            TARMSActionRow(
                first = { mod ->
                    TARMSButton(
                        label = "Share",
                        onClick = onShareCapture,
                        style = TarmsButtonStyle.SECONDARY,
                        icon = Icons.Outlined.Share,
                        modifier = mod,
                        testTag = "capture_share_media_button",
                    )
                },
                second = { mod ->
                    TARMSButton(
                        label = "View",
                        onClick = onViewCapture,
                        style = TarmsButtonStyle.SUBTLE,
                        icon = Icons.AutoMirrored.Outlined.OpenInNew,
                        modifier = mod,
                        testTag = "capture_view_media_button",
                    )
                },
            )
        }
    }
}
