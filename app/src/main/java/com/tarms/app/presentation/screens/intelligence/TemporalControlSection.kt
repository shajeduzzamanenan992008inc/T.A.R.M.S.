package com.tarms.app.presentation.screens.intelligence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tarms.app.R
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.temporal.PendingTemporalConfirmation
import com.tarms.app.temporal.PendingTemporalFollowUp
import com.tarms.app.temporal.ReminderStatus
import com.tarms.app.temporal.TemporalRecurrence
import com.tarms.app.temporal.TemporalReminderRecord
import com.tarms.app.temporal.TemporalTimerRecord
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class TemporalUiState(
    val notificationPermissionGranted: Boolean = true,
    val activeTimers: List<TemporalTimerRecord> = emptyList(),
    val upcomingReminders: List<TemporalReminderRecord> = emptyList(),
    val pendingFollowUp: PendingTemporalFollowUp? = null,
    val pendingConfirmation: PendingTemporalConfirmation? = null,
)

/**
 * Temporal Intelligence status and controls integrated inside CommandIntelligenceScreen:
 * - Notification permission warning & grant CTA (API 33+)
 * - Pending clarification prompt or confirmation card
 * - Active countdown timers with Cancel controls (>= 48.dp touch target)
 * - Upcoming & recurring reminders with Cancel controls (>= 48.dp touch target)
 * - Honest WorkManager inexactness notice
 */
@Composable
fun TemporalControlSection(
    temporalState: TemporalUiState,
    isCommandRunning: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onCancelTimer: (String) -> Unit,
    onCancelReminder: (String) -> Unit,
    onResolveConfirmation: (String, Boolean) -> Unit,
    onCancelFollowUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeCount = temporalState.activeTimers.size + temporalState.upcomingReminders.size
    val statusTone = when {
        !temporalState.notificationPermissionGranted -> StatusTone.WARNING
        temporalState.pendingConfirmation != null || temporalState.pendingFollowUp != null -> StatusTone.INFO
        activeCount > 0 -> StatusTone.SUCCESS
        else -> StatusTone.INFO
    }

    TARMSCard(
        highlighted = temporalState.pendingConfirmation != null || temporalState.pendingFollowUp != null,
        modifier = modifier.testTag("ai_temporal_control_card"),
    ) {
        TARMSSectionHeader(
            title = stringResource(R.string.temporal_section_title),
            subtitle = stringResource(R.string.temporal_section_subtitle),
            icon = Icons.Outlined.Schedule,
            trailing = {
                TARMSStatusIndicator(
                    label = if (activeCount > 0) "$activeCount ACTIVE" else "READY",
                    tone = statusTone,
                    modifier = Modifier.testTag("temporal_status_badge"),
                )
            },
        )

        Text(
            text = stringResource(R.string.temporal_workmanager_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("temporal_workmanager_notice"),
        )

        if (!temporalState.notificationPermissionGranted) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("temporal_notification_permission_banner"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = stringResource(R.string.temporal_notification_denied_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    val grantNotifDesc = stringResource(R.string.cd_temporal_grant_notifications)
                    TARMSButton(
                        label = "Enable Notifications",
                        onClick = onRequestNotificationPermission,
                        style = TarmsButtonStyle.PRIMARY,
                        icon = Icons.Outlined.NotificationsActive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = grantNotifDesc },
                        testTag = "temporal_grant_notifications_button",
                    )
                }
            }
        }

        temporalState.pendingFollowUp?.let { followUp ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("temporal_clarification_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Follow-Up Needed (${followUp.actionType.name})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = followUp.question,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TARMSButton(
                        label = "Cancel Follow-Up",
                        onClick = onCancelFollowUp,
                        style = TarmsButtonStyle.SECONDARY,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "temporal_cancel_followup_button",
                    )
                }
            }
        }

        temporalState.pendingConfirmation?.let { confirm ->
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("temporal_confirmation_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Confirm ${confirm.actionId}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Text(
                        text = confirm.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    TARMSActionRow(
                        first = { mod ->
                            TARMSButton(
                                label = "Confirm",
                                onClick = { onResolveConfirmation(confirm.commandId, true) },
                                style = TarmsButtonStyle.PRIMARY,
                                enabled = !isCommandRunning,
                                modifier = mod,
                                testTag = "temporal_confirm_yes_button",
                            )
                        },
                        second = { mod ->
                            TARMSButton(
                                label = "Cancel",
                                onClick = { onResolveConfirmation(confirm.commandId, false) },
                                style = TarmsButtonStyle.DANGER,
                                enabled = !isCommandRunning,
                                modifier = mod,
                                testTag = "temporal_confirm_no_button",
                            )
                        },
                    )
                }
            }
        }

        if (temporalState.activeTimers.isNotEmpty()) {
            Text(
                text = "Active Timers (${temporalState.activeTimers.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("temporal_timers_header"),
            )
            temporalState.activeTimers.forEach { timer ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("temporal_timer_row_${timer.id}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(text = timer.label, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Ends ${formatTemporalInstant(timer.endsAtEpochMs, ZoneId.systemDefault().id)} · ${formatTimerDuration(timer.durationSeconds)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(
                        onClick = { onCancelTimer(timer.id) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("temporal_cancel_timer_${timer.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Cancel,
                            contentDescription = "Cancel timer ${timer.label}",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        if (temporalState.upcomingReminders.isNotEmpty()) {
            Text(
                text = "Upcoming Reminders (${temporalState.upcomingReminders.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("temporal_reminders_header"),
            )
            temporalState.upcomingReminders.forEach { reminder ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("temporal_reminder_row_${reminder.id}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = reminder.label, style = MaterialTheme.typography.bodyMedium)
                        val recSuffix = if (reminder.recurrence == TemporalRecurrence.NONE) "" else " · ${reminder.recurrence.name}"
                        val permSuffix = if (reminder.status == ReminderStatus.NEEDS_NOTIFICATION_PERMISSION) " · Needs notification perm" else ""
                        Text(
                            text = "${formatTemporalInstant(reminder.triggerAtEpochMs, reminder.zoneId)}$recSuffix$permSuffix",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { onCancelReminder(reminder.id) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("temporal_cancel_reminder_${reminder.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Cancel,
                            contentDescription = "Cancel reminder ${reminder.label}",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        if (temporalState.activeTimers.isEmpty() && temporalState.upcomingReminders.isEmpty()) {
            Text(
                text = stringResource(R.string.temporal_empty_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("temporal_empty_state"),
            )
        }
    }
}

private fun formatTemporalInstant(epochMs: Long, zoneId: String): String {
    val zone = runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneId.systemDefault() }
    return Instant.ofEpochMilli(epochMs).atZone(zone)
        .format(DateTimeFormatter.ofPattern("EEE, d MMM h:mm a z", Locale.ENGLISH))
}

private fun formatTimerDuration(totalSeconds: Long): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return buildList {
        if (h > 0) add("${h}h")
        if (m > 0) add("${m}m")
        if (s > 0 || isEmpty()) add("${s}s")
    }.joinToString(" ")
}
