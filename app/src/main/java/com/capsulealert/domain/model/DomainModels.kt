package com.capsulealert.domain.model

import com.capsulealert.data.local.DoseStatus

/** A single dose shown on the Home "Today" timeline. */
data class TodayDose(
    val logId: String,
    val medicationId: String,
    val medicationName: String,
    val strength: String?,
    val colorHex: String?,
    val doseAmount: String?,
    val scheduledTime: Long,
    val status: DoseStatus,
    val withFood: Boolean,
)

/** Adherence summary over a time window. */
data class AdherenceStats(
    val takenCount: Int,
    val resolvedCount: Int,
    val streakDays: Int,
) {
    /** 0..1 ratio of taken vs. resolved (taken + skipped + missed + late). */
    val ratio: Float get() = if (resolvedCount == 0) 0f else takenCount.toFloat() / resolvedCount

    val percent: Int get() = (ratio * 100).toInt()
}

/** A medication flagged as running low. */
data class RefillStatus(
    val medicationId: String,
    val medicationName: String,
    val daysRemaining: Int,
    val currentCount: Double,
    val unit: String,
    val needsRefill: Boolean,
)
