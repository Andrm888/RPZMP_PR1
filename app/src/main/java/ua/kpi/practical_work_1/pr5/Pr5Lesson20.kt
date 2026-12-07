package ua.kpi.practical_work_1.pr5

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun Pr5Lesson20Screen(
    level: Pr5Level,
    sensorManager: SensorManager
) {
    val accelerometer = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    val gyroscope = remember { sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) }

    when (level) {
        Pr5Level.BASIC -> Lesson20Basic(sensorManager, accelerometer)
        Pr5Level.MEDIUM -> Lesson20Medium(sensorManager, accelerometer)
        Pr5Level.ADVANCED -> Lesson20Advanced(sensorManager, accelerometer, gyroscope)
    }
}

@Composable
private fun Lesson20Basic(sensorManager: SensorManager, accelerometer: Sensor?) {
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(accelerometer) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    tiltX = it.values[0]
                    tiltY = it.values[1]
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        accelerometer?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val animatedX by animateFloatAsState(targetValue = (tiltX * 14f).coerceIn(-120f, 120f), label = "tiltX")
    val animatedY by animateFloatAsState(targetValue = (tiltY * 14f).coerceIn(-120f, 120f), label = "tiltY")

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Базовий рівень: Індикатор відхилення осі турбіни",
            style = MaterialTheme.typography.titleMedium
        )
        Text("X: ${"%.2f".format(tiltX)} | Y: ${"%.2f".format(tiltY)} m/s²")
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFEFEFEF)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .offset(x = animatedX.dp, y = (-animatedY).dp)
                    .size(52.dp)
                    .background(Color.Red, shape = CircleShape)
            )
        }
    }
}

@Composable
private fun Lesson20Medium(sensorManager: SensorManager, accelerometer: Sensor?) {
    var tiltMag by remember { mutableFloatStateOf(0f) }

    DisposableEffect(accelerometer) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    tiltMag = sqrt(it.values[0] * it.values[0] + it.values[1] * it.values[1])
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        accelerometer?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val animatedTilt by animateFloatAsState(
        targetValue = tiltMag,
        animationSpec = tween(durationMillis = 150),
        label = "tiltMag"
    )
    val arcColor = when {
        animatedTilt < 5f -> Color(0xFF2E7D32)
        animatedTilt < 10f -> Color(0xFFF9A825)
        else -> Color(0xFFC62828)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Середній рівень: Шкала вібрації ротора ТЕС",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Величина нахилу: ${"%.2f".format(animatedTilt)} m/s²",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(modifier = Modifier.height(24.dp))
        Canvas(modifier = Modifier.size(210.dp)) {
            drawArc(
                color = Color.LightGray,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 22f)
            )
            val sweepAngle = (animatedTilt * 24f).coerceIn(0f, 360f)
            drawArc(
                color = arcColor,
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = 22f)
            )
        }
    }
}

@Composable
private fun Lesson20Advanced(
    sensorManager: SensorManager,
    accelerometer: Sensor?,
    gyroscope: Sensor?
) {
    var accelX by remember { mutableFloatStateOf(0f) }
    var accelY by remember { mutableFloatStateOf(0f) }
    var gyroZ by remember { mutableFloatStateOf(0f) }

    // Налаштування користувача: масштаб і колір вектора акселерометра
    var scale by remember { mutableFloatStateOf(10f) }
    var selectedPalette by remember { mutableStateOf("Синій/Червоний") }
    val accelColor = when (selectedPalette) {
        "Синій/Червоний" -> Color.Blue
        "Зелений/Помаранчевий" -> Color(0xFF2E7D32)
        else -> Color(0xFF6A1B9A)
    }
    val gyroColor = when (selectedPalette) {
        "Синій/Червоний" -> Color.Red
        "Зелений/Помаранчевий" -> Color(0xFFEF6C00)
        else -> Color(0xFF00838F)
    }

    DisposableEffect(Unit) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    when (it.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER -> {
                            accelX = it.values[0]
                            accelY = it.values[1]
                        }
                        Sensor.TYPE_GYROSCOPE -> {
                            gyroZ = it.values[2]
                        }
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        accelerometer?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        gyroscope?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val animX by animateFloatAsState(targetValue = accelX, label = "advX")
    val animY by animateFloatAsState(targetValue = accelY, label = "advY")
    val animGyro by animateFloatAsState(targetValue = gyroZ, label = "advGyro")

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Просунутий рівень: Векторний монітор турбіни",
            style = MaterialTheme.typography.titleMedium
        )
        Text("Акселерометр X: ${"%.2f".format(animX)}, Y: ${"%.2f".format(animY)}")
        Text("Гіроскоп Z: ${"%.2f".format(animGyro)} rad/s")
        Spacer(modifier = Modifier.height(8.dp))

        // Налаштування кольорової схеми
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Синій/Червоний", "Зелений/Помаранчевий", "Фіолет/Бірюза").forEach { scheme ->
                FilterChip(
                    selected = selectedPalette == scheme,
                    onClick = { selectedPalette = scheme },
                    label = { Text(scheme.substringBefore("/")) }
                )
            }
        }

        // Налаштування масштабу векторів
        Text("Масштаб векторів: ${"%.0f".format(scale)}x")
        Slider(
            value = scale,
            onValueChange = { scale = it },
            valueRange = 5f..25f
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Кастомний Canvas-компонент (радарна сітка + вектори двох сенсорів)
        Canvas(modifier = Modifier.size(220.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f - 10f

            // Радарна сітка та осі
            drawCircle(color = Color.LightGray, radius = maxRadius, center = center, style = Stroke(2f))
            drawCircle(color = Color.LightGray, radius = maxRadius / 2f, center = center, style = Stroke(2f))
            drawLine(Color.LightGray, Offset(center.x, 0f), Offset(center.x, size.height), strokeWidth = 1.5f)
            drawLine(Color.LightGray, Offset(0f, center.y), Offset(size.width, center.y), strokeWidth = 1.5f)

            // Вектор акселерометра
            val endAccel = Offset(
                x = (center.x + animX * scale).coerceIn(0f, size.width),
                y = (center.y - animY * scale).coerceIn(0f, size.height)
            )
            drawLine(color = accelColor, start = center, end = endAccel, strokeWidth = 6f)
            drawCircle(color = accelColor, radius = 8f, center = endAccel)

            // Вектор гіроскопа (компас обертання)
            val angle = atan2(animGyro, 1f)
            val gyroLen = (maxRadius * 0.8f)
            val endGyro = Offset(
                x = center.x + gyroLen * cos(angle),
                y = center.y + gyroLen * sin(angle)
            )
            drawLine(color = gyroColor, start = center, end = endGyro, strokeWidth = 6f)
            drawCircle(color = gyroColor, radius = 8f, center = endGyro)
        }
    }
}