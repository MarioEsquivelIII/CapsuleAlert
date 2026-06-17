package com.capsulealert.location

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.capsulealert.data.local.entity.PrimaryLocationEntity
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Registers an EXIT geofence on the user's primary location. When the phone leaves
 * the fence, [GeofenceBroadcastReceiver] fires the "did you pack your meds?" prompt.
 *
 * Requires ACCESS_FINE_LOCATION + ACCESS_BACKGROUND_LOCATION (requested in the
 * Settings/onboarding flow). Registration is a no-op if permission is missing.
 */
@Singleton
class GeofenceManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val client = LocationServices.getGeofencingClient(context)

    fun hasBackgroundLocation(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // gated by hasBackgroundLocation()
    fun register(location: PrimaryLocationEntity) {
        if (!hasBackgroundLocation()) return

        val geofence = Geofence.Builder()
            .setRequestId(GEOFENCE_ID)
            .setCircularRegion(location.latitude, location.longitude, location.radiusMeters)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_EXIT)
            .setLoiteringDelay(LOITER_MS)
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(0) // don't fire on registration
            .addGeofence(geofence)
            .build()

        client.addGeofences(request, pendingIntent())
    }

    fun unregister() {
        client.removeGeofences(pendingIntent())
    }

    private fun pendingIntent(): PendingIntent {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        return PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE, // Geofencing requires MUTABLE
        )
    }

    companion object {
        const val GEOFENCE_ID = "primary_location"
        private const val LOITER_MS = 30_000
    }
}
