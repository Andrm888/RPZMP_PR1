package ua.kpi.practical_work_1.pr3

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun isInternetAvailable(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

object ThermalErrorHandler {
    private const val LOG_FILE = "thermal_error_log.txt"

    fun handleException(context: Context, e: Throwable): String {
        val message = when (e) {
            is HttpException -> when (e.code()) {
                400 -> "HTTP 400: Некоректний запит до сервера ТЕС"
                404 -> "HTTP 404: Дані прогнозу газової ТЕС не знайдено"
                500 -> "HTTP 500: Внутрішня помилка сервера, спробуйте пізніше"
                else -> "Помилка сервера: HTTP ${e.code()}"
            }
            else -> "Мережева помилка: ${e.localizedMessage ?: "невідомий збій"}"
        }
        Log.e("ThermalErrorHandler", message)
        logToFile(context, message)
        return message
    }

    private fun logToFile(context: Context, message: String) {
        try {
            val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            val file = File(context.filesDir, LOG_FILE)
            FileOutputStream(file, true).bufferedWriter().use { it.write("[$time] $message\n") }
        } catch (ex: Exception) {
            Log.e("ThermalErrorHandler", "Log write failed: ${ex.message}")
        }
    }

    fun readLogs(context: Context): List<String> {
        val file = File(context.filesDir, LOG_FILE)
        return if (file.exists()) file.readLines().takeLast(5).reversed() else emptyList()
    }
}

class Pz12ErrorViewModel(
    private val appContext: Context,
    private val api: ThermalApiService
) : ViewModel() {
    var forecast by mutableStateOf<TodayThermalForecast?>(null)
        private set
    var errorEvent by mutableStateOf<Pair<Int, String>?>(null)
        private set
    var logLines by mutableStateOf(ThermalErrorHandler.readLogs(appContext))
        private set
    private var eventCounter = 0

    fun fetchTodayWithRetry() {
        if (!isInternetAvailable(appContext)) {
            emitError("Немає підключення до Інтернету")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            var attempt = 0
            while (attempt < 3) {
                try {
                    val data = api.getTodayForecast()
                    withContext(Dispatchers.Main) { forecast = data }
                    return@launch
                } catch (e: Throwable) {
                    attempt++
                    val msg = ThermalErrorHandler.handleException(appContext, e)
                    if (attempt >= 3 || (e is HttpException && e.code() !in listOf(500, 503))) {
                        withContext(Dispatchers.Main) { emitError("$msg (спроб: $attempt)") }
                        return@launch
                    }
                    delay(600)
                }
            }
        }
    }

    fun triggerHttpError(code: Int) {
        if (!isInternetAvailable(appContext)) {
            emitError("Немає підключення до Інтернету")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                api.simulateError(code)
            } catch (e: Throwable) {
                val msg = ThermalErrorHandler.handleException(appContext, e)
                withContext(Dispatchers.Main) { emitError(msg) }
            }
        }
    }

    private fun emitError(message: String) {
        eventCounter++
        errorEvent = eventCounter to message
        logLines = ThermalErrorHandler.readLogs(appContext)
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            return Pz12ErrorViewModel(appCtx, ThermalRetrofitClient.createService(appCtx)) as T
        }
    }
}

@Composable
fun Pz12ErrorHandlingScreen() {
    val context = LocalContext.current
    val viewModel: Pz12ErrorViewModel = viewModel(factory = Pz12ErrorViewModel.Factory(context))
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.errorEvent) {
        viewModel.errorEvent?.let { (_, msg) ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ПЗ 12. Обробка мережевих помилок",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Перевірка мережі, централізований ErrorHandler, retry-логіка та Snackbar",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { viewModel.fetchTodayWithRetry() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Отримати прогноз ТЕС на сьогодні (з retry)")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.triggerHttpError(404) },
                    modifier = Modifier.weight(1f)
                ) { Text("Симулювати 404") }
                OutlinedButton(
                    onClick = { viewModel.triggerHttpError(500) },
                    modifier = Modifier.weight(1f)
                ) { Text("Симулювати 500") }
            }

            viewModel.forecast?.let { f ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(text = "Прогноз генерації на ${f.date}", fontWeight = FontWeight.Bold)
                        Text(text = "Очікувана потужність: ${f.powerMw} МВт")
                        Text(text = "Витрата природного газу: ${f.gasFlowM3h} м³/год")
                        Text(text = "Статус: ${f.status}")
                    }
                }
            }

            if (viewModel.logLines.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Журнал помилок (thermal_error_log.txt):", fontWeight = FontWeight.SemiBold)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        viewModel.logLines.forEach { line ->
                            Text(text = line, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}