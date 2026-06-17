package com.capsulealert.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capsulealert.feature.addmed.AddEditMedicationScreen
import com.capsulealert.feature.auth.LoginScreen
import com.capsulealert.feature.history.HistoryScreen
import com.capsulealert.feature.home.HomeScreen
import com.capsulealert.feature.medications.MedicationListScreen
import com.capsulealert.feature.onboarding.OnboardingScreen
import com.capsulealert.feature.refills.RefillsScreen
import com.capsulealert.feature.settings.SettingsScreen
import com.capsulealert.feature.splash.SplashViewModel

@Composable
fun CapsuleAlertNavHost(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val isTopLevel = TopLevelTab.entries.any { it.route == currentRoute }

    Scaffold(
        bottomBar = { if (isTopLevel) BottomBar(navController, currentRoute) },
        floatingActionButton = {
            if (currentRoute == Routes.HOME || currentRoute == Routes.MEDICATIONS) {
                FloatingActionButton(onClick = { navController.navigate(Routes.addEditMed()) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add medication")
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            composable(Routes.SPLASH) { SplashRoute(navController) }

            composable(Routes.ONBOARDING) {
                OnboardingScreen(onFinished = {
                    navController.navigate(Routes.LOGIN) { popUpTo(Routes.SPLASH) { inclusive = true } }
                })
            }

            composable(Routes.LOGIN) {
                LoginScreen(
                    onAuthenticated = { navController.navigateTopLevel(Routes.HOME) },
                    onContinueOffline = { navController.navigateTopLevel(Routes.HOME) },
                )
            }

            composable(Routes.HOME) {
                HomeScreen(onAddMedication = { navController.navigate(Routes.addEditMed()) })
            }
            composable(Routes.MEDICATIONS) {
                MedicationListScreen(
                    onAddMedication = { navController.navigate(Routes.addEditMed()) },
                    onEditMedication = { id -> navController.navigate(Routes.addEditMed(id)) },
                )
            }
            composable(Routes.HISTORY) { HistoryScreen() }
            composable(Routes.REFILLS) { RefillsScreen() }
            composable(Routes.SETTINGS) {
                SettingsScreen(onSignedOut = {
                    navController.navigate(Routes.LOGIN) { popUpTo(0) }
                })
            }

            composable(
                route = "${Routes.ADD_EDIT_MED}?${Routes.ARG_MED_ID}={${Routes.ARG_MED_ID}}",
                arguments = listOf(navArgument(Routes.ARG_MED_ID) {
                    type = NavType.StringType; nullable = true; defaultValue = null
                }),
            ) {
                AddEditMedicationScreen(onSaved = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun SplashRoute(navController: NavHostController, viewModel: SplashViewModel = hiltViewModel()) {
    val start by viewModel.startRoute.collectAsStateWithLifecycle()
    LaunchedEffect(start) {
        start?.let {
            navController.navigate(it) { popUpTo(Routes.SPLASH) { inclusive = true } }
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun BottomBar(navController: NavHostController, currentRoute: String?) {
    NavigationBar {
        TopLevelTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { navController.navigateTopLevel(tab.route) },
                icon = { Icon(tab.icon(), contentDescription = tab.label) },
                label = { Text(tab.label) },
            )
        }
    }
}

private fun TopLevelTab.icon() = when (this) {
    TopLevelTab.HOME -> Icons.Default.Home
    TopLevelTab.MEDS -> Icons.AutoMirrored.Filled.List
    TopLevelTab.HISTORY -> Icons.Default.DateRange
    TopLevelTab.REFILLS -> Icons.Default.Refresh
    TopLevelTab.SETTINGS -> Icons.Default.Settings
}

/** Navigate to a top-level tab with single-top + state restoration. */
private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
