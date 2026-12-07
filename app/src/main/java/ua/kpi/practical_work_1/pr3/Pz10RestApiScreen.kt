package ua.kpi.practical_work_1.pr3

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class Pz10RestViewModel(private val api: ThermalApiService) : ViewModel() {
    private val _stations = MutableStateFlow<List<GasStationDto>>(emptyList())
    val stations: StateFlow<List<GasStationDto>> = _stations.asStateFlow()

    private val _statsMap = MutableStateFlow<kotlin.collections.Map<Int, StationStatsDto>>(emptyMap())
    val statsMap: StateFlow<kotlin.collections.Map<Int, StationStatsDto>> = _statsMap.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init { loadStations() }

    private suspend fun <T> retryRequest(times: Int = 3, block: suspend () -> T): T {
        var lastErr: Exception? = null
        repeat(times) {
            try { return block() } catch (e: Exception) { lastErr = e; delay(300) }
        }
        throw lastErr ?: Exception("Помилка REST-запиту")
    }

    fun loadStations() {
        viewModelScope.launch(Dispatchers.IO) {
            _loading.value = true
            _error.value = null
            try {
                delay(350)
                _stations.value = retryRequest { api.getStations() }.sortedBy { it.name }
            } catch (e: Exception) {
                _error.value = "Помилка завантаження: ${e.localizedMessage}"
            } finally {
                _loading.value = false
            }
        }
    }

    fun loadStats(stationId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val stats = retryRequest { api.getStationStats(stationId) }
                _statsMap.value = _statsMap.value + (stationId to stats)
            } catch (e: Exception) {
                _error.value = "Помилка статистики: ${e.localizedMessage}"
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return Pz10RestViewModel(ThermalRetrofitClient.createService(context)) as T
        }
    }
}

@Composable
fun Pz10RestApiScreen() {
    val context = LocalContext.current
    val viewModel: Pz10RestViewModel = viewModel(factory = Pz10RestViewModel.Factory(context))
    val stations by viewModel.stations.collectAsState()
    val statsMap by viewModel.statsMap.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val error by viewModel.error.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "ПЗ 10. REST API (Retrofit + Gson)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Завантаження JSON-даних газових ТЕС та агрегованої статистики",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = { viewModel.loadStations() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Оновити список станцій (GET /stations)")
            }
        }

        if (loading) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) { CircularProgressIndicator() }
            }
        }

        error?.let { msg ->
            item { Text(text = msg, color = MaterialTheme.colorScheme.error) }
        }

        items(stations, key = { it.id }) { station ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = station.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(text = "Місто: ${station.location} • Встановлена потужність: ${station.capacityMw} МВт")

                    statsMap[station.id]?.let { s ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Середня генерація: ${s.averagePowerMw} МВт",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(text = "Витрата природного газу: ${s.averageGasM3h} м³/год")
                        Text(text = "Середній ККД: ${s.efficiencyPercent} %")
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { viewModel.loadStats(station.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Завантажити статистику (GET /stats)")
                    }
                }
            }
        }
    }
}