package com.capsulealert.feature.addmed

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capsulealert.app.navigation.Routes
import com.capsulealert.core.common.TimeProvider
import com.capsulealert.data.local.MedicationForm
import com.capsulealert.data.local.ScheduleType
import com.capsulealert.data.local.entity.MedicationEntity
import com.capsulealert.data.local.entity.RefillEntity
import com.capsulealert.data.local.entity.ScheduleEntity
import com.capsulealert.data.remote.AuthRepository
import com.capsulealert.data.repository.MedicationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** Editable form state for adding/editing a medication. */
data class AddMedForm(
    val name: String = "",
    val strength: String = "",
    val form: MedicationForm = MedicationForm.PILL,
    val colorHex: String = "#009688",
    val doseAmount: String = "1 tablet",
    val instructions: String = "",
    val withFood: Boolean = false,
    /** Dose times as minutes-from-midnight (default 08:00). */
    val times: List<Int> = listOf(8 * 60),
    val trackRefill: Boolean = false,
    val refillCount: String = "30",
    val refillThresholdDays: String = "7",
) {
    val isValid: Boolean get() = name.isNotBlank() && times.isNotEmpty()
}

@HiltViewModel
class AddEditMedicationViewModel @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val authRepository: AuthRepository,
    private val time: TimeProvider,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val editingId: String? = savedStateHandle[Routes.ARG_MED_ID]

    private val _form = MutableStateFlow(AddMedForm())
    val form: StateFlow<AddMedForm> = _form.asStateFlow()

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    fun update(transform: (AddMedForm) -> AddMedForm) {
        _form.value = transform(_form.value)
    }

    fun addTime(minutesOfDay: Int) = update {
        it.copy(times = (it.times + minutesOfDay).distinct().sorted())
    }

    fun removeTime(minutesOfDay: Int) = update { it.copy(times = it.times - minutesOfDay) }

    fun save() {
        val f = _form.value
        if (!f.isValid) return
        val now = time.nowMillis()
        val userId = authRepository.currentUserId() ?: AuthRepository.GUEST_USER_ID
        val medId = editingId ?: medicationRepository.newMedicationId()

        val medication = MedicationEntity(
            id = medId,
            userId = userId,
            name = f.name.trim(),
            strength = f.strength.ifBlank { null },
            form = f.form,
            color = f.colorHex,
            shape = null,
            instructions = f.instructions.ifBlank { null },
            withFood = f.withFood,
            photoUrl = null,
            isActive = true,
            createdAt = now,
            updatedAt = now,
        )

        val schedule = ScheduleEntity(
            id = UUID.randomUUID().toString(),
            medicationId = medId,
            type = ScheduleType.TIMES_OF_DAY,
            times = f.times,
            daysOfWeek = 0, // every day
            intervalHours = null,
            doseAmount = f.doseAmount.ifBlank { null },
            startDate = now,
            endDate = null,
            updatedAt = now,
        )

        val refill = if (f.trackRefill) {
            RefillEntity(
                id = UUID.randomUUID().toString(),
                medicationId = medId,
                currentCount = f.refillCount.toDoubleOrNull() ?: 0.0,
                unit = "pills",
                dosesPerDay = f.times.size.toDouble(),
                thresholdDays = f.refillThresholdDays.toIntOrNull() ?: 7,
                lastRefillDate = now,
                pharmacyNote = null,
                updatedAt = now,
            )
        } else null

        viewModelScope.launch {
            medicationRepository.save(medication, listOf(schedule), refill)
            _saved.value = true
        }
    }
}
