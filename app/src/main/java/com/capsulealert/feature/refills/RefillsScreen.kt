package com.capsulealert.feature.refills

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capsulealert.core.designsystem.component.EmptyState

@Composable
fun RefillsScreen(viewModel: RefillsViewModel = hiltViewModel()) {
    val refills by viewModel.refills.collectAsStateWithLifecycle()

    if (refills.isEmpty()) {
        EmptyState(
            modifier = Modifier.fillMaxSize().padding(top = 80.dp),
            title = "No refill tracking yet",
            subtitle = "Enable refill tracking when adding a medication to see supply here.",
        )
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
        items(refills, key = { it.medicationId }) { r ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                colors = if (r.needsRefill) {
                    CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                } else CardDefaults.cardColors(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(r.medicationName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${r.currentCount.toInt()} ${r.unit} • ~${r.daysRemaining} days left",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (r.needsRefill) {
                        Text(
                            "Running low — time to refill",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}
