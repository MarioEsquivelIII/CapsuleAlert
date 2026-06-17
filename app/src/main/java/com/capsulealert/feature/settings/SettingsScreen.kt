package com.capsulealert.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capsulealert.core.designsystem.component.PrimaryButton
import com.capsulealert.core.designsystem.component.SectionHeader

/**
 * Settings: the "don't forget your meds" primary-location safeguard, permission
 * status, and sign out. The location is entered as lat/lng here; a production build
 * swaps in a map picker (Routes documented in the plan).
 */
@Composable
fun SettingsScreen(
    onSignedOut: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val location by viewModel.primaryLocation.collectAsStateWithLifecycle()

    var label by remember { mutableStateOf("Home") }
    var lat by remember { mutableStateOf("") }
    var lng by remember { mutableStateOf("") }
    var radius by remember { mutableStateOf("150") }
    var enabled by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionHeader("Don't-forget-your-meds")
        Text(
            "Set your primary location. When you leave it, CapsuleAlert reminds you to bring your medication.",
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodyLarge,
        )

        location?.let {
            Text(
                "Current: ${it.label} (${it.latitude}, ${it.longitude}), ${it.radiusMeters.toInt()}m, " +
                    if (it.geofenceEnabled) "enabled" else "disabled",
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(label, { label = it }, label = { Text("Label") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(lat, { lat = it }, label = { Text("Latitude") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(lng, { lng = it }, label = { Text("Longitude") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(radius, { radius = it.filter { c -> c.isDigit() } }, label = { Text("Radius (m)") }, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = enabled, onCheckedChange = { enabled = it })
                Text("Enable geofence", modifier = Modifier.padding(start = 8.dp))
            }
            if (!viewModel.backgroundLocationGranted) {
                Text(
                    "Background location permission is required for this feature.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            PrimaryButton(
                text = "Save primary location",
                enabled = lat.toDoubleOrNull() != null && lng.toDoubleOrNull() != null,
                onClick = {
                    viewModel.savePrimaryLocation(
                        label = label,
                        latitude = lat.toDouble(),
                        longitude = lng.toDouble(),
                        radiusMeters = radius.toFloatOrNull() ?: 150f,
                        enabled = enabled,
                    )
                },
            )
        }

        SectionHeader("Account")
        OutlinedButton(
            onClick = { viewModel.signOut(); onSignedOut() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) { Text("Sign out") }
    }
}
