package ua.kpi.practical_work_1.pr2

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import java.util.Locale

sealed class ThermalRoute(val route: String) {
    data object MainMenu : ThermalRoute("thermal_menu")
    data object OperatorProfile : ThermalRoute("thermal_profile")
    data object Forecast : ThermalRoute("thermal_forecast")
    data object Details : ThermalRoute("thermal_details")
}

@Composable
fun Pz5NavigationScreen() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ThermalRoute.MainMenu.route,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(ThermalRoute.MainMenu.route) {
            ThermalMainMenu(navController)
        }
        composable(ThermalRoute.OperatorProfile.route) {
            OperatorProfileScreen(navController)
        }
        composable(
            route = "${ThermalRoute.Forecast.route}/{operatorName}",
            arguments = listOf(navArgument("operatorName") { type = NavType.StringType })
        ) { backStackEntry ->
            val name = Uri.decode(backStackEntry.arguments?.getString("operatorName") ?: "Оператор")
            ThermalForecastScreen(navController, name)
        }
        composable(
            route = "${ThermalRoute.Details.route}/{turbinesCount}",
            arguments = listOf(navArgument("turbinesCount") { type = NavType.IntType })
        ) { backStackEntry ->
            val count = backStackEntry.arguments?.getInt("turbinesCount") ?: 1
            ThermalDetailsScreen(navController, count)
        }
    }
}

@Composable
private fun ThermalMainMenu(navController: NavHostController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "ПЗ 5. Головне меню ТЕС",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Навігація на базі Jetpack Navigation Compose",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { navController.navigate(ThermalRoute.OperatorProfile.route) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Профіль оператора ТЕС")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                val defaultName = Uri.encode("Черговий інженер")
                navController.navigate("${ThermalRoute.Forecast.route}/$defaultName")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Прогноз генерації газової ТЕС")
        }
    }
}

@Composable
private fun OperatorProfileScreen(navController: NavHostController) {
    var name by rememberSaveable { mutableStateOf("Андрій Мілюков") }
    var shift by rememberSaveable { mutableStateOf("Зміна № 1 (Котлотурбінний цех)") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Профіль оператора",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Ім'я оператора") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = shift,
            onValueChange = { shift = it },
            label = { Text("Підрозділ / зміна") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                val safeName = Uri.encode(name.ifBlank { "Оператор" })
                navController.navigate("${ThermalRoute.Forecast.route}/$safeName")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Перейти до прогнозу з профілем")
        }

        OutlinedButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Повернутися в головне меню")
        }
    }
}

@Composable
private fun ThermalForecastScreen(navController: NavHostController, operatorName: String) {
    var turbinesInput by rememberSaveable { mutableStateOf("3") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Вітаємо, $operatorName!",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Розрахунок очікуваної потужності газотурбінних блоків",
            style = MaterialTheme.typography.bodyMedium
        )

        OutlinedTextField(
            value = turbinesInput,
            onValueChange = { turbinesInput = it },
            label = { Text("Кількість активних газових турбін") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val count = (turbinesInput.toIntOrNull() ?: 1).coerceAtLeast(1)
                navController.navigate("${ThermalRoute.Details.route}/$count")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Розрахувати та відкрити деталі")
        }

        OutlinedButton(
            onClick = { navController.popBackStack(ThermalRoute.MainMenu.route, inclusive = false) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Повернутися в меню")
        }
    }
}

@Composable
private fun ThermalDetailsScreen(navController: NavHostController, turbinesCount: Int) {
    val expectedPowerMw = turbinesCount * 115.0
    val expectedGasFlow = turbinesCount * 26500

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Деталі прогнозу газової ТЕС",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailRow("Активних турбін:", "$turbinesCount шт.")
                DetailRow("Очікувана потужність:", "${String.format(Locale.US, "%.1f", expectedPowerMw)} МВт")
                DetailRow("Орієнтовна витрата газу:", "$expectedGasFlow м³/год")
            }
        }

        Button(
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Назад до прогнозу")
        }

        OutlinedButton(
            onClick = { navController.popBackStack(ThermalRoute.MainMenu.route, inclusive = false) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Повернутися в головне меню")
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 16.sp)
        Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}