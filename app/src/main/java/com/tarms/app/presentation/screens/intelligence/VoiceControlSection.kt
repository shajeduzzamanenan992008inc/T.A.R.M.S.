package com.tarms.app.presentation.screens.intelligence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tarms.app.R
import com.tarms.app.control.capture.MicrophoneRecorderState
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.voice.VoiceLanguageOption
import com.tarms.app.voice.VoiceSessionState
import com.tarms.app.voice.VoiceUiState
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Interactive Voice Intelligence control card integrated directly into Command Intelligence.
 * All voice transcriptions are routed through the exact same on-device command pipeline
 * used by the text command console below.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceControlSection(
    voiceState: VoiceUiState,
    isCommandRunning: Boolean,
    onRequestMicPermission: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onCancelSession: () -> Unit,
    onRetrySession: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSelectLanguage: (VoiceLanguageOption) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onSpeakResponsesChange: (Boolean) -> Unit,
    onContinuousModeChange: (Boolean) -> Unit,
    onPreferOfflineChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    micRecorderState: MicrophoneRecorderState = MicrophoneRecorderState(),
    onStartMicRecording: () -> Unit = {},
    onStopMicRecording: () -> Unit = {},
    onTogglePlayMicClip: () -> Unit = {},
    onShareMicClip: () -> Unit = {},
) {
    val statusTone = when (voiceState.sessionState) {
        VoiceSessionState.LISTENING -> StatusTone.INFO
        VoiceSessionState.PROCESSING,
        VoiceSessionState.SPEAKING,
        -> StatusTone.SUCCESS
        VoiceSessionState.PERMISSION_REQUIRED -> StatusTone.WARNING
        VoiceSessionState.ERROR,
        VoiceSessionState.UNAVAILABLE,
        -> StatusTone.ERROR
        VoiceSessionState.IDLE -> if (voiceState.recognizerAvailable && voiceState.micPermissionGranted) {
            StatusTone.SUCCESS
        } else {
            StatusTone.WARNING
        }
    }

    TARMSCard(
        highlighted = voiceState.sessionState == VoiceSessionState.LISTENING ||
            voiceState.sessionState == VoiceSessionState.SPEAKING,
        modifier = modifier.testTag("ai_voice_control_card"),
    ) {
        TARMSSectionHeader(
            title = stringResource(R.string.voice_section_title),
            subtitle = stringResource(R.string.voice_section_subtitle),
            icon = if (voiceState.micPermissionGranted) Icons.Outlined.Mic else Icons.Outlined.MicOff,
            trailing = {
                TARMSStatusIndicator(
                    label = voiceState.sessionState.name,
                    tone = statusTone,
                    modifier = Modifier.testTag("voice_session_status_badge"),
                )
            },
        )

        Text(
            text = voiceState.statusNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("voice_status_note"),
        )

        if (!voiceState.micPermissionGranted) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_permission_banner"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.voice_permission_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    val grantDesc = stringResource(R.string.cd_voice_grant_mic)
                    TARMSButton(
                        label = "Grant Microphone Access",
                        onClick = onRequestMicPermission,
                        style = TarmsButtonStyle.PRIMARY,
                        icon = Icons.Outlined.Mic,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = grantDesc },
                        testTag = "voice_grant_mic_button",
                    )
                }
            }
        }

        // Primary session action controls (all ≥ 48.dp via TARMSButton).
        when (voiceState.sessionState) {
            VoiceSessionState.LISTENING -> {
                val normalizedRms = (voiceState.rmsLevel / 10f).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { normalizedRms },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .testTag("voice_rms_indicator"),
                )
                TARMSActionRow(
                    first = { mod ->
                        val stopDesc = stringResource(R.string.cd_voice_stop)
                        TARMSButton(
                            label = "Done Speaking",
                            onClick = onStopListening,
                            style = TarmsButtonStyle.PRIMARY,
                            icon = Icons.Outlined.Stop,
                            modifier = mod.semantics { contentDescription = stopDesc },
                            testTag = "voice_stop_listening_button",
                        )
                    },
                    second = { mod ->
                        val cancelDesc = stringResource(R.string.cd_voice_cancel)
                        TARMSButton(
                            label = "Cancel",
                            onClick = onCancelSession,
                            style = TarmsButtonStyle.DANGER,
                            modifier = mod.semantics { contentDescription = cancelDesc },
                            testTag = "voice_cancel_button",
                        )
                    },
                )
            }
            VoiceSessionState.SPEAKING -> {
                TARMSActionRow(
                    first = { mod ->
                        val stopSpeakDesc = stringResource(R.string.cd_voice_stop_speaking)
                        TARMSButton(
                            label = "Stop Speaking",
                            onClick = onStopSpeaking,
                            style = TarmsButtonStyle.SECONDARY,
                            icon = Icons.AutoMirrored.Outlined.VolumeOff,
                            modifier = mod.semantics { contentDescription = stopSpeakDesc },
                            testTag = "voice_stop_speaking_button",
                        )
                    },
                    second = { mod ->
                        val cancelDesc = stringResource(R.string.cd_voice_cancel)
                        TARMSButton(
                            label = "Cancel Session",
                            onClick = onCancelSession,
                            style = TarmsButtonStyle.DANGER,
                            modifier = mod.semantics { contentDescription = cancelDesc },
                            testTag = "voice_cancel_button",
                        )
                    },
                )
            }
            VoiceSessionState.ERROR -> {
                TARMSActionRow(
                    first = { mod ->
                        val retryDesc = stringResource(R.string.cd_voice_retry)
                        TARMSButton(
                            label = "Retry (${voiceState.retryCount}/${voiceState.maxRetries})",
                            onClick = onRetrySession,
                            style = TarmsButtonStyle.PRIMARY,
                            icon = Icons.Outlined.Refresh,
                            enabled = voiceState.retryCount < voiceState.maxRetries && !isCommandRunning,
                            modifier = mod.semantics { contentDescription = retryDesc },
                            testTag = "voice_retry_button",
                        )
                    },
                    second = { mod ->
                        TARMSButton(
                            label = "Start Fresh",
                            onClick = {
                                if (voiceState.micPermissionGranted) onStartListening() else onRequestMicPermission()
                            },
                            style = TarmsButtonStyle.SECONDARY,
                            enabled = voiceState.recognizerAvailable && !isCommandRunning,
                            modifier = mod,
                            testTag = "voice_start_button",
                        )
                    },
                )
            }
            else -> {
                val startDesc = stringResource(R.string.cd_voice_start)
                TARMSButton(
                    label = when {
                        !voiceState.recognizerAvailable -> "Speech Recognizer Unavailable"
                        !voiceState.micPermissionGranted -> "Enable Mic & Speak"
                        voiceState.sessionState == VoiceSessionState.PROCESSING -> "Processing…"
                        voiceState.continuousModeEnabled -> "Start Continuous Voice"
                        else -> "Speak Command"
                    },
                    onClick = {
                        if (!voiceState.micPermissionGranted) onRequestMicPermission() else onStartListening()
                    },
                    style = TarmsButtonStyle.PRIMARY,
                    icon = if (voiceState.sessionState == VoiceSessionState.PROCESSING) {
                        Icons.Outlined.GraphicEq
                    } else {
                        Icons.Outlined.Mic
                    },
                    enabled = voiceState.recognizerAvailable &&
                        voiceState.sessionState != VoiceSessionState.PROCESSING &&
                        !isCommandRunning,
                    isLoading = voiceState.sessionState == VoiceSessionState.PROCESSING,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = startDesc },
                    testTag = "voice_start_button",
                )
            }
        }

        if (voiceState.partialTranscript.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_partial_transcript_box"),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Live Partial Transcription",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = voiceState.partialTranscript,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        if (voiceState.finalTranscript.isNotBlank()) {
            Column(modifier = Modifier.testTag("voice_final_transcript_row")) {
                KeyValueRow(
                    key = "Last Transcript",
                    value = voiceState.finalTranscript,
                )
            }
            voiceState.confidence?.let { conf ->
                KeyValueRow(
                    key = "Confidence",
                    value = "${(conf * 100f).roundToInt()}%",
                    monospaceValue = true,
                )
            }
        }

        if (voiceState.lastSpokenText.isNotBlank()) {
            KeyValueRow(
                key = "Last Spoken",
                value = voiceState.lastSpokenText,
            )
        }

        voiceState.errorMessage?.let { err ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_error_banner"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Text(
                        text = stringResource(R.string.voice_fallback_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }

        Text(
            text = "Speech Language",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            VoiceLanguageOption.entries.forEach { option ->
                FilterChip(
                    selected = voiceState.selectedLanguage == option,
                    onClick = { onSelectLanguage(option) },
                    label = { Text(option.displayLabel) },
                    modifier = Modifier.testTag("voice_lang_${option.name.lowercase(Locale.ROOT)}"),
                )
            }
        }

        Text(
            text = "TTS Voices: ${voiceState.ttsCapabilities.statusNote}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("voice_tts_capabilities_note"),
        )

        VoiceToggleRow(
            label = "Speak Verified Results (TTS)",
            subtitle = "Announces actual execution status; never announces unverified success.",
            checked = voiceState.speakResponsesEnabled,
            onCheckedChange = onSpeakResponsesChange,
            leadingIcon = if (voiceState.speakResponsesEnabled) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
            testTag = "voice_speak_responses_switch",
        )
        VoiceToggleRow(
            label = "Continuous Conversation Mode",
            subtitle = "Explicit session only. Automatically stops on pause, error limit, or Cancel.",
            checked = voiceState.continuousModeEnabled,
            onCheckedChange = onContinuousModeChange,
            testTag = "voice_continuous_mode_switch",
        )
        VoiceToggleRow(
            label = "Prefer Offline Recognition",
            subtitle = "Uses installed device packs when available (varies for Bangla/Banglish).",
            checked = voiceState.preferOfflineRecognition,
            onCheckedChange = onPreferOfflineChange,
            testTag = "voice_prefer_offline_switch",
        )

        if (voiceState.speakResponsesEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = String.format(Locale.US, "Speech Rate: %.2fx", voiceState.speechRate),
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(
                    value = voiceState.speechRate,
                    onValueChange = onSpeechRateChange,
                    valueRange = VoiceUiState.MIN_SPEECH_RATE..VoiceUiState.MAX_SPEECH_RATE,
                    modifier = Modifier.testTag("voice_speech_rate_slider"),
                )
                Text(
                    text = String.format(Locale.US, "Speech Pitch: %.2fx", voiceState.pitch),
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(
                    value = voiceState.pitch,
                    onValueChange = onPitchChange,
                    valueRange = VoiceUiState.MIN_PITCH..VoiceUiState.MAX_PITCH,
                    modifier = Modifier.testTag("voice_speech_pitch_slider"),
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mic_hardware_test_section"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Direct Microphone Test & Clip",
                    style = MaterialTheme.typography.titleSmall,
                )
                TARMSStatusIndicator(
                    label = when {
                        micRecorderState.isRecording -> "RECORDING"
                        micRecorderState.isPlaying -> "PLAYING"
                        !micRecorderState.hasMicrophoneHardware -> "NO MIC"
                        micRecorderState.micPermissionGranted -> "READY"
                        else -> "PERM NEEDED"
                    },
                    tone = when {
                        micRecorderState.isRecording || micRecorderState.isPlaying -> StatusTone.INFO
                        !micRecorderState.hasMicrophoneHardware -> StatusTone.ERROR
                        micRecorderState.micPermissionGranted -> StatusTone.SUCCESS
                        else -> StatusTone.WARNING
                    },
                    pulse = micRecorderState.isRecording,
                )
            }

            Text(
                text = micRecorderState.lastStatus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("mic_recorder_status_text"),
            )

            if (micRecorderState.isRecording) {
                LinearProgressIndicator(
                    progress = { micRecorderState.inputLevel.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .testTag("mic_recorder_level_bar"),
                )
                KeyValueRow(
                    key = "Duration",
                    value = String.format(Locale.US, "%.1fs / 15.0s", micRecorderState.durationMs / 1000.0),
                    monospaceValue = true,
                )
            }

            TARMSButton(
                label = when {
                    !micRecorderState.hasMicrophoneHardware -> "No Microphone Hardware"
                    micRecorderState.isRecording -> "Stop Mic Recording"
                    !voiceState.micPermissionGranted && !micRecorderState.micPermissionGranted -> "Grant Mic & Test"
                    else -> "Record / Test Mic (15s)"
                },
                onClick = {
                    when {
                        micRecorderState.isRecording -> onStopMicRecording()
                        !voiceState.micPermissionGranted && !micRecorderState.micPermissionGranted -> onRequestMicPermission()
                        else -> onStartMicRecording()
                    }
                },
                enabled = micRecorderState.hasMicrophoneHardware,
                style = if (micRecorderState.isRecording) TarmsButtonStyle.DANGER else TarmsButtonStyle.SECONDARY,
                icon = if (micRecorderState.isRecording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                modifier = Modifier.fillMaxWidth(),
                testTag = "mic_recorder_toggle_button",
            )

            micRecorderState.lastError?.takeIf { it.isNotBlank() }?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("mic_recorder_error_text"),
                )
            }

            if (!micRecorderState.lastClipUri.isNullOrBlank()) {
                KeyValueRow(
                    key = "Saved Clip",
                    value = micRecorderState.lastClipName ?: "audio.wav",
                )
                TARMSActionRow(
                    first = { mod ->
                        TARMSButton(
                            label = if (micRecorderState.isPlaying) "Stop Playback" else "Play Clip",
                            onClick = onTogglePlayMicClip,
                            enabled = !micRecorderState.isRecording,
                            style = TarmsButtonStyle.SECONDARY,
                            icon = if (micRecorderState.isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                            modifier = mod,
                            testTag = "mic_recorder_play_button",
                        )
                    },
                    second = { mod ->
                        TARMSButton(
                            label = "Share Clip",
                            onClick = onShareMicClip,
                            enabled = !micRecorderState.isRecording,
                            style = TarmsButtonStyle.SUBTLE,
                            icon = Icons.Outlined.Share,
                            modifier = mod,
                            testTag = "mic_recorder_share_button",
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun VoiceToggleRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Column {
                Text(text = label, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
