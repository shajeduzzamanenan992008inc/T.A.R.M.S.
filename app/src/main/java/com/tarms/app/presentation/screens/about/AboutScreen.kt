package com.tarms.app.presentation.screens.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tarms.app.BuildConfig
import com.tarms.app.R
import com.tarms.app.presentation.animation.TarmsAnimatedEmblem
import com.tarms.app.presentation.animation.TarmsArchitectureFlowVisual
import com.tarms.app.presentation.animation.TarmsPulseDivider
import com.tarms.app.presentation.animation.TarmsTelegramBridgeVisual
import com.tarms.app.presentation.animation.tarmsStaggeredEntrance
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "About T.A.R.M.S.",
                subtitle = "IDENTITY & CREDITS",
                onNavigateBack = onNavigateBack,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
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
                Image(
                    painter = painterResource(id = R.drawable.tarms_hero_banner),
                    contentDescription = stringResource(R.string.cd_brand_shield),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(MaterialTheme.shapes.large),
                )
            }

            HeroBannerCard(
                title = stringResource(R.string.app_name),
                subtitle = stringResource(R.string.app_full_name),
                badgeLabel = BuildConfig.VERSION_NAME.uppercase(),
                badgeTone = StatusTone.INFO,
                showArtworkBackdrop = false,
                modifier = Modifier.tarmsStaggeredEntrance(1),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    TarmsAnimatedEmblem(size = 76.dp, animate = true)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.tarms_logo_wordmark),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .width(160.dp)
                                .height(42.dp),
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.founder_attribution),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("about_founder_attribution"),
                        )
                    }
                }
            }

            TARMSGlassPanel(modifier = Modifier.tarmsStaggeredEntrance(2)) {
                TARMSSectionHeader(
                    title = "Official Product Identity",
                    icon = Icons.Outlined.VerifiedUser,
                )
                KeyValueRow(key = "Product Name", value = stringResource(R.string.app_name))
                KeyValueRow(key = "Official Tagline", value = stringResource(R.string.app_tagline))
                KeyValueRow(
                    key = "Founder & Builder",
                    value = stringResource(R.string.founder_name),
                )
                KeyValueRow(
                    key = "Package Name",
                    value = BuildConfig.APPLICATION_ID,
                    monospaceValue = true,
                )
                KeyValueRow(
                    key = "Release Track",
                    value = BuildConfig.VERSION_NAME,
                    monospaceValue = true,
                )
            }

            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(3)) {
                TARMSSectionHeader(
                    title = "Architecture & Security Philosophy",
                    icon = Icons.Outlined.Architecture,
                )
                TarmsArchitectureFlowVisual(
                    backendConfigured = true,
                    telegramConnected = true,
                    sessionActive = true,
                )
                TarmsTelegramBridgeVisual(
                    isConnected = true,
                    isConnecting = false,
                )
                TarmsPulseDivider()
                Text(
                    text = "T.A.R.M.S. is engineered from the ground up with Clean Architecture, Jetpack Compose, Material 3, explicit device-owner consent, HTTPS-only communication, and fail-closed authorization. All remote Telegram orchestration resides strictly on an authenticated backend server.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                listOf(
                    R.drawable.ic_tarms_shield_check to "Hardware-backed ECDSA P-256 & AES-256-GCM vault",
                    R.drawable.ic_tarms_radar_node to "Fail-closed pairing & server heartbeat verification",
                    R.drawable.ic_tarms_terminal to "Encrypted Telegram Bot API bridge orchestration",
                    R.drawable.ic_tarms_pulse_wave to "Owner-consented diagnostics & MediaProjection share",
                ).forEach { (iconRes, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(4)) {
                TARMSSectionHeader(title = "Project Credits")
                KeyValueRow(
                    key = "Founder & Lead Builder",
                    value = stringResource(R.string.founder_name),
                )
                KeyValueRow(key = "UI Toolkit", value = "Jetpack Compose + Material 3")
                KeyValueRow(key = "Language & Concurrency", value = "Kotlin + Coroutines Flow")
                KeyValueRow(key = "Dependency Injection", value = "Hilt (Dagger)")
                KeyValueRow(key = "Networking", value = "Retrofit + OkHttp (HTTPS-Only)")
                KeyValueRow(key = "Local Preferences", value = "AndroidX DataStore")
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
