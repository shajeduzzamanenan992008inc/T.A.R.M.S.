package com.tarms.app.presentation

import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.presentation.navigation.TarmsNavHost
import com.tarms.app.presentation.theme.TarmsTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, R.anim.tarms_startup_enter, 0)
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, R.anim.tarms_shutdown_exit)
        }
        enableEdgeToEdge()
        setContent {
            val themeFlow = remember(settingsRepository) {
                settingsRepository.settings.map { it.themePreference }
            }
            val themePref by themeFlow.collectAsStateWithLifecycle(initialValue = ThemePreference.DARK)
            val windowSizeClass = calculateWindowSizeClass(this)

            TarmsTheme(themePreference = themePref) {
                TarmsNavHost(
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    onExitApp = { finish() },
                )
            }
        }
    }

    override fun finish() {
        super.finish()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, R.anim.tarms_shutdown_exit)
        }
    }
}
