package com.capsulealert.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capsulealert.data.local.entity.PrimaryLocationEntity
import com.capsulealert.data.remote.AuthRepository
import com.capsulealert.data.repository.LocationRepository
import com.capsulealert.location.GeofenceManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val locationRepository: LocationRepository,
    private val geofenceManager: GeofenceManager,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val userId: String = authRepository.currentUserId() ?: AuthRepository.GUEST_USER_ID

    val primaryLocation: StateFlow<PrimaryLocationEntity?> =
        locationRepository.observePrimary(userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val backgroundLocationGranted: Boolean get() = geofenceManager.hasBackgroundLocation()

    /**
     * Save the primary location and (if enabled and permitted) register the geofence
     * that powers the "don't forget your meds" prompt.
     */
    fun savePrimaryLocation(
        label: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Float,
        enabled: Boolean,
    ) = viewModelScope.launch {
        val entity = locationRepository.setPrimary(userId, label, latitude, longitude, radiusMeters, enabled)
        if (enabled) geofenceManager.register(entity) else geofenceManager.unregister()
    }

    fun signOut() = viewModelScope.launch { authRepository.signOut() }
}
