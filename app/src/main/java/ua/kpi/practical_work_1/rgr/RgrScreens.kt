package ua.kpi.practical_work_1.rgr

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.location.Location
import android.location.LocationManager
import android.os.BatteryManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.mikephil.charting.charts.CombinedChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.CombinedData
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.gson.Gson
import kotlinx.coroutines.delay
import ua.kpi.practical_work_1.pr2.Pz8RoomViewModel
import ua.kpi.practical_work_1.pr2.ThermalAppDatabase
import ua.kpi.practical_work_1.pr2.ThermalRepository
import ua.kpi.practical_work_1.pr4.OsmStationMap
import ua.kpi.practical_work_1.pr4.SortOption
import ua.kpi.practical_work_1.pr4.ThermalMapListViewModel
import ua.kpi.practical_work_1.pr6.ThermalForecastCalculator
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

// ===================== МОДУЛЬ 1: Моніторинг ТЕС (Flow + Анімації + Калькулятор) =====================
@Composable
fun RgrDashboardScreen(viewModel: RgrDashboardViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    var gasCalc by remember { mutableStateOf("45000") }
    var effCalc by remember { mutableStateOf("42") }
    var unitsCalc by remember { mutableStateOf("2") }
    var calcResult by remember { mutableStateOf("359.10 МВт") }

    val loadFraction = (state.powerMw / 360f).coerceIn(0.05f, 1f)
    val animatedLoad by animateFloatAsState(targetValue = loadFraction, label = "LoadBar")
    val barColor by animateColorAsState(
        targetValue = when {
            state.powerMw > 290 -> Color(0xFFC62828)
            state.powerMw > 180 -> Color(0xFF2E7D32)
            else -> Color(0xFFF9A825)
        },
        label = "LoadColor"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Оперативний моніторинг газової ТЕС",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Активна потужність: ${state.powerMw} МВт",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text("Витрата природного газу: ${state.gasFlowM3h} м³/год")
                Text("Температура пари: ${state.steamTempC} °C  •  ККД: ${state.efficiencyPct} %")
                Text(text = state.status, style = MaterialTheme.typography.bodySmall)

                Spacer(modifier = Modifier.height(4.dp))
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .background(Color.LightGray.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .width(maxWidth * animatedLoad)
                            .fillMaxHeight()
                            .background(barColor, RoundedCornerShape(8.dp))
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Базовий", "Піковий", "Економ").forEach { mode ->
                FilterChip(
                    selected = state.mode == mode,
                    onClick = { viewModel.setMode(mode) },
                    label = { Text(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Button(
            onClick = { viewModel.toggleStreaming() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state.isStreaming) "Зупинити потік телеметрії (Flow)" else "Запустити потік телеметрії (Flow)")
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Калькулятор потужності енергоблоків", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gasCalc,
                        onValueChange = { gasCalc = it },
                        label = { Text("Газ (м³/год)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = effCalc,
                        onValueChange = { effCalc = it },
                        label = { Text("ККД %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                    OutlinedTextField(
                        value = unitsCalc,
                        onValueChange = { unitsCalc = it },
                        label = { Text("Блоки") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.55f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Результат: $calcResult", fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = {
                        val res = ThermalForecastCalculator.calculateMw(
                            gasCalc.toDoubleOrNull() ?: 0.0,
                            effCalc.toDoubleOrNull() ?: 0.0,
                            unitsCalc.toIntOrNull() ?: 0
                        )
                        calcResult = "${String.format(Locale.US, "%.2f", res)} МВт"
                    }) { Text("Розрахувати") }
                }
            }
        }
    }
}

// ===================== МОДУЛЬ 2: Локальний журнал БД (Room + CSV/JSON експорт) =====================
@Composable
fun RgrDatabaseScreen() {
    val context = LocalContext.current
    val repository = remember { ThermalRepository(ThermalAppDatabase.getInstance(context).thermalRecordDao()) }
    val viewModel: Pz8RoomViewModel = viewModel(factory = Pz8RoomViewModel.Factory(repository))

    val records by viewModel.records.collectAsState()
    val avgPower by viewModel.averagePower.collectAsState()

    var unitName by remember { mutableStateOf("Енергоблок № 1") }
    var powerInput by remember { mutableStateOf("235.0") }
    var gasInput by remember { mutableStateOf("54800") }
    var tempInput by remember { mutableStateOf("542") }
    var exportStatus by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Журнал показників (Room Database)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            OutlinedTextField(
                value = unitName,
                onValueChange = { unitName = it },
                label = { Text("Назва енергоблока") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = powerInput,
                    onValueChange = { powerInput = it },
                    label = { Text("Потужність (МВт)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = tempInput,
                    onValueChange = { tempInput = it },
                    label = { Text("Пара (°C)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = gasInput,
                onValueChange = { gasInput = it },
                label = { Text("Витрата газу (м³/год)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val p = powerInput.toDoubleOrNull()
                        val g = gasInput.toDoubleOrNull()
                        val t = tempInput.toDoubleOrNull()
                        if (unitName.isNotBlank() && p != null && g != null && t != null) {
                            viewModel.addRecord(unitName.trim(), p, g, t)
                            unitName = "Енергоблок № ${records.size + 2}"
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Зберегти в Room") }

                OutlinedButton(
                    onClick = {
                        val jsonFile = File(context.filesDir, "rgr_thermal_export.json")
                        jsonFile.writeText(Gson().toJson(records))
                        exportStatus = "Експортовано ${records.size} записів у ${jsonFile.name}"
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Експорт JSON") }
            }
            if (exportStatus.isNotEmpty()) {
                Text(text = exportStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(
                    text = "Записів у SQLite: ${records.size}  |  Середня потужність: ${String.format(Locale.US, "%.1f", avgPower)} МВт",
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        items(records, key = { it.id }) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.unitName, fontWeight = FontWeight.Bold)
                        Text("${item.powerMw} МВт • Газ: ${item.gasFlowM3h} м³/год • ${item.temperatureC} °C", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { viewModel.deleteRecord(item) }) { Text("Видалити") }
                }
            }
        }
    }
}

// ===================== МОДУЛЬ 3: Мережа (Retrofit REST API + JWT Auth) =====================
@Composable
fun RgrNetworkScreen() {
    val context = LocalContext.current
    val viewModel: RgrNetworkViewModel = viewModel(factory = RgrNetworkViewModel.Factory(context))
    val stations by viewModel.stations.collectAsState()
    val statsMap by viewModel.statsMap.collectAsState()
    val role by viewModel.role.collectAsState()
    val token by viewModel.token.collectAsState()
    val message by viewModel.message.collectAsState()

    var username by remember { mutableStateOf("admin") }
    var password by remember { mutableStateOf("admin123") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Диспетчерський API та авторизація",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(text = message, style = MaterialTheme.typography.bodySmall)
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (token == null) {
                        Text("Авторизація оператора (JWT)", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("Логін") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Пароль") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = { viewModel.login(username, password) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Увійти та отримати JWT") }
                    } else {
                        Text("Активна сесія: $role", fontWeight = FontWeight.Bold)
                        Text("Bearer: ${token?.take(36)}...", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { viewModel.logout() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Вийти з облікового запису")
                        }
                    }
                }
            }
        }

        items(stations, key = { it.id }) { st ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(st.name, fontWeight = FontWeight.Bold)
                    Text("${st.location} • Встановлена потужність: ${st.capacityMw} МВт")
                    statsMap[st.id]?.let { s ->
                        Text(
                            text = "Середня генерація: ${s.averagePowerMw} МВт • Газ: ${s.averageGasM3h} м³/год • ККД: ${s.efficiencyPercent}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedButton(onClick = { viewModel.loadStats(st.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Завантажити статистику (GET /stats)")
                    }
                }
            }
        }
    }
}

// ===================== МОДУЛЬ 4: Мапа ТЕС, фільтрація та GPS =====================
@Composable
fun RgrMapScreen(viewModel: ThermalMapListViewModel = viewModel()) {
    val context = LocalContext.current
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedType by viewModel.selectedType.collectAsState()
    val filtered by viewModel.filteredStations.collectAsState()
    val selectedId by viewModel.selectedStationId.collectAsState()
    var gpsCoords by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var gpsText by remember { mutableStateOf("GPS: натисніть для визначення позиції") }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            val loc = getRgrLocationSafe(context)
            val lat = loc?.latitude ?: 50.4501
            val lon = loc?.longitude ?: 30.5234
            gpsCoords = lat to lon
            gpsText = "GPS: %.4f, %.4f".format(lat, lon)
        } else {
            gpsText = "Доступ до GPS відхилено"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Карта газових ТЕС та геолокація",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.updateSearch(it) },
                label = { Text("Пошук станції") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (fine) {
                    val loc = getRgrLocationSafe(context)
                    val lat = loc?.latitude ?: 50.4501
                    val lon = loc?.longitude ?: 30.5234
                    gpsCoords = lat to lon
                    gpsText = "GPS: %.4f, %.4f".format(lat, lon)
                } else {
                    launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
            }) { Text("GPS") }
        }

        Text(text = gpsText, style = MaterialTheme.typography.bodySmall)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Всі", "Парогазова", "Газотурбінна").forEach { t ->
                FilterChip(
                    selected = selectedType == t,
                    onClick = { viewModel.updateType(t) },
                    label = { Text(t) }
                )
            }
            FilterChip(
                selected = false,
                onClick = { viewModel.updateSort(SortOption.POWER_DESC) },
                label = { Text("МВт ↓") }
            )
        }

        OsmStationMap(
            stations = filtered,
            selectedStationId = selectedId,
            onStationSelected = { viewModel.selectStation(it) },
            userLocation = gpsCoords,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clipToBounds()
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filtered, key = { it.id }) { st ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.selectStation(st.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (st.id == selectedId)
                            MaterialTheme.colorScheme.secondaryContainer
                        else
                            MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(st.name, fontWeight = FontWeight.Bold)
                        Text("${st.type} • ${st.city} • ${st.powerMw} МВт", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun getRgrLocationSafe(context: Context): Location? {
    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.minByOrNull { it.accuracy }
    } catch (_: Exception) {
        null
    }
}

// ===================== МОДУЛЬ 5: Аналітика (Графік + PDF + Ресурси + Тема) =====================
@Composable
fun RgrAnalyticsScreen(
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var pdfInfo by remember { mutableStateOf("Натисніть кнопку для формування аналітичного PDF-звіту") }
    var ramUsage by remember { mutableFloatStateOf(0.45f) }
    var batteryLevel by remember { mutableFloatStateOf(0.95f) }

    LaunchedEffect(Unit) {
        while (true) {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            if (mi.totalMem > 0) ramUsage = ((mi.totalMem - mi.availMem).toFloat() / mi.totalMem).coerceIn(0f, 1f)
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val b = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            if (b in 0..100) batteryLevel = b / 100f
            delay(2000)
        }
    }

    val hours = listOf("00:00", "04:00", "08:00", "12:00", "16:00", "20:00")
    val fact = listOf(195f, 178f, 265f, 290f, 310f, 275f)
    val forecast = listOf(200f, 185f, 255f, 285f, 305f, 280f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Аналітика, звіти та діагностика",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Добовий графік: Факт vs Прогноз (МВт)", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                AndroidView(
                    factory = { ctx ->
                        CombinedChart(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 480)
                            description.isEnabled = false
                            axisRight.isEnabled = false
                            xAxis.position = XAxis.XAxisPosition.BOTTOM
                            xAxis.granularity = 1f
                        }
                    },
                    update = { chart ->
                        val barEntries = fact.mapIndexed { i, v -> BarEntry(i.toFloat(), v) }
                        val lineEntries = forecast.mapIndexed { i, v -> Entry(i.toFloat(), v) }
                        val barSet = BarDataSet(barEntries, "Факт (МВт)").apply {
                            color = AndroidColor.rgb(126, 87, 194)
                            valueTextSize = 10f
                        }
                        val lineSet = LineDataSet(lineEntries, "Прогноз (МВт)").apply {
                            color = AndroidColor.rgb(21, 101, 192)
                            lineWidth = 2.5f
                            circleRadius = 4f
                            valueTextSize = 10f
                        }
                        chart.data = CombinedData().apply {
                            setData(BarData(barSet).apply { barWidth = 0.55f })
                            setData(LineData(lineSet))
                        }
                        chart.xAxis.valueFormatter = IndexAxisValueFormatter(hours)
                        chart.invalidate()
                    },
                    modifier = Modifier.fillMaxWidth().height(210.dp)
                )
            }
        }

        Button(
            onClick = {
                val f = createRgrPdf(context, hours, fact, forecast)
                pdfInfo = if (f != null) "PDF збережено: ${f.name} (${f.length() / 1024} КБ)" else "Помилка створення PDF"
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Сформувати PDF-звіт зміни") }

        Text(text = pdfInfo, style = MaterialTheme.typography.bodySmall)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isDarkTheme) "Темна тема застосунку" else "Світла тема застосунку", fontWeight = FontWeight.Bold)
                    Switch(checked = isDarkTheme, onCheckedChange = onToggleTheme)
                }
                Text("Оперативна пам'ять (RAM): ${(ramUsage * 100).toInt()} %")
                LinearProgressIndicator(progress = { ramUsage }, modifier = Modifier.fillMaxWidth())
                Text("Рівень батареї пристрою: ${(batteryLevel * 100).toInt()} %")
                LinearProgressIndicator(progress = { batteryLevel }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

private fun createRgrPdf(context: Context, hours: List<String>, fact: List<Float>, forecast: List<Float>): File? {
    return try {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val title = Paint().apply { textSize = 17f; isFakeBoldText = true; color = AndroidColor.BLACK }
        val body = Paint().apply { textSize = 12f; color = AndroidColor.BLACK }
        page.canvas.drawText("Аналітичний звіт газової ТЕС (ThermalMonitor)", 40f, 60f, title)
        var y = 100f
        hours.indices.forEach { i ->
            page.canvas.drawText("${hours[i]}  |  Факт: ${fact[i].toInt()} МВт  |  Прогноз: ${forecast[i].toInt()} МВт", 40f, y, body)
            y += 24f
        }
        doc.finishPage(page)
        val out = File(context.filesDir, "ThermalMonitor_RGR_Report.pdf")
        FileOutputStream(out).use { doc.writeTo(it) }
        doc.close()
        out
    } catch (_: Exception) {
        null
    }
}