package ua.kpi.practical_work_1.pr6

import android.graphics.Color as AndroidColor
import android.view.ViewGroup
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import kotlin.random.Random

// ===================== ПЗ №21: Анімація та динамічна візуалізація =====================
@Composable
fun Pz21AnimationScreen() {
    var powerPercent by remember { mutableFloatStateOf(65f) }
    var tempPercent by remember { mutableFloatStateOf(52f) }
    var efficiencyPercent by remember { mutableFloatStateOf(78f) }

    LaunchedEffect(powerPercent) {
        efficiencyPercent = (powerPercent * 0.85f + 15f).coerceIn(20f, 98f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "ПЗ 21. Анімований дашборд газової ТЕС",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Натисніть на шкалу (+10%) або пересувайте слайдер для плавної анімації значень і кольору.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        InteractiveAnimatedBar(
            label = "Потужність генерації (${(powerPercent * 3.5f).toInt()} МВт)",
            value = powerPercent,
            onClickIncrement = { powerPercent = ((powerPercent + 10f) % 105f).coerceAtLeast(10f) }
        )

        Slider(
            value = powerPercent,
            onValueChange = { powerPercent = it },
            valueRange = 10f..100f
        )

        InteractiveAnimatedBar(
            label = "Температура пари (${(450 + tempPercent * 1.2f).toInt()} °C)",
            value = tempPercent,
            onClickIncrement = { tempPercent = ((tempPercent + 10f) % 105f).coerceAtLeast(15f) }
        )

        InteractiveAnimatedBar(
            label = "Ефективність блока (${efficiencyPercent.toInt()} %)",
            value = efficiencyPercent,
            onClickIncrement = { efficiencyPercent = ((efficiencyPercent + 10f) % 105f).coerceAtLeast(20f) }
        )

        Button(
            onClick = {
                powerPercent = Random.nextInt(25, 98).toFloat()
                tempPercent = Random.nextInt(30, 95).toFloat()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Оновити показники (випадковий режим)")
        }
    }
}

@Composable
private fun InteractiveAnimatedBar(
    label: String,
    value: Float,
    onClickIncrement: () -> Unit
) {
    val animatedValue by animateFloatAsState(targetValue = value, label = "BarWidth")
    val animatedColor by animateColorAsState(
        targetValue = when {
            value > 75f -> Color(0xFF2E7D32)
            value > 40f -> Color(0xFFF9A825)
            else -> Color(0xFFC62828)
        },
        label = "BarColor"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClickIncrement)
    ) {
        Text(text = label, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(Color.LightGray.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
        ) {
            Box(
                modifier = Modifier
                    .width(maxWidth * (animatedValue / 100f))
                    .fillMaxHeight()
                    .background(animatedColor, RoundedCornerShape(10.dp))
            )
        }
    }
}

// ===================== ПЗ №22: Файли CSV та JSON + графік =====================
data class GasAnalyticsRecord(
    val date: String,
    val powerMw: Double,
    val status: String = "Активна"
)

@Composable
fun Pz22CsvJsonScreen() {
    val context = LocalContext.current
    val gson = remember { Gson() }
    val csvFile = remember { File(context.filesDir, "gas_tes_data.csv") }
    val jsonFile = remember { File(context.filesDir, "gas_tes_data.json") }

    var dateInput by remember { mutableStateOf("2026-12-07") }
    var powerInput by remember { mutableStateOf("245.5") }
    var statusInput by remember { mutableStateOf("Активна") }
    var records by remember { mutableStateOf<List<GasAnalyticsRecord>>(emptyList()) }
    var infoMessage by remember { mutableStateOf("Готово до збереження у CSV або JSON") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "ПЗ 22. Робота з CSV та JSON",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(text = infoMessage, style = MaterialTheme.typography.bodySmall)
        }

        item {
            OutlinedTextField(
                value = dateInput,
                onValueChange = { dateInput = it },
                label = { Text("Дата (yyyy-MM-dd)") },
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
                    value = statusInput,
                    onValueChange = { statusInput = it },
                    label = { Text("Статус") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val p = powerInput.toDoubleOrNull() ?: 0.0
                        csvFile.appendText("$dateInput,$p,$statusInput\n")
                        records = readCsv(csvFile)
                        infoMessage = "Збережено у ${csvFile.name} (записів: ${records.size})"
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Зберегти CSV") }

                Button(
                    onClick = {
                        val current = readJson(jsonFile, gson).toMutableList()
                        current.add(GasAnalyticsRecord(dateInput, powerInput.toDoubleOrNull() ?: 0.0, statusInput))
                        jsonFile.writeText(gson.toJson(current))
                        records = current
                        infoMessage = "Збережено у ${jsonFile.name} (записів: ${records.size})"
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Зберегти JSON") }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        records = readCsv(csvFile)
                        infoMessage = "Завантажено з CSV: ${records.size} записів"
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Читати CSV") }

                OutlinedButton(
                    onClick = {
                        records = readJson(jsonFile, gson)
                        infoMessage = "Завантажено з JSON: ${records.size} записів"
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Читати JSON") }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    if (csvFile.exists()) csvFile.delete()
                    if (jsonFile.exists()) jsonFile.delete()
                    records = emptyList()
                    infoMessage = "Файли CSV та JSON видалено"
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Очистити файли CSV і JSON") }
        }

        if (records.isNotEmpty()) {
            item {
                AndroidView(
                    factory = { ctx ->
                        LineChart(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 420)
                            description.isEnabled = false
                            axisRight.isEnabled = false
                            xAxis.position = XAxis.XAxisPosition.BOTTOM
                        }
                    },
                    update = { chart ->
                        val entries = records.mapIndexed { idx, r -> Entry(idx.toFloat(), r.powerMw.toFloat()) }
                        val dataSet = LineDataSet(entries, "Потужність ТЕС (МВт)").apply {
                            color = AndroidColor.BLUE
                            setCircleColor(AndroidColor.RED)
                            lineWidth = 2.5f
                            valueTextSize = 11f
                        }
                        chart.data = LineData(dataSet)
                        chart.xAxis.valueFormatter = IndexAxisValueFormatter(records.map { it.date })
                        chart.invalidate()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
            }
        }

        items(records) { rec ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = "${rec.date} • ${rec.powerMw} МВт • ${rec.status}",
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

private fun readCsv(file: File): List<GasAnalyticsRecord> {
    if (!file.exists()) return emptyList()
    return file.readLines().mapNotNull { line ->
        val parts = line.split(",")
        if (parts.size >= 2) {
            GasAnalyticsRecord(
                date = parts[0],
                powerMw = parts[1].toDoubleOrNull() ?: 0.0,
                status = parts.getOrElse(2) { "Активна" }
            )
        } else null
    }
}

private fun readJson(file: File, gson: Gson): List<GasAnalyticsRecord> {
    if (!file.exists()) return emptyList()
    return try {
        val text = file.readText()
        if (text.isBlank()) emptyList()
        else {
            val type = object : TypeToken<List<GasAnalyticsRecord>>() {}.type
            gson.fromJson(text, type)
        }
    } catch (_: Exception) {
        emptyList()
    }
}