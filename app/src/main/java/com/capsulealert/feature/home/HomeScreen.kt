package com.capsulealert.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capsulealert.core.designsystem.component.AdherenceRing
import com.capsulealert.core.designsystem.component.DoseCard
import com.capsulealert.core.designsystem.component.EmptyState

@Composable
fun HomeScreen(
    onAddMedication: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (!state.loading && state.doses.isEmpty()) {
        EmptyState(
            modifier = Modifier.fillMaxSize().padding(top = 80.dp),
            title = "No doses scheduled today",
            subtitle = "Add your medications to start getting reminders.",
            actionText = "Add medication",
            onAction = onAddMedication,
        )
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdherenceRing(percent = state.adherencePercent)
                Text("30-day adherence", style = MaterialTheme.typography.labelLarge)
            }
        }
        items(state.doses, key = { it.logId }) { dose ->
            DoseCard(
                medicationName = dose.medicationName,
                strength = dose.strength,
                doseAmount = dose.doseAmount,
                colorHex = dose.colorHex,
                scheduledTime = dose.scheduledTime,
                status = dose.status,
                onTaken = { viewModel.markTaken(dose.logId) },
                onSkip = { viewModel.markSkipped(dose.logId) },
            )
        }
    }
}
