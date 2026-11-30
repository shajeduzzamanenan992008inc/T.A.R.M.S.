package com.tarms.app.presentation.screens.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.presentation.animation.TARMSAnimationEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SplashDestination {
    data object Loading : SplashDestination
    data object TelegramSetup : SplashDestination
    data object Dashboard : SplashDestination
}

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val telegramConnectionRepository: TelegramConnectionRepository,
) : ViewModel() {

    private val _destination = MutableStateFlow<SplashDestination>(SplashDestination.Loading)
    val destination: StateFlow<SplashDestination> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            val connectionStatus = coroutineScope {
                val minSplashHold = async { delay(TARMSAnimationEngine.SPLASH_HOLD_MS) }
                val statusDeferred = async { telegramConnectionRepository.initializeFromStorage() }
                minSplashHold.await()
                statusDeferred.await()
            }
            _destination.value = if (connectionStatus is TelegramConnectionStatus.Connected) {
                SplashDestination.Dashboard
            } else {
                SplashDestination.TelegramSetup
            }
        }
    }
}
