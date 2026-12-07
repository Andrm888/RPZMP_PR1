package ua.kpi.practical_work_1.pr5

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

data class GasPlantSensorReading(
    val id: String,
    val label: String,
    val unit: String,
    val value: Float
)

@Composable
fun Pr5Lesson17Screen(
    level: Pr5Level,
    sensorManager: SensorManager
) {
    val accelerometer = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    val lightSensor = remember { sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT) }
    val gyroscope = remember { sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) }

    when (level) {
        Pr5Level.BASIC -> Lesson17Basic(sensorManager, accelerometer)
        Pr5Level.MEDIUM -> Lesson17Medium(sensorManager, accelerometer, lightSensor, gyroscope)
        Pr5Level.ADVANCED -> Lesson17Advanced(sensorManager, accelerometer, lightSensor, gyroscope)
    }
}

@Composable
private fun Lesson17Basic(sensorManager: SensorManager, accelerometer: Sensor?) {
    var vibration by remember { mutableFloatStateOf(0f) }

    DisposableEffect(accelerometer) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    val mag = sqrt(
                        it.values[0] * it.values[0] +
                                it.values[1] * it.values[1] +
                                it.values[2] * it.values[2]
                    )
                    if (mag.isFinite()) vibration = mag
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        accelerometer?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            "Базовий рівень: Вібрація газової турбіни (Акселерометр)",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(12.dp))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Поточна величина прискорення:", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "${"%.2f".format(vibration)} m/s²",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }
    }
}

@Composable
private fun Lesson17Medium(
    sensorManager: SensorManager,
    accelerometer: Sensor?,
    lightSensor: Sensor?,
    gyroscope: Sensor?
) {
    var accelVal by remember { mutableFloatStateOf(0f) }
    var lightVal by remember { mutableFloatStateOf(0f) }
    var gyroVal by remember { mutableFloatStateOf(0f) }

    DisposableEffect(Unit) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let { ev ->
                    when (ev.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER -> {
                            val v = sqrt(
                                ev.values[0] * ev.values[0] +
                                        ev.values[1] * ev.values[1] +
                                        ev.values[2] * ev.values[2]
                            )
                            if (v.isFinite()) accelVal = v
                        }
                        Sensor.TYPE_LIGHT -> if (ev.values[0].isFinite()) lightVal = ev.values[0]
                        Sensor.TYPE_GYROSCOPE -> {
                            val v = sqrt(
                                ev.values[0] * ev.values[0] +
                                        ev.values[1] * ev.values[1] +
                                        ev.values[2] * ev.values[2]
                            )
                            if (v.isFinite()) gyroVal = v
                        }
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        listOfNotNull(accelerometer, lightSensor, gyroscope).forEach {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val cards = listOf(
        Triple("Вібрація турбіни (Акселерометр)", "${"%.2f".format(accelVal)} m/s²", "Контроль механічного дисбалансу ротора"),
        Triple("Інтенсивність полум'я (Датчик світла)", "${"%.1f".format(lightVal)} lx", "Оптичний моніторинг камери згоряння газу"),
        Triple("Кутова швидкість вала (Гіроскоп)", "${"%.2f".format(gyroVal)} rad/s", "Контроль стабільності обертання турбіни")
    )

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            "Середній рівень: Мультисенсорний моніторинг ТЕС",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(cards) { (title, value, desc) ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        Text(value, style = MaterialTheme.typography.headlineSmall)
                        Text(desc, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun Lesson17Advanced(
    sensorManager: SensorManager,
    accelerometer: Sensor?,
    lightSensor: Sensor?,
    gyroscope: Sensor?
) {
    var readings by remember {
        mutableStateOf(
            mapOf(
                "accel" to GasPlantSensorReading("accel", "Вібрація турбіни (Accel)", "m/s²", 0f),
                "light" to GasPlantSensorReading("light", "Контроль полум'я (Light)", "lx", 0f),
                "gyro" to GasPlantSensorReading("gyro", "Обертання ротора (Gyro)", "rad/s", 0f)
            )
        )
    }
    var enabledIds by remember { mutableStateOf(setOf("accel", "light", "gyro")) }
    var threshold by remember { mutableFloatStateOf(12f) }
    var onlyAlerts by remember { mutableStateOf(false) }
    var sortByValueDesc by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let { ev ->
                    val (id, value) = when (ev.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER -> "accel" to sqrt(
                            ev.values[0] * ev.values[0] +
                                    ev.values[1] * ev.values[1] +
                                    ev.values[2] * ev.values[2]
                        )
                        Sensor.TYPE_LIGHT -> "light" to ev.values[0]
                        Sensor.TYPE_GYROSCOPE -> "gyro" to sqrt(
                            ev.values[0] * ev.values[0] +
                                    ev.values[1] * ev.values[1] +
                                    ev.values[2] * ev.values[2]
                        )
                        else -> return
                    }
                    if (value.isFinite()) {
                        val current = readings[id] ?: return
                        readings = readings + (id to current.copy(value = value))
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        listOfNotNull(accelerometer, lightSensor, gyroscope).forEach {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val displayed = readings.values
        .filter { it.id in enabledIds }
        .filter { !onlyAlerts || it.value > threshold }
        .let { list ->
            if (sortByValueDesc) list.sortedByDescending { it.value }
            else list.sortedBy { it.label }
        }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            "Просунутий рівень: Інтерактивна панель ТЕС",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(6.dp))

        // Вибір активних сенсорів
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("accel" to "Accel", "light" to "Light", "gyro" to "Gyro").forEach { (id, name) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = id in enabledIds,
                        onCheckedChange = { checked ->
                            enabledIds = if (checked) enabledIds + id else enabledIds - id
                        }
                    )
                    Text(name, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Налаштування порогу
        Text("Поріг аварійного сповіщення: ${"%.1f".format(threshold)}")
        Slider(
            value = threshold,
            onValueChange = { threshold = it },
            valueRange = 0f..50f,
            steps = 49
        )

        // Фільтрація та сортування
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = onlyAlerts,
                onClick = { onlyAlerts = !onlyAlerts },
                label = { Text("Лише перевищення") }
            )
            FilterChip(
                selected = sortByValueDesc,
                onClick = { sortByValueDesc = !sortByValueDesc },
                label = { Text(if (sortByValueDesc) "Сорт: спадання" else "Сорт: назва") }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(displayed, key = { it.id }) { item ->
                val isOver = item.value > threshold
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isOver) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(item.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${"%.2f".format(item.value)} ${item.unit}",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        Text(
                            text = if (isOver) "ПЕРЕВИЩЕННЯ!" else "Норма",
                            color = if (isOver) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}