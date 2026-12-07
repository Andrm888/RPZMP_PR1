package ua.kpi.practical_work_1.rgr

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import ua.kpi.practical_work_1.pr3.GasStationDto
import ua.kpi.practical_work_1.pr3.LoginRequest
import ua.kpi.practical_work_1.pr3.StationStatsDto
import ua.kpi.practical_work_1.pr3.ThermalApiService
import ua.kpi.practical_work_1.pr3.ThermalErrorHandler
import ua.kpi.practical_work_1.pr3.ThermalRetrofitClient
import ua.kpi.practical_work_1.pr3.TokenStorage
import ua.kpi.practical_work_1.pr3.isInternetAvailable
import kotlin.math.roundToInt
import kotlin.random.Random

data class TelemetryState(
    val mode: String = "Базовий",
    val powerMw: Int = 220,
    val gasFlowM3h: Int = 51500,
    val steamTempC: Int = 540,
    val efficiencyPct: Double = 43.2,
    val isStreaming: Boolean = false,
    val status: String = "Штатний режим роботи"
)

class RgrDashboardViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(TelemetryState())
    val uiState: StateFlow<TelemetryState> = _uiState.asStateFlow()

    private var streamJob: Job? = null

    fun setMode(mode: String) {
        val basePower = when (mode) {
            "Піковий" -> 335
            "Економ" -> 145
            else -> 225
        }
        val baseEff = when (mode) {
            "Піковий" -> 44.8
            "Економ" -> 39.5
            else -> 43.2
        }
        _uiState.value = _uiState.value.copy(
            mode = mode,
            powerMw = basePower,
            gasFlowM3h = basePower * 234,
            efficiencyPct = baseEff,
            status = "Активовано режим: $mode"
        )
    }

    private fun turbineSensorFlow(): Flow<Int> = flow {
        while (true) {
            delay(1200)
            val center = when (_uiState.value.mode) {
                "Піковий" -> 330
                "Економ" -> 145
                else -> 225
            }
            emit(center + Random.nextInt(-18, 19))
        }
    }

    private fun steamTempFlow(): Flow<Int> = flow {
        while (true) {
            delay(1500)
            emit(530 + Random.nextInt(-12, 22))
        }
    }

    fun toggleStreaming() {
        if (_uiState.value.isStreaming) {
            streamJob?.cancel()
            streamJob = null
            _uiState.value = _uiState.value.copy(
                isStreaming = false,
                status = "Потік телеметрії зупинено"
            )
            return
        }

        _uiState.value = _uiState.value.copy(
            isStreaming = true,
            status = "Потік Kotlin Flow активний"
        )
        streamJob = viewModelScope.launch {
            combine(turbineSensorFlow(), steamTempFlow()) { power, temp -> power to temp }
                .catch { e ->
                    _uiState.value = _uiState.value.copy(
                        isStreaming = false,
                        status = "Помилка потоку: ${e.message}"
                    )
                }
                .collect { (power, temp) ->
                    val gas = power * 234 + Random.nextInt(-400, 400)
                    val eff = ((power / 350.0) * 10.0 + 36.5).coerceIn(35.0, 48.0)
                    _uiState.value = _uiState.value.copy(
                        powerMw = power,
                        gasFlowM3h = gas,
                        steamTempC = temp,
                        efficiencyPct = (eff * 10.0).roundToInt() / 10.0,
                        status = "Оновлення у реальному часі (Flow)"
                    )
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        streamJob?.cancel()
    }
}

class RgrNetworkViewModel(
    private val appContext: Context,
    private val tokenStorage: TokenStorage,
    private val api: ThermalApiService
) : ViewModel() {
    private val _stations = MutableStateFlow<List<GasStationDto>>(emptyList())
    val stations: StateFlow<List<GasStationDto>> = _stations.asStateFlow()

    private val _statsMap = MutableStateFlow<kotlin.collections.Map<Int, StationStatsDto>>(emptyMap())
    val statsMap: StateFlow<kotlin.collections.Map<Int, StationStatsDto>> = _statsMap.asStateFlow()

    private val _role = MutableStateFlow(tokenStorage.getRole())
    val role: StateFlow<String?> = _role.asStateFlow()

    private val _token = MutableStateFlow(tokenStorage.getToken())
    val token: StateFlow<String?> = _token.asStateFlow()

    private val _message = MutableStateFlow("Готово до синхронізації з REST API")
    val message: StateFlow<String> = _message.asStateFlow()

    init {
        loadStations()
    }

    fun loadStations() {
        viewModelScope.launch(Dispatchers.IO) {
            if (!isInternetAvailable(appContext)) {
                _message.value = "Відсутнє підключення до мережі"
                return@launch
            }
            try {
                _stations.value = api.getStations().sortedBy { it.name }
                _message.value = "Завантажено ${_stations.value.size} об'єктів через Retrofit/Gson"
            } catch (e: Throwable) {
                _message.value = ThermalErrorHandler.handleException(appContext, e)
            }
        }
    }

    fun loadStats(stationId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val stats = api.getStationStats(stationId)
                _statsMap.value = _statsMap.value + (stationId to stats)
            } catch (e: Throwable) {
                _message.value = ThermalErrorHandler.handleException(appContext, e)
            }
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val res = api.login(LoginRequest(username.trim(), password.trim()))
                tokenStorage.saveSession(res.token, res.role)
                _token.value = res.token
                _role.value = res.role
                _message.value = "Авторизовано (${res.role}), JWT збережено"
            } catch (e: HttpException) {
                _message.value = "Помилка авторизації: HTTP ${e.code()}"
            }
        }
    }

    fun logout() {
        tokenStorage.clear()
        _token.value = null
        _role.value = null
        _message.value = "Сесію диспетчера завершено"
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val ctx = context.applicationContext
            return RgrNetworkViewModel(ctx, TokenStorage(ctx), ThermalRetrofitClient.createService(ctx)) as T
        }
    }
}