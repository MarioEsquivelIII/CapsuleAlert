package com.capsulealert.feature.medications

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capsulealert.core.designsystem.component.EmptyState
import com.capsulealert.core.designsystem.component.MedAvatar

@Composable
fun MedicationListScreen(
    onAddMedication: () -> Unit,
    onEditMedication: (String) -> Unit,
    viewModel: MedicationListViewModel = hiltViewModel(),
) {
    val meds by viewModel.medications.collectAsStateWithLifecycle()

    if (meds.isEmpty()) {
        EmptyState(
            modifier = Modifier.fillMaxSize().padding(top = 80.dp),
            title = "No medications yet",
            subtitle = "Add your prescriptions to schedule reminders.",
            actionText = "Add medication",
            onAction = onAddMedication,
        )
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
        items(meds, key = { it.medication.id }) { item ->
            val med = item.medication
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clickable { onEditMedication(med.id) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MedAvatar(name = med.name, colorHex = med.color)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(med.name, style = MaterialTheme.typography.titleLarge)
                        val detail = listOfNotNull(med.strength, "${item.schedules.size} schedule(s)")
                            .joinToString(" • ")
                        Text(detail, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
