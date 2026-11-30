package com.tarms.app.presentation.screens.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.presentation.animation.TarmsPulseDivider
import com.tarms.app.presentation.animation.tarmsStaggeredEntrance
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun OnboardingScreen(
    onCompleted: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    OnboardingContent(
        state = state,
        onDiagnosticsChanged = viewModel::setDiagnosticsSharing,
        onNotificationsChanged = viewModel::setSessionNotifications,
        onConsentCheckedChanged = viewModel::setConsentChecked,
        onSubmit = { viewModel.submitConsent(onCompleted) },
    )
}

@Composable
fun OnboardingContent(
    state: OnboardingUiState,
    onDiagnosticsChanged: (Boolean) -> Unit,
    onNotificationsChanged: (Boolean) -> Unit,
    onConsentCheckedChanged: (Boolean) -> Unit,
    onSubmit: () -> Unit,
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(TarmsSpacing.sectionGap),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .tarmsStaggeredEntrance(0),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.tarms_hero_banner),
                    contentDescription = stringResource(R.string.cd_brand_shield),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(MaterialTheme.shapes.large),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tarmsStaggeredEntrance(0)
                .testTag("onboarding_brand_header"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_tarms_emblem),
                contentDescription = stringResource(R.string.cd_brand_shield),
                modifier = Modifier.size(32.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        HeroBannerCard(
            title = "Welcome to T.A.R.M.S.",
            subtitle = "Consent-first remote diagnostics and support. Review how your device stays protected before continuing.",
            badgeLabel = "CONSENT GATE",
            badgeTone = StatusTone.INFO,
            showArtworkBackdrop = false,
            modifier = Modifier.tarmsStaggeredEntrance(1),
        )

        TARMSSectionHeader(
            title = "Security & Consent Charter",
            subtitle = "ZERO-TRUST OWNERSHIP GUARANTEES",
            icon = Icons.Outlined.VerifiedUser,
            modifier = Modifier.tarmsStaggeredEntrance(2),
        )

        state.principles.forEachIndexed { idx, principle ->
            val iconRes = when (idx % 3) {
                0 -> R.drawable.ic_tarms_shield_check
                1 -> R.drawable.ic_tarms_radar_node
                else -> R.drawable.ic_tarms_terminal
            }
            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(3 + idx)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    ) {
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(6.dp).size(18.dp),
                        )
                    }
                    Text(
                        text = principle.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Text(
                    text = principle.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        TARMSCard(
            accentColor = MaterialTheme.colorScheme.error,
            modifier = Modifier.tarmsStaggeredEntrance(3 + state.principles.size),
        ) {
            TARMSSectionHeader(
                title = "Permanently Excluded Capabilities",
                icon = Icons.Outlined.Block,
            )
            state.excludedCapabilities.forEach { excluded ->
                Text(
                    text = "• $excluded",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        TarmsPulseDivider()

        TARMSGlassPanel(
            modifier = Modifier.tarmsStaggeredEntrance(4 + state.principles.size),
        ) {
            TARMSSectionHeader(
                title = "Optional Consent Preferences",
                icon = Icons.Outlined.VerifiedUser,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Allow Read-Only Diagnostics",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = "Share RAM, storage, battery, and network health during paired sessions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.allowDiagnosticsSharing,
                    onCheckedChange = onDiagnosticsChanged,
                    modifier = Modifier.testTag("onboarding_diagnostics_switch"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Visible Session Notifications",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = "Display a persistent system indicator whenever a remote session is active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.allowSessionNotifications,
                    onCheckedChange = onNotificationsChanged,
                    modifier = Modifier.testTag("onboarding_notifications_switch"),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { onConsentCheckedChanged(!state.consentChecked) }
                    .padding(vertical = 4.dp)
                    .testTag("onboarding_consent_checkbox_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Checkbox(
                    checked = state.consentChecked,
                    onCheckedChange = onConsentCheckedChanged,
                    modifier = Modifier.testTag("onboarding_consent_checkbox"),
                )
                Text(
                    text = "I am the device owner and consent to transparent, revocable remote management under the T.A.R.M.S. Security Charter.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        TARMSButton(
            label = if (state.isSubmitting) "Saving Consent…" else "Accept & Continue to Dashboard",
            onClick = onSubmit,
            enabled = state.consentChecked && !state.isSubmitting,
            icon = Icons.Outlined.CheckCircle,
            modifier = Modifier.fillMaxWidth(),
            testTag = "onboarding_continue_button",
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}
