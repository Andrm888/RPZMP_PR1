package ua.kpi.practical_work_1.pr5

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit
import kotlin.math.sqrt
import kotlin.random.Random

object GasPlantNotificationConfig {
    const val CHANNEL_BASIC = "gas_tes_basic"
    const val CHANNEL_TEMP = "gas_tes_temp"
    const val CHANNEL_GAS = "gas_tes_pressure"
    const val CHANNEL_INTERACTIVE = "gas_tes_interactive"

    private val _lastActionState = MutableStateFlow("Очікування реакції оператора...")
    val lastActionState = _lastActionState.asStateFlow()

    fun updateActionState(status: String) {
        _lastActionState.value = status
    }

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_BASIC,
                    "Газова ТЕС: Базові",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Загальні інформаційні сповіщення станції" },
                NotificationChannel(
                    CHANNEL_TEMP,
                    "Газова ТЕС: Температура котла",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Критичні сповіщення про температуру турбіни та котла" },
                NotificationChannel(
                    CHANNEL_GAS,
                    "Газова ТЕС: Тиск газу та дії",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Нагадування про перевірку тиску природного газу" },
                NotificationChannel(
                    CHANNEL_INTERACTIVE,
                    "Газова ТЕС: Інтерактивні аварії",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Сповіщення з кнопками підтвердження або відкладення" }
            )
            channels.forEach { manager.createNotificationChannel(it) }
        }
    }

    fun hasPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
    }
}

class GasPlantNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        val title = inputData.getString("title") ?: "Газова ТЕС"
        val message = inputData.getString("message") ?: "Оновлення стану енергоблоку"
        val channel = inputData.getString("channel") ?: GasPlantNotificationConfig.CHANNEL_TEMP

        val builder = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        if (GasPlantNotificationConfig.hasPermission(applicationContext)) {
            NotificationManagerCompat.from(applicationContext)
                .notify(Random.nextInt(1000, 9999), builder.build())
        }
        return Result.success()
    }
}

class GasPlantNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("notification_id", -1)
        val manager = NotificationManagerCompat.from(context)
        when (intent.action) {
            "GAS_CONFIRM" -> {
                GasPlantNotificationConfig.updateActionState("Оператор підтвердив перехід на резервний пальник")
                Toast.makeText(context, "Подію на ТЕС підтверджено", Toast.LENGTH_SHORT).show()
                if (id != -1) manager.cancel(id)
            }
            "GAS_SNOOZE" -> {
                GasPlantNotificationConfig.updateActionState("Перевірку тиску газу відкладено на 5 хв")
                Toast.makeText(context, "Сповіщення відкладено", Toast.LENGTH_SHORT).show()
                if (id != -1) manager.cancel(id)
            }
        }
    }
}

@Composable
fun Pr5Lesson18Screen(
    level: Pr5Level,
    sensorManager: SensorManager
) {
    val context = LocalContext.current
    var notificationsEnabled by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Сповіщення Газової ТЕС", style = MaterialTheme.typography.titleMedium)
            Switch(
                checked = notificationsEnabled,
                onCheckedChange = { notificationsEnabled = it }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        when (level) {
            Pr5Level.BASIC -> {
                Text("Базовий рівень: просте локальне сповіщення")
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    enabled = notificationsEnabled,
                    onClick = { sendBasicGasNotification(context) }
                ) {
                    Text("Надіслати статус енергоблоку №1")
                }
            }

            Pr5Level.MEDIUM -> {
                Text("Середній рівень: планування (WorkManager) та канали")
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    enabled = notificationsEnabled,
                    onClick = {
                        scheduleGasNotification(
                            context = context,
                            category = "Температура котла",
                            message = "Температура парогенератора досягла 545 °C",
                            channel = GasPlantNotificationConfig.CHANNEL_TEMP,
                            delaySec = 5
                        )
                    }
                ) {
                    Text("Запланувати: Температура котла (5 с)")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    enabled = notificationsEnabled,
                    onClick = {
                        scheduleGasNotification(
                            context = context,
                            category = "Тиск газу",
                            message = "Перевірте редукційний клапан подачі природного газу",
                            channel = GasPlantNotificationConfig.CHANNEL_GAS,
                            delaySec = 10
                        )
                    }
                ) {
                    Text("Запланувати: Перевірка тиску газу (10 с)")
                }
            }

            Pr5Level.ADVANCED -> {
                Lesson18Advanced(
                    context = context,
                    sensorManager = sensorManager,
                    enabled = notificationsEnabled
                )
            }
        }
    }
}

@Composable
private fun Lesson18Advanced(
    context: Context,
    sensorManager: SensorManager,
    enabled: Boolean
) {
    val actionState by GasPlantNotificationConfig.lastActionState.collectAsState()
    var liveAccel by remember { mutableFloatStateOf(0f) }
    val accel = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }

    DisposableEffect(accel) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    liveAccel = sqrt(
                        it.values[0] * it.values[0] +
                                it.values[1] * it.values[1] +
                                it.values[2] * it.values[2]
                    )
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        accel?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Просунутий рівень: інтерактивні сповіщення + сенсор")
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Актуальна вібрація турбіни: ${"%.2f".format(liveAccel)} m/s²")
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Синхронізація з UI: $actionState",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Button(
            enabled = enabled,
            onClick = { sendInteractiveGasNotification(context, liveAccel) }
        ) {
            Text("Надіслати інтерактивну тривогу ТЕС")
        }
    }
}

private fun sendBasicGasNotification(context: Context) {
    val builder = NotificationCompat.Builder(context, GasPlantNotificationConfig.CHANNEL_BASIC)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Теплова електростанція на природному газі")
        .setContentText("Енергоблок №1 працює в номінальному режимі (215 МВт)")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)

    if (GasPlantNotificationConfig.hasPermission(context)) {
        NotificationManagerCompat.from(context).notify(1801, builder.build())
    }
}

private fun scheduleGasNotification(
    context: Context,
    category: String,
    message: String,
    channel: String,
    delaySec: Int
) {
    val request = OneTimeWorkRequestBuilder<GasPlantNotificationWorker>()
        .setInitialDelay(delaySec.toLong(), TimeUnit.SECONDS)
        .setInputData(
            workDataOf(
                "title" to "Газова ТЕС — $category",
                "message" to message,
                "channel" to channel
            )
        )
        .build()
    WorkManager.getInstance(context).enqueue(request)
    Toast.makeText(context, "Сповіщення «$category» заплановано на $delaySec с", Toast.LENGTH_SHORT).show()
}

private fun sendInteractiveGasNotification(context: Context, vibration: Float) {
    val notificationId = 2050
    val confirmIntent = Intent(context, GasPlantNotificationActionReceiver::class.java).apply {
        action = "GAS_CONFIRM"
        putExtra("notification_id", notificationId)
    }
    val snoozeIntent = Intent(context, GasPlantNotificationActionReceiver::class.java).apply {
        action = "GAS_SNOOZE"
        putExtra("notification_id", notificationId)
    }

    val confirmPending = PendingIntent.getBroadcast(
        context,
        notificationId + 1,
        confirmIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val snoozePending = PendingIntent.getBroadcast(
        context,
        notificationId + 2,
        snoozeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val builder = NotificationCompat.Builder(context, GasPlantNotificationConfig.CHANNEL_INTERACTIVE)
        .setSmallIcon(android.R.drawable.ic_dialog_alert)
        .setContentTitle("Газова ТЕС: Підвищення тиску / вібрації")
        .setContentText("Вібрація: ${"%.2f".format(vibration)} m/s². Перейти на резервний пальник?")
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .addAction(android.R.drawable.ic_input_add, "Підтвердити", confirmPending)
        .addAction(android.R.drawable.ic_menu_recent_history, "Відкласти", snoozePending)

    if (GasPlantNotificationConfig.hasPermission(context)) {
        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }
}