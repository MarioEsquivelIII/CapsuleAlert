package com.capsulealert.feature.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.capsulealert.core.designsystem.component.EmptyState
import com.capsulealert.data.repository.DoseLogRepository
import com.capsulealert.domain.model.TodayDose
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    doseLogRepository: DoseLogRepository,
) : ViewModel() {
    val history: StateFlow<List<TodayDose>> = doseLogRepository.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val history by viewModel.history.collectAsStateWithLifecycle()

    if (history.isEmpty()) {
        EmptyState(
            modifier = Modifier.fillMaxSize().padding(top = 80.dp),
            title = "No history yet",
            subtitle = "Your taken and missed doses will show here.",
        )
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(history, key = { it.logId }) { dose ->
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(dose.medicationName, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${FMT.format(Instant.ofEpochMilli(dose.scheduledTime).atZone(ZONE))} • " +
                        dose.status.name.lowercase().replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider()
        }
    }
}

private val ZONE: ZoneId = ZoneId.systemDefault()
private val FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE MMM d, h:mm a")
