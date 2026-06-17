package com.capsulealert.feature.refills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capsulealert.data.local.dao.RefillDao
import com.capsulealert.data.repository.MedicationRepository
import com.capsulealert.domain.model.RefillStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import kotlin.math.floor

@HiltViewModel
class RefillsViewModel @Inject constructor(
    private val refillDao: RefillDao,
    medicationRepository: MedicationRepository,
) : ViewModel() {

    val refills: StateFlow<List<RefillStatus>> =
        combine(refillDao.observeAll(), medicationRepository.observeActive()) { refills, meds ->
            val names = meds.associate { it.medication.id to it.medication.name }
            refills.mapNotNull { r ->
                val name = names[r.medicationId] ?: return@mapNotNull null
                val daysRemaining = if (r.dosesPerDay <= 0) Int.MAX_VALUE
                else floor(r.currentCount / r.dosesPerDay).toInt()
                RefillStatus(
                    medicationId = r.medicationId,
                    medicationName = name,
                    daysRemaining = daysRemaining,
                    currentCount = r.currentCount,
                    unit = r.unit,
                    needsRefill = daysRemaining <= r.thresholdDays,
                )
            }.sortedBy { it.daysRemaining }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
