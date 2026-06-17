package com.capsulealert.data.remote.dto

import com.capsulealert.data.local.entity.MedicationEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Supabase (Postgrest) DTOs. Column names use snake_case to match the Postgres
 * schema. Only the medication DTO is mapped here as the reference implementation;
 * schedules / dose_logs / refills / locations follow the identical entity↔DTO
 * pattern (see README "Sync" section).
 */
@Serializable
data class MedicationDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    val name: String,
    val strength: String?,
    val form: String,
    val color: String?,
    val shape: String?,
    val instructions: String?,
    @SerialName("with_food") val withFood: Boolean,
    @SerialName("photo_url") val photoUrl: String?,
    @SerialName("is_active") val isActive: Boolean,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
)

fun MedicationEntity.toDto() = MedicationDto(
    id = id,
    userId = userId,
    name = name,
    strength = strength,
    form = form.name,
    color = color,
    shape = shape,
    instructions = instructions,
    withFood = withFood,
    photoUrl = photoUrl,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
