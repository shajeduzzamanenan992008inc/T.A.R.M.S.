package com.tarms.app.presentation.screens.intelligence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tarms.app.control.controllers.PhoneCallState
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSInputField
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle

/**
 * Owner-initiated Phone Calling, Call End, SMS, and Contacts launcher card.
 * - Uses `CALL_PHONE` only when explicitly granted (falls back to zero-permission `ACTION_DIAL`).
 * - Uses `ANSWER_PHONE_CALLS` only when explicitly granted for `TelecomManager.endCall()` (API 28+).
 * - Never requests `READ_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `READ_CONTACTS`, or `READ_PHONE_STATE`.
 */
@Composable
fun CommunicationSection(
    phoneInput: String,
    smsBodyInput: String,
    selectedContactLabel: String?,
    statusMessage: String?,
    isErrorStatus: Boolean,
    onPhoneInputChange: (String) -> Unit,
    onSmsBodyInputChange: (String) -> Unit,
    onClearSelectedContact: () -> Unit,
    onDialPhone: () -> Unit,
    onComposeSms: () -> Unit,
    onPickContact: () -> Unit,
    onOpenContacts: () -> Unit,
    modifier: Modifier = Modifier,
    phoneCallState: PhoneCallState = PhoneCallState(),
    onCallNow: () -> Unit = onDialPhone,
    onEndCall: () -> Unit = {},
    onRequestCallPermission: () -> Unit = {},
    onRequestEndCallPermission: () -> Unit = {},
) {
    TARMSCard(modifier = modifier.testTag("ai_control_communication_card")) {
        TARMSSectionHeader(
            title = "Phone, Calling, SMS & Contacts",
            subtitle = "TYPE A NUMBER IN TELEGRAM TO CALL",
            icon = Icons.Outlined.Contacts,
        )

        Text(
            text = "Send any phone number in Telegram (e.g., 01712345678 or call +8801712345678) to start a call, or send 'call end' / 'কল কাটো' to hang up. Private SMS, call logs, and full contact lists are never read.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Call & End Call permission readiness rows
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Direct Call (CALL_PHONE)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TARMSStatusIndicator(
                label = if (phoneCallState.callPhonePermissionGranted) "GRANTED" else "DIALER ONLY",
                tone = if (phoneCallState.callPhonePermissionGranted) StatusTone.SUCCESS else StatusTone.WARNING,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "End Active Call (ANSWER_PHONE_CALLS)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TARMSStatusIndicator(
                label = when {
                    !phoneCallState.supportsEndCallApi -> "API 28+"
                    phoneCallState.answerPhoneCallsPermissionGranted -> "GRANTED"
                    else -> "NEEDED"
                },
                tone = when {
                    !phoneCallState.supportsEndCallApi -> StatusTone.NEUTRAL
                    phoneCallState.answerPhoneCallsPermissionGranted -> StatusTone.SUCCESS
                    else -> StatusTone.WARNING
                },
            )
        }

        if (!phoneCallState.callPhonePermissionGranted ||
            (phoneCallState.supportsEndCallApi && !phoneCallState.answerPhoneCallsPermissionGranted)
        ) {
            TARMSActionRow(
                first = { mod ->
                    TARMSButton(
                        label = if (phoneCallState.callPhonePermissionGranted) "Call Perm OK" else "Allow Direct Call",
                        onClick = onRequestCallPermission,
                        style = TarmsButtonStyle.SUBTLE,
                        icon = Icons.Outlined.Call,
                        modifier = mod,
                        testTag = "comm_grant_call_perm_button",
                    )
                },
                second = { mod ->
                    TARMSButton(
                        label = when {
                            !phoneCallState.supportsEndCallApi -> "API 28+ Only"
                            phoneCallState.answerPhoneCallsPermissionGranted -> "End Perm OK"
                            else -> "Allow End Call"
                        },
                        onClick = onRequestEndCallPermission,
                        enabled = phoneCallState.supportsEndCallApi,
                        style = TarmsButtonStyle.SUBTLE,
                        icon = Icons.Outlined.CallEnd,
                        modifier = mod,
                        testTag = "comm_grant_end_call_perm_button",
                    )
                },
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        selectedContactLabel?.takeIf { it.isNotBlank() }?.let { contact ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("comm_selected_contact_label"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Selected: $contact",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onClearSelectedContact,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .semantics { contentDescription = "Clear selected contact" }
                            .testTag("comm_clear_contact_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear selected contact",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }

        TARMSInputField(
            value = phoneInput,
            onValueChange = onPhoneInputChange,
            label = "Phone Number",
            placeholder = "e.g., +8801700000000",
            modifier = Modifier.testTag("comm_phone_input"),
        )

        TARMSActionRow(
            first = { mod ->
                TARMSButton(
                    label = if (phoneCallState.callPhonePermissionGranted) "Call Now" else "Call / Dial",
                    onClick = onCallNow,
                    enabled = phoneInput.isNotBlank(),
                    style = TarmsButtonStyle.PRIMARY,
                    icon = Icons.Outlined.Call,
                    modifier = mod,
                    testTag = "comm_call_now_button",
                )
            },
            second = { mod ->
                TARMSButton(
                    label = "End Call",
                    onClick = onEndCall,
                    enabled = phoneCallState.supportsEndCallApi,
                    style = TarmsButtonStyle.DANGER,
                    icon = Icons.Outlined.CallEnd,
                    modifier = mod,
                    testTag = "comm_end_call_button",
                )
            },
        )

        TARMSInputField(
            value = smsBodyInput,
            onValueChange = onSmsBodyInputChange,
            label = "SMS Message Draft (optional)",
            placeholder = "Type message to pre-fill in SMS app",
            modifier = Modifier.testTag("comm_sms_body_input"),
        )

        TARMSActionRow(
            first = { mod ->
                TARMSButton(
                    label = "Dial Phone",
                    onClick = onDialPhone,
                    style = TarmsButtonStyle.SECONDARY,
                    icon = Icons.Outlined.Dialpad,
                    modifier = mod,
                    testTag = "comm_dial_button",
                )
            },
            second = { mod ->
                TARMSButton(
                    label = "Send SMS",
                    onClick = onComposeSms,
                    style = TarmsButtonStyle.SECONDARY,
                    icon = Icons.AutoMirrored.Outlined.Message,
                    modifier = mod,
                    testTag = "comm_sms_button",
                )
            },
        )

        TARMSActionRow(
            first = { mod ->
                TARMSButton(
                    label = "Pick Contact",
                    onClick = onPickContact,
                    style = TarmsButtonStyle.SUBTLE,
                    icon = Icons.Outlined.ContactPhone,
                    modifier = mod,
                    testTag = "comm_pick_contact_button",
                )
            },
            second = { mod ->
                TARMSButton(
                    label = "Open Contacts",
                    onClick = onOpenContacts,
                    style = TarmsButtonStyle.SUBTLE,
                    icon = Icons.Outlined.Contacts,
                    modifier = mod,
                    testTag = "comm_open_contacts_button",
                )
            },
        )

        val displayStatus = statusMessage?.takeIf { it.isNotBlank() } ?: phoneCallState.lastStatus
        val displayIsError = if (!statusMessage.isNullOrBlank()) isErrorStatus else !phoneCallState.lastError.isNullOrBlank()
        if (displayStatus.isNotBlank()) {
            Text(
                text = displayStatus,
                style = MaterialTheme.typography.bodySmall,
                color = if (displayIsError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.testTag("comm_status_text"),
            )
        }
    }
}
