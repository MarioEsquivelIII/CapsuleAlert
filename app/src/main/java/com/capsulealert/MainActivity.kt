package com.capsulealert

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.capsulealert.app.navigation.CapsuleAlertNavHost
import com.capsulealert.core.designsystem.theme.CapsuleAlertTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single-activity host. All UI is Compose; navigation is handled by
 * [CapsuleAlertNavHost]. [@AndroidEntryPoint] enables ViewModel injection.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}

@Composable
private fun App() {
    CapsuleAlertTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            CapsuleAlertNavHost()
        }
    }
}
