package com.capsulealert.feature.addmed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capsulealert.core.designsystem.component.PrimaryButton

/**
 * Add/edit medication form. A lean single-screen version of the planned stepper:
 * details → schedule (times) → optional refill. Reminders are scheduled on save.
 */
@Composable
fun AddEditMedicationScreen(
    onSaved: () -> Unit,
    viewModel: AddEditMedicationViewModel = hiltViewModel(),
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()

    LaunchedEffect(saved) { if (saved) onSaved() }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = form.name,
            onValueChange = { v -> viewModel.update { it.copy(name = v) } },
            label = { Text("Medication name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.strength,
            onValueChange = { v -> viewModel.update { it.copy(strength = v) } },
            label = { Text("Strength (e.g. 20 mg)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.doseAmount,
            onValueChange = { v -> viewModel.update { it.copy(doseAmount = v) } },
            label = { Text("Dose (e.g. 1 tablet)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.instructions,
            onValueChange = { v -> viewModel.update { it.copy(instructions = v) } },
            label = { Text("Instructions (optional)") },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = form.withFood,
                onCheckedChange = { v -> viewModel.update { it.copy(withFood = v) } },
            )
            Text("Take with food", modifier = Modifier.padding(start = 8.dp))
        }

        Text("Reminder times", style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            form.times.forEach { minutes ->
                InputChip(
                    selected = false,
                    onClick = { viewModel.removeTime(minutes) },
                    label = { Text(formatMinutes(minutes)) },
                )
            }
            // Demo time presets; a real build wires a TimePickerDialog here.
            listOf(8 * 60, 12 * 60, 18 * 60, 22 * 60).forEach { preset ->
                AssistChip(
                    onClick = { viewModel.addTime(preset) },
                    label = { Text("+ ${formatMinutes(preset)}") },
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = form.trackRefill,
                onCheckedChange = { v -> viewModel.update { it.copy(trackRefill = v) } },
            )
            Text("Track refills", modifier = Modifier.padding(start = 8.dp))
        }
        if (form.trackRefill) {
            OutlinedTextField(
                value = form.refillCount,
                onValueChange = { v -> viewModel.update { it.copy(refillCount = v.filter { c -> c.isDigit() }) } },
                label = { Text("Pills on hand") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.refillThresholdDays,
                onValueChange = { v -> viewModel.update { it.copy(refillThresholdDays = v.filter { c -> c.isDigit() }) } },
                label = { Text("Alert when days left ≤") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        PrimaryButton(
            text = "Save medication",
            onClick = viewModel::save,
            enabled = form.isValid,
        )
    }
}

private fun formatMinutes(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    val ampm = if (h < 12) "AM" else "PM"
    val h12 = ((h + 11) % 12) + 1
    return "%d:%02d %s".format(h12, m, ampm)
}
