package ua.kpi.practical_work_1.pr4

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel

// ===================== ПЗ №13: Flow та Coroutines =====================
@Composable
fun Pz13FlowScreen(viewModel: Pz13FlowViewModel = viewModel()) {
    val sensor by viewModel.sensorPowerMw.collectAsState()
    val forecast by viewModel.forecastPowerMw.collectAsState()
    val combined by viewModel.combinedPowerMw.collectAsState()
    val gasFlow by viewModel.gasFlowM3h.collectAsState()
    val status by viewModel.status.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "ПЗ 13. Flow і Coroutines (Газова ТЕС)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Два асинхронні потоки (датчик турбіни та прогноз) об'єднуються через combine із retryWhen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        MetricCard(title = "Датчик турбіни (map × 1.02)", value = "$sensor МВт")
        MetricCard(title = "Прогнозна модель генерації", value = "$forecast МВт")
        MetricCard(
            title = "Об'єднана потужність (60% + 40%)",
            value = "$combined МВт  •  Газ: $gasFlow м³/год",
            highlighted = true
        )

        Text(
            text = "Стан: $status",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { viewModel.startStreams() },
                enabled = !isRunning,
                modifier = Modifier.weight(1f)
            ) { Text("Старт") }

            OutlinedButton(
                onClick = { viewModel.stopStreams() },
                enabled = isRunning,
                modifier = Modifier.weight(1f)
            ) { Text("Стоп") }
        }

        OutlinedButton(
            onClick = { viewModel.simulateTransientError() },
            enabled = isRunning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Симулювати збій датчика (перевірка retryWhen)")
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, highlighted: Boolean = false) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted)
                MaterialTheme.colorScheme.secondaryContainer
            else
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodySmall)
            Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ===================== ПЗ №14: LazyColumn і мапа =====================
@Composable
fun Pz14ListMapScreen(viewModel: ThermalMapListViewModel = viewModel()) {
    val selectedId by viewModel.selectedStationId.collectAsState()
    var detailStation by remember { mutableStateOf<ThermalStation?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "ПЗ 14. Динамічний список і мапа ТЕС",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        OsmStationMap(
            stations = viewModel.stations,
            selectedStationId = selectedId,
            onStationSelected = { id ->
                viewModel.selectStation(id)
                detailStation = viewModel.stations.find { it.id == id }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
        )

        Text(
            text = "Натисніть картку або маркер на мапі для синхронізації:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(viewModel.stations, key = { it.id }) { st ->
                StationCardItem(
                    station = st,
                    isSelected = st.id == selectedId,
                    onClick = { viewModel.selectStation(st.id) }
                )
            }
        }
    }

    detailStation?.let { st ->
        AlertDialog(
            onDismissRequest = { detailStation = null },
            title = { Text(st.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${st.city} • ${st.type} ТЕС • ${st.powerMw} МВт")
                    Text("Витрата газу: ${st.gasFlowM3h} м³/год")
                    Text("Статус: ${if (st.isActive) "активна" else "на ремонті"}")
                    Text("Координати: %.4f, %.4f".format(st.latitude, st.longitude))
                }
            },
            confirmButton = {
                TextButton(onClick = { detailStation = null }) { Text("Закрити") }
            }
        )
    }
}

// ===================== ПЗ №15: Пошук, фільтрація та сортування =====================
@Composable
fun Pz15FilterSortScreen(viewModel: ThermalMapListViewModel = viewModel()) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedType by viewModel.selectedType.collectAsState()
    val onlyActive by viewModel.onlyActive.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val filtered by viewModel.filteredStations.collectAsState()
    val selectedId by viewModel.selectedStationId.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "ПЗ 15. Пошук, фільтрація і сортування",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.updateSearch(it) },
            label = { Text("Пошук за назвою або містом") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "Тільки активні станції", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = onlyActive, onCheckedChange = { viewModel.updateOnlyActive(it) })
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Всі", "Парогазова", "Газотурбінна").forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { viewModel.updateType(type) },
                    label = { Text(type) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SortOption.entries.forEach { option ->
                FilterChip(
                    selected = sortOption == option,
                    onClick = { viewModel.updateSort(option) },
                    label = { Text(option.label) }
                )
            }
        }

        Text(
            text = "Знайдено об'єктів: ${filtered.size}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { st ->
                StationCardItem(
                    station = st,
                    isSelected = st.id == selectedId,
                    onClick = { viewModel.selectStation(st.id) }
                )
            }
        }
    }
}

// ===================== ПЗ №16: GPS та інтерактивна мапа =====================
@Composable
fun Pz16GpsMapScreen(viewModel: ThermalMapListViewModel = viewModel()) {
    val context = LocalContext.current
    val selectedId by viewModel.selectedStationId.collectAsState()
    var gpsStatus by remember { mutableStateOf("Дозвіл GPS ще не запитувався") }
    var userLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val loc = getLastKnownLocationSafe(context)
            if (loc != null) {
                userLocation = loc.latitude to loc.longitude
                gpsStatus = "GPS отримано: %.4f, %.4f".format(loc.latitude, loc.longitude)
            } else {
                userLocation = 50.4501 to 30.5234
                gpsStatus = "Дозвіл надано (демо-позиція емулятора: 50.4501, 30.5234)"
            }
        } else {
            gpsStatus = "У доступі до GPS відмовлено користувачем"
        }
    }

    val selectedStation = viewModel.stations.find { it.id == selectedId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "ПЗ 16. GPS та інтерактивна мапа ТЕС",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Button(
            onClick = {
                val fineGranted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                val coarseGranted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                if (fineGranted || coarseGranted) {
                    val loc = getLastKnownLocationSafe(context)
                    if (loc != null) {
                        userLocation = loc.latitude to loc.longitude
                        gpsStatus = "GPS отримано: %.4f, %.4f".format(loc.latitude, loc.longitude)
                    } else {
                        userLocation = 50.4501 to 30.5234
                        gpsStatus = "Провайдер без фіксації — показано базову точку (Київ)"
                    }
                } else {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Моє місцезнаходження (GPS)")
        }

        Text(text = gpsStatus, style = MaterialTheme.typography.bodySmall)

        OsmStationMap(
            stations = viewModel.stations,
            selectedStationId = selectedId,
            onStationSelected = { viewModel.selectStation(it) },
            userLocation = userLocation,
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
        )

        Text(
            text = "Обрано: ${selectedStation?.name ?: "не обрано"}",
            fontWeight = FontWeight.SemiBold
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(viewModel.stations, key = { it.id }) { st ->
                StationCardItem(
                    station = st,
                    isSelected = st.id == selectedId,
                    onClick = { viewModel.selectStation(st.id) }
                )
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun getLastKnownLocationSafe(context: Context): Location? {
    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = lm.getProviders(true)
        var best: Location? = null
        for (provider in providers) {
            val l = lm.getLastKnownLocation(provider) ?: continue
            if (best == null || l.accuracy < best.accuracy) {
                best = l
            }
        }
        best
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun StationCardItem(
    station: ThermalStation,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.secondaryContainer
            else
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = station.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = "${station.type} • ${station.city} • ${station.powerMw} МВт")
            Text(
                text = "Стан: ${if (station.isActive) "активна" else "на ремонті"} • Оновлено: ${station.lastUpdate}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}