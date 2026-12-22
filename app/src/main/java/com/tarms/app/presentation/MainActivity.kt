package com.tarms.app.presentation

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.tarms.app.R
import com.tarms.app.command.TelegramCommandPoller
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.domain.usecase.RevokeSessionUseCase
import com.tarms.app.presentation.navigation.TarmsNavHost
import com.tarms.app.presentation.navigation.TarmsRoute
import com.tarms.app.presentation.screens.auth.SessionInvalidatedScreen
import com.tarms.app.presentation.theme.TarmsTheme
import com.tarms.app.security.session.AuthSessionEventBus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var authSessionEventBus: AuthSessionEventBus

    @Inject
    lateinit var revokeSessionUseCase: RevokeSessionUseCase

    @Inject
    lateinit var telegramCommandPoller: TelegramCommandPoller

    private val shutdownViewModel: ShutdownViewModel by viewModels()

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val reducedMotionAtLaunch = isReducedMotionEnabled()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(
                Activity.OVERRIDE_TRANSITION_OPEN,
                if (reducedMotionAtLaunch) 0 else R.anim.tarms_startup_enter,
                0,
            )
            overrideActivityTransition(
                Activity.OVERRIDE_TRANSITION_CLOSE,
                0,
                if (reducedMotionAtLaunch) 0 else R.anim.tarms_shutdown_exit,
            )
        }
        enableEdgeToEdge()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                shutdownViewModel.uiState.collect { state ->
                    if (state.shouldFinishActivity) {
                        shutdownViewModel.markExitDispatched()
                        if (!isFinishing && !isDestroyed) {
                            finish()
                        }
                    }
                }
            }
        }

        setContent {
            val themeFlow = remember(settingsRepository) {
                settingsRepository.settings.map { it.themePreference }
            }
            val themePref by themeFlow.collectAsStateWithLifecycle(initialValue = ThemePreference.DARK)
            val shutdownState by shutdownViewModel.uiState.collectAsStateWithLifecycle()
            val authState by authSessionEventBus.state.collectAsStateWithLifecycle()
            val windowSizeClass = calculateWindowSizeClass(this)
            val coroutineScope = rememberCoroutineScope()
            var navigationGeneration by remember { mutableIntStateOf(0) }
            var startDestination by remember { mutableStateOf<TarmsRoute>(TarmsRoute.Splash) }

            TarmsTheme(themePreference = themePref) {
                val invalidated = authState as? AuthSessionEventBus.State.Invalidated
                if (invalidated != null) {
                    SessionInvalidatedScreen(
                        reason = invalidated.reason,
                        onReauthenticate = {
                            coroutineScope.launch {
                                // Drop the rejected device/session authorization before re-pairing.
                                // Local settings, theme and unrelated device data are preserved.
                                revokeSessionUseCase.unpairDevice(
                                    "Session invalidated (${invalidated.source}); re-authentication required.",
                                )
                                authSessionEventBus.markAuthenticated("reauthentication")
                                startDestination = TarmsRoute.TelegramSetup
                                navigationGeneration += 1
                            }
                        },
                    )
                } else {
                    key(navigationGeneration) {
                        TarmsNavHost(
                            widthSizeClass = windowSizeClass.widthSizeClass,
                            startDestination = startDestination,
                            shutdownState = shutdownState,
                            onRequestShutdown = { reducedMotion ->
                                telegramCommandPoller.stop()
                                shutdownViewModel.requestShutdown(reducedMotion = reducedMotion)
                            },
                            onExitApp = {
                                telegramCommandPoller.stop()
                                shutdownViewModel.markExitDispatched()
                                if (!isFinishing && !isDestroyed) {
                                    finish()
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    override fun finish() {
        super.finish()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val exitAnim = if (isReducedMotionEnabled()) 0 else R.anim.tarms_shutdown_exit
            @Suppress("DEPRECATION")
            overridePendingTransition(0, exitAnim)
        }
    }

    private fun isReducedMotionEnabled(): Boolean =
        runCatching {
            Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
}
