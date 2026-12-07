package ua.kpi.practical_work_1.pr6

import android.app.ActivityManager
import android.content.Context
import android.net.TrafficStats
import android.os.BatteryManager
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.random.Random

// ===================== ПЗ №25: Тестована бізнес-логіка та UI =====================
object ThermalForecastCalculator {
    fun calculateMw(gasFlowM3h: Double, efficiencyPct: Double, units: Int): Double {
        if (gasFlowM3h <= 0.0 || efficiencyPct <= 0.0 || efficiencyPct > 100.0 || units <= 0) return 0.0
        return (gasFlowM3h * 9.5 * (efficiencyPct / 100.0) * units) / 1000.0
    }
}

@Composable
fun Pz25TestingScreen() {
    var gasInput by remember { mutableStateOf("45000") }
    var effInput by remember { mutableStateOf("42") }
    var unitsInput by remember { mutableStateOf("2") }
    var resultText by remember { mutableStateOf("Натисніть «Розрахувати» для перевірки") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "ПЗ 25. Тестування (Unit + UI тести)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Екран має testTag-мітки для Compose UI-тестів, а клас ThermalForecastCalculator покритий JUnit-тестами.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = gasInput,
            onValueChange = { gasInput = it },
            label = { Text("Витрата газу на блок (м³/год)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("gas_input")
        )
        OutlinedTextField(
            value = effInput,
            onValueChange = { effInput = it },
            label = { Text("ККД турбіни (%)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("eff_input")
        )
        OutlinedTextField(
            value = unitsInput,
            onValueChange = { unitsInput = it },
            label = { Text("Кількість блоків") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("units_input")
        )

        Button(
            onClick = {
                val g = gasInput.toDoubleOrNull() ?: 0.0
                val e = effInput.toDoubleOrNull() ?: 0.0
                val u = unitsInput.toIntOrNull() ?: 0
                val res = ThermalForecastCalculator.calculateMw(g, e, u)
                resultText = "Прогнозована потужність: ${String.format(Locale.US, "%.2f", res)} МВт"
            },
            modifier = Modifier.fillMaxWidth().testTag("calc_button")
        ) {
            Text("Розрахувати")
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Text(
                text = resultText,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(14.dp).testTag("result_text")
            )
        }
    }
}

// ===================== ПЗ №26: Моніторинг ресурсів пристрою + Тема =====================
@Composable
fun Pz26ResourcesScreen(
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var cpuLoad by remember { mutableFloatStateOf(0.18f) }
    var ramUsage by remember { mutableFloatStateOf(0.55f) }
    var batteryLevel by remember { mutableFloatStateOf(0.85f) }
    var networkActivity by remember { mutableFloatStateOf(0.25f) }

    LaunchedEffect(Unit) {
        var prevBytes = TrafficStats.getTotalRxBytes() + TrafficStats.getTotalTxBytes()
        while (true) {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            ramUsage = if (memInfo.totalMem > 0) {
                ((memInfo.totalMem - memInfo.availMem).toFloat() / memInfo.totalMem.toFloat()).coerceIn(0f, 1f)
            } else 0.5f

            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val bat = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            batteryLevel = if (bat in 0..100) bat / 100f else 0.8f

            val nowBytes = TrafficStats.getTotalRxBytes() + TrafficStats.getTotalTxBytes()
            val deltaKb = ((nowBytes - prevBytes).coerceAtLeast(0L) / 1024f)
            prevBytes = nowBytes
            networkActivity = ((deltaKb / 200f) + Random.nextFloat() * 0.15f).coerceIn(0.05f, 1f)
            cpuLoad = (0.15f + Random.nextFloat() * 0.35f).coerceIn(0.05f, 1f)

            delay(1500)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "ПЗ 26. Моніторинг ресурсів пристрою",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = if (isDarkTheme) "Темна тема інтерфейсу" else "Світла тема інтерфейсу", fontWeight = FontWeight.Medium)
            Switch(checked = isDarkTheme, onCheckedChange = onToggleTheme)
        }

        ResourceProgressRow("Завантаження CPU", cpuLoad)
        ResourceProgressRow("Оперативна пам'ять (RAM)", ramUsage)
        ResourceProgressRow("Рівень батареї", batteryLevel)
        ResourceProgressRow("Мережева активність", networkActivity)
    }
}

@Composable
private fun ResourceProgressRow(label: String, progress: Float) {
    val animated by animateFloatAsState(targetValue = progress, label = "ResProg")
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, fontWeight = FontWeight.SemiBold)
            Text(text = "${(animated * 100).toInt()} %")
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { animated },
            modifier = Modifier.fillMaxWidth().height(10.dp)
        )
    }
}

// ===================== ПЗ №27: Підготовка до релізу APK/Bundle =====================
@Composable
fun Pz27ReleaseScreen() {
    val context = LocalContext.current
    var exportStatus by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "ПЗ 27. Підготовка до релізу",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Застосунок: Thermal Practice (Газова ТЕС)", fontWeight = FontWeight.Bold)
                Text("Package ID: ${context.packageName}")
                Text("Версія релізу: 1.0 (versionCode = 1)")
                Text("Мінімальний SDK: API 24 (Android 7.0) • Target: API 37")
                Text("Оптимізація: R8/ProGuard увімкнено у buildTypes.release")
                Text("Підпис: keystore (key.jks, RSA 2048-bit) для APK / AAB")
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Чек-лист публікації у Google Play:", fontWeight = FontWeight.Bold)
                Text("1. Згенеровано підписаний Android App Bundle (.aab)")
                Text("2. Перевірено Unit-тести та запуск на емуляторі API 37")
                Text("3. Підготовлено іконку 512×512, скріншоти та опис")
                Text("4. Налаштовано політику конфіденційності та рейтинг контенту")
            }
        }

        OutlinedButton(
            onClick = {
                val f = File(context.filesDir, "release_manifest_export.csv")
                f.writeText("app,version,variant,status\nThermalPractice,1.0,5-GasTES,ReadyForRelease\n")
                exportStatus = "Метадані релізу експортовано: ${f.name}"
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Експортувати метадані релізу (CSV)")
        }

        if (exportStatus.isNotEmpty()) {
            Text(text = exportStatus, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
        }
    }
}