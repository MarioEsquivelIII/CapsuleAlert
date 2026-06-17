package com.capsulealert.data.repository

import com.capsulealert.core.common.TimeProvider
import com.capsulealert.data.local.SyncStatus
import com.capsulealert.data.local.dao.LocationDao
import com.capsulealert.data.local.entity.PrimaryLocationEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Stores the user's primary location used by the geofence "don't forget your meds" safeguard. */
@Singleton
class LocationRepository @Inject constructor(
    private val locationDao: LocationDao,
    private val time: TimeProvider,
) {
    fun observePrimary(userId: String): Flow<PrimaryLocationEntity?> = locationDao.observePrimary(userId)

    suspend fun setPrimary(
        userId: String,
        label: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Float,
        enabled: Boolean,
    ): PrimaryLocationEntity {
        val entity = PrimaryLocationEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            label = label,
            latitude = latitude,
            longitude = longitude,
            radiusMeters = radiusMeters,
            geofenceEnabled = enabled,
            updatedAt = time.nowMillis(),
            syncStatus = SyncStatus.PENDING,
        )
        locationDao.upsert(entity)
        return entity
    }

    suspend fun enabledLocations(): List<PrimaryLocationEntity> = locationDao.enabled()
}
