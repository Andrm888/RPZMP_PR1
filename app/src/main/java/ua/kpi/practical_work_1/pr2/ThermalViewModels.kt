package ua.kpi.practical_work_1.pr2

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * ПЗ №7: ViewModel для реактивного моніторингу газової ТЕС (MVVM + StateFlow + Coroutines).
 */
class Pz7MonitorViewModel : ViewModel() {
    private val _powerMw = MutableStateFlow(220)
    val powerMw: StateFlow<Int> = _powerMw.asStateFlow()

    private val _gasFlowM3h = MutableStateFlow(51700)
    val gasFlowM3h: StateFlow<Int> = _gasFlowM3h.asStateFlow()

    private val _status = MutableStateFlow("Номінальний режим")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun refreshTelemetry() {
        viewModelScope.launch {
            _isLoading.value = true
            delay(800) // Імітація асинхронного опитування датчиків ТЕС
            val newPower = Random.nextInt(110, 380)
            _powerMw.value = newPower
            _gasFlowM3h.value = newPower * 235 + Random.nextInt(-500, 500)
            _status.value = when {
                newPower < 160 -> "Знижене навантаження"
                newPower > 300 -> "Пікове навантаження"
                else -> "Номінальний режим"
            }
            _isLoading.value = false
        }
    }
}

/**
 * ПЗ №8: ViewModel для роботи з локальним сховищем Room Database через Repository.
 */
class Pz8RoomViewModel(private val repository: ThermalRepository) : ViewModel() {
    val records: StateFlow<List<ThermalRecord>> = repository.allRecords.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val averagePower: StateFlow<Double> = repository.averagePower
        .map { it ?: 0.0 }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )

    fun addRecord(unitName: String, powerMw: Double, gasFlow: Double, tempC: Double) {
        viewModelScope.launch {
            repository.insertRecord(
                ThermalRecord(
                    unitName = unitName,
                    powerMw = powerMw,
                    gasFlowM3h = gasFlow,
                    temperatureC = tempC
                )
            )
        }
    }

    fun deleteRecord(record: ThermalRecord) {
        viewModelScope.launch {
            repository.deleteRecord(record)
        }
    }

    class Factory(private val repository: ThermalRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return Pz8RoomViewModel(repository) as T
        }
    }
}