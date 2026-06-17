package com.capsulealert.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.capsulealert.data.local.DoseStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * One dose on the "Today" timeline. Shows the med, the scheduled time, and (when
 * still pending) large Taken / Skip actions. Status drives the accent colour.
 */
@Composable
fun DoseCard(
    medicationName: String,
    strength: String?,
    doseAmount: String?,
    colorHex: String?,
    scheduledTime: Long,
    status: DoseStatus,
    onTaken: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    zone: ZoneId = ZoneId.systemDefault(),
) {
    Card(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = statusContainer(status)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MedAvatar(name = medicationName, colorHex = colorHex)

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    medicationName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                val detail = listOfNotNull(doseAmount, strength).joinToString(" • ")
                if (detail.isNotEmpty()) {
                    Text(detail, style = MaterialTheme.typography.bodyLarge)
                }
                Text(
                    text = TIME_FMT.format(Instant.ofEpochMilli(scheduledTime).atZone(zone)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (status != DoseStatus.PENDING) {
                    Text(
                        text = status.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = statusAccent(status),
                    )
                }
            }

            if (status == DoseStatus.PENDING) {
                FilledTonalIconButton(onClick = onSkip) {
                    Icon(Icons.Default.Close, contentDescription = "Skip $medicationName")
                }
                FilledTonalIconButton(onClick = onTaken) {
                    Icon(Icons.Default.Check, contentDescription = "Mark $medicationName taken")
                }
            }
        }
    }
}

@Composable
private fun statusContainer(status: DoseStatus): Color = when (status) {
    DoseStatus.TAKEN, DoseStatus.LATE -> MaterialTheme.colorScheme.secondaryContainer
    DoseStatus.MISSED -> MaterialTheme.colorScheme.errorContainer
    DoseStatus.SKIPPED -> MaterialTheme.colorScheme.surfaceVariant
    DoseStatus.PENDING -> MaterialTheme.colorScheme.surface
}

@Composable
private fun statusAccent(status: DoseStatus): Color = when (status) {
    DoseStatus.TAKEN, DoseStatus.LATE -> MaterialTheme.colorScheme.primary
    DoseStatus.MISSED -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
