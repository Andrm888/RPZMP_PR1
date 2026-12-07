package ua.kpi.practical_work_1.rgr

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

sealed class RgrDestination(val route: String, val label: String, val badge: String) {
    data object Dashboard : RgrDestination("rgr_dashboard", "Монітор", "⚡")
    data object Database : RgrDestination("rgr_database", "Журнал", "☰")
    data object Network : RgrDestination("rgr_network", "API", "◈")
    data object Map : RgrDestination("rgr_map", "Мапа", "◎")
    data object Analytics : RgrDestination("rgr_analytics", "Звіти", "▤")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RgrApp(
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit
) {
    val navController = rememberNavController()
    val tabs = listOf(
        RgrDestination.Dashboard,
        RgrDestination.Database,
        RgrDestination.Network,
        RgrDestination.Map,
        RgrDestination.Analytics
    )
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "ThermalMonitor • Газова ТЕС",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEach { dest ->
                    NavigationBarItem(
                        selected = currentRoute == dest.route,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Text(dest.badge, style = MaterialTheme.typography.titleMedium) },
                        label = { Text(dest.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = RgrDestination.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(RgrDestination.Dashboard.route) { RgrDashboardScreen() }
            composable(RgrDestination.Database.route) { RgrDatabaseScreen() }
            composable(RgrDestination.Network.route) { RgrNetworkScreen() }
            composable(RgrDestination.Map.route) { RgrMapScreen() }
            composable(RgrDestination.Analytics.route) {
                RgrAnalyticsScreen(isDarkTheme = isDarkTheme, onToggleTheme = onToggleTheme)
            }
        }
    }
}