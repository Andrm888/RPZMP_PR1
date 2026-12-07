package ua.kpi.practical_work_1.pr4

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

// ===================== ПЗ №13: Flow та Coroutines =====================
class Pz13FlowViewModel : ViewModel() {
    private val _sensorPowerMw = MutableStateFlow(0)
    val sensorPowerMw: StateFlow<Int> = _sensorPowerMw.asStateFlow()

    private val _forecastPowerMw = MutableStateFlow(0)
    val forecastPowerMw: StateFlow<Int> = _forecastPowerMw.asStateFlow()

    private val _combinedPowerMw = MutableStateFlow(0)
    val combinedPowerMw: StateFlow<Int> = _combinedPowerMw.asStateFlow()

    private val _gasFlowM3h = MutableStateFlow(0)
    val gasFlowM3h: StateFlow<Int> = _gasFlowM3h.asStateFlow()

    private val _status = MutableStateFlow("Потоки не запущено")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private var streamJob: Job? = null
    private var shouldInjectFault = false

    private fun sensorFlow(): Flow<Double> = flow {
        var step = 0
        while (true) {
            delay(1000)
            step++
            if (shouldInjectFault) {
                shouldInjectFault = false
                throw IllegalStateException("Тимчасовий обрив датчика турбіни")
            }
            emit(Random.nextDouble(180.0, 340.0))
        }
    }.map { raw -> raw * 1.02 } // Трансформація коефіцієнтом калібрування

    private fun forecastFlow(): Flow<Double> = flow {
        while (true) {
            delay(1400)
            emit(Random.nextDouble(190.0, 320.0))
        }
    }

    fun startStreams() {
        if (_isRunning.value) return
        _isRunning.value = true
        _status.value = "Очікування даних із потоків Flow..."

        streamJob = viewModelScope.launch {
            sensorFlow()
                .retryWhen { cause, attempt ->
                    _status.value = "Помилка: ${cause.message}. Повторна спроба №${attempt + 1}..."
                    delay(1000)
                    attempt < 3
                }
                .combine(forecastFlow()) { sensor, forecast -> sensor to forecast }
                .catch { e ->
                    _status.value = "Критична помилка потоку: ${e.message}"
                    _isRunning.value = false
                }
                .collect { (sensor, forecast) ->
                    val sInt = sensor.roundToInt()
                    val fInt = forecast.roundToInt()
                    val combined = (sensor * 0.6 + forecast * 0.4).roundToInt()
                    _sensorPowerMw.value = sInt
                    _forecastPowerMw.value = fInt
                    _combinedPowerMw.value = combined
                    _gasFlowM3h.value = combined * 234
                    _status.value = "Потоки активні (combine 60% датчик + 40% прогноз)"
                }
        }
    }

    fun simulateTransientError() {
        if (_isRunning.value) {
            shouldInjectFault = true
        } else {
            _status.value = "Спочатку натисніть «Старт»"
        }
    }

    fun stopStreams() {
        streamJob?.cancel()
        streamJob = null
        _isRunning.value = false
        _status.value = "Потоки зупинено оператором"
    }

    override fun onCleared() {
        super.onCleared()
        streamJob?.cancel()
    }
}

// ===================== ПЗ №14–16: Списки, фільтрація, сортування та мапа =====================
enum class SortOption(val label: String) {
    NAME("Назва"),
    POWER_DESC("Потужність ↓"),
    POWER_ASC("Потужність ↑")
}

@OptIn(FlowPreview::class)
class ThermalMapListViewModel : ViewModel() {
    private val allStations = ThermalStationsRepository.demoStations

    private val _selectedStationId = MutableStateFlow<Int?>(allStations.first().id)
    val selectedStationId: StateFlow<Int?> = _selectedStationId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedType = MutableStateFlow("Всі")
    val selectedType: StateFlow<String> = _selectedType.asStateFlow()

    private val _onlyActive = MutableStateFlow(false)
    val onlyActive: StateFlow<Boolean> = _onlyActive.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.POWER_DESC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    val stations: List<ThermalStation> = allStations

    val filteredStations: StateFlow<List<ThermalStation>> = combine(
        _searchQuery.debounce(150),
        _selectedType,
        _onlyActive,
        _sortOption
    ) { query, type, activeOnly, sort ->
        val filtered = allStations.filter { st ->
            val matchesQuery = query.isBlank() ||
                    st.name.contains(query, ignoreCase = true) ||
                    st.city.contains(query, ignoreCase = true)
            val matchesType = type == "Всі" || st.type == type
            val matchesActive = !activeOnly || st.isActive
            matchesQuery && matchesType && matchesActive
        }
        when (sort) {
            SortOption.NAME -> filtered.sortedBy { it.name }
            SortOption.POWER_DESC -> filtered.sortedByDescending { it.powerMw }
            SortOption.POWER_ASC -> filtered.sortedBy { it.powerMw }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = allStations.sortedByDescending { it.powerMw }
    )

    fun selectStation(id: Int) { _selectedStationId.value = id }
    fun updateSearch(q: String) { _searchQuery.value = q }
    fun updateType(type: String) { _selectedType.value = type }
    fun updateOnlyActive(active: Boolean) { _onlyActive.value = active }
    fun updateSort(option: SortOption) { _sortOption.value = option }
}