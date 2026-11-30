package com.tarms.app.presentation.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.theme.TarmsSpacing

/**
 * Shown instead of the navigation graph once a session has been proven invalid.
 * It contains no device data, no command summaries and no credentials — only the
 * sanitized reason reported by the repository.
 */
@Composable
fun SessionInvalidatedScreen(
    reason: String,
    onReauthenticate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 24.dp)
            .testTag("auth_invalidated_screen"),
        verticalArrangement = Arrangement.spacedBy(TarmsSpacing.sectionGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HeroBannerCard(
            title = "Session Ended",
            subtitle = "T.A.R.M.S. cleared this session's cached data. Re-authenticate to continue.",
            badgeLabel = "SIGNED OUT",
            badgeTone = StatusTone.WARNING,
        )

        TARMSCard(highlighted = true) {
            TARMSSectionHeader(title = "Why this happened", icon = Icons.Outlined.Lock)
            Text(
                text = reason,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "Possible causes: the owner revoked the session, it expired on the authoritative server clock, or the backend rejected the device token.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        TARMSCard {
            TARMSSectionHeader(title = "What was cleared", icon = Icons.Outlined.Lock)
            Text(
                text = "In-memory command history, alert preferences and open screen data were discarded. Your local settings and unrelated device information are kept.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        TARMSButton(
            label = "Re-authenticate",
            onClick = onReauthenticate,
            modifier = Modifier.fillMaxWidth(),
            testTag = "auth_invalidated_reauth_button",
        )
    }
}
