package com.capsulealert.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.capsulealert.data.local.entity.MedicationEntity
import com.capsulealert.data.local.entity.RefillEntity
import com.capsulealert.data.local.entity.ScheduleEntity

/** A medication together with all of its schedules and (optional) refill row. */
data class MedicationWithDetails(
    @Embedded val medication: MedicationEntity,
    @Relation(parentColumn = "id", entityColumn = "medicationId")
    val schedules: List<ScheduleEntity>,
    @Relation(parentColumn = "id", entityColumn = "medicationId")
    val refill: RefillEntity?,
)
