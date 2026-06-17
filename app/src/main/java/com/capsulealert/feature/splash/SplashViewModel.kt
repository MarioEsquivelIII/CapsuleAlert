package com.capsulealert.feature.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capsulealert.app.navigation.Routes
import com.capsulealert.core.common.AppPreferences
import com.capsulealert.data.remote.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Decides the start destination:
 * - onboarding not complete → Onboarding
 * - complete but no session and not guest → Login
 * - otherwise → Home
 */
@HiltViewModel
class SplashViewModel @Inject constructor(
    private val prefs: AppPreferences,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _startRoute = MutableStateFlow<String?>(null)
    val startRoute: StateFlow<String?> = _startRoute

    init {
        viewModelScope.launch {
            val onboarded = prefs.onboardingComplete.first()
            _startRoute.value = when {
                !onboarded -> Routes.ONBOARDING
                authRepository.currentUserId() == null -> Routes.LOGIN
                else -> Routes.HOME
            }
        }
    }
}
