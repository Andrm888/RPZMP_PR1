package ua.kpi.practical_work_1.pr3

import android.content.Context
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

// Локальний Data Source (кеш у пам'яті)
class LocalForecastDataSource {
    private val cache = mutableListOf<GasForecast>()

    fun getAll(): List<GasForecast> = cache.toList()
    fun replaceAll(items: List<GasForecast>) {
        cache.clear()
        cache.addAll(items)
    }
    fun insert(item: GasForecast) { cache.add(item) }
    fun delete(id: Int) { cache.removeAll { it.id == id } }
}

// Віддалений Data Source (Retrofit API)
class RemoteForecastDataSource(private val api: ThermalApiService) {
    suspend fun fetchAll(): List<GasForecast> = api.getForecasts()
    suspend fun add(item: GasForecast): GasForecast = api.addForecast(item)
    suspend fun delete(id: Int): Boolean = api.deleteForecast(id).isSuccessful
}

// Repository: об'єднує локальне та віддалене джерела, кешування й бізнес-логіку
class ThermalForecastRepository(
    private val local: LocalForecastDataSource,
    private val remote: RemoteForecastDataSource
) {
    private var lastFetchMs = 0L
    private val cacheTtlMs = 5 * 60 * 1000L

    suspend fun getForecasts(forceRefresh: Boolean = false): Pair<List<GasForecast>, String> {
        val now = System.currentTimeMillis()
        val cached = local.getAll()
        if (!forceRefresh && cached.isNotEmpty() && (now - lastFetchMs) < cacheTtlMs) {
            return cached to "Локальний кеш (LocalDataSource)"
        }
        return try {
            val remoteList = remote.fetchAll()
            local.replaceAll(remoteList)
            lastFetchMs = now
            remoteList to "Віддалений API (RemoteDataSource → кеш оновлено)"
        } catch (_: Exception) {
            cached to "Офлайн-режим (дані з локального кешу)"
        }
    }

    suspend fun addForecast(day: String, powerMw: Double): List<GasForecast> {
        val gasFlow = (powerMw * 234).toInt()
        val created = remote.add(GasForecast(0, day, powerMw, gasFlow))
        local.insert(created)
        return local.getAll()
    }

    suspend fun deleteForecast(id: Int): List<GasForecast> {
        if (remote.delete(id)) local.delete(id)
        return local.getAll()
    }

    fun filterAndSort(query: String, descending: Boolean): List<GasForecast> {
        val filtered = if (query.isBlank()) local.getAll()
        else local.getAll().filter { it.day.contains(query, ignoreCase = true) }
        return if (descending) filtered.sortedByDescending { it.predictedPowerMw }
        else filtered.sortedBy { it.predictedPowerMw }
    }
}

class Pz9ViewModel(private val repo: ThermalForecastRepository) : ViewModel() {
    private val _forecasts = MutableStateFlow<List<GasForecast>>(emptyList())
    val forecasts: StateFlow<List<GasForecast>> = _forecasts.asStateFlow()

    private val _sourceInfo = MutableStateFlow("Ініціалізація...")
    val sourceInfo: StateFlow<String> = _sourceInfo.asStateFlow()

    private var currentQuery = ""
    private var sortDesc = false

    init { loadData(forceRefresh = true) }

    fun loadData(forceRefresh: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val (_, source) = repo.getForecasts(forceRefresh)
            _sourceInfo.value = source
            _forecasts.value = repo.filterAndSort(currentQuery, sortDesc)
        }
    }

    fun add(day: String, powerMw: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.addForecast(day, powerMw)
            _sourceInfo.value = "Запис збережено у Remote + Local кеш"
            _forecasts.value = repo.filterAndSort(currentQuery, sortDesc)
        }
    }

    fun delete(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteForecast(id)
            _forecasts.value = repo.filterAndSort(currentQuery, sortDesc)
        }
    }

    fun setFilter(query: String) {
        currentQuery = query
        _forecasts.value = repo.filterAndSort(currentQuery, sortDesc)
    }

    fun toggleSort(): Boolean {
        sortDesc = !sortDesc
        _forecasts.value = repo.filterAndSort(currentQuery, sortDesc)
        return sortDesc
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val api = ThermalRetrofitClient.createService(context)
            val repo = ThermalForecastRepository(LocalForecastDataSource(), RemoteForecastDataSource(api))
            return Pz9ViewModel(repo) as T
        }
    }
}

@Composable
fun Pz9RepositoryScreen() {
    val context = LocalContext.current
    val viewModel: Pz9ViewModel = viewModel(factory = Pz9ViewModel.Factory(context))
    val forecasts by viewModel.forecasts.collectAsState()
    val sourceInfo by viewModel.sourceInfo.collectAsState()

    var filterText by remember { mutableStateOf("") }
    var sortDesc by remember { mutableStateOf(false) }
    var newDay by remember { mutableStateOf("П'ятниця") }
    var newPower by remember { mutableStateOf("285") }

    val avgPower = if (forecasts.isEmpty()) 0.0 else forecasts.map { it.predictedPowerMw }.average()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "ПЗ 9. Repository та Data Source",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Джерело: $sourceInfo",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = filterText,
                    onValueChange = { filterText = it; viewModel.setFilter(it) },
                    label = { Text("Фільтр по дню") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(onClick = { sortDesc = viewModel.toggleSort() }) {
                    Text(if (sortDesc) "МВт ↓" else "МВт ↑")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newDay,
                    onValueChange = { newDay = it },
                    label = { Text("День") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = newPower,
                    onValueChange = { newPower = it },
                    label = { Text("МВт") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.7f)
                )
                Button(onClick = {
                    val p = newPower.toDoubleOrNull()
                    if (newDay.isNotBlank() && p != null && p > 0) {
                        viewModel.add(newDay.trim(), p)
                        newDay = ""
                        newPower = ""
                    }
                }) {
                    Text("Додати")
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.loadData(forceRefresh = false) },
                    modifier = Modifier.weight(1f)
                ) { Text("Із кешу") }
                OutlinedButton(
                    onClick = { viewModel.loadData(forceRefresh = true) },
                    modifier = Modifier.weight(1f)
                ) { Text("Оновити з API") }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(
                    text = "Прогнозів: ${forecasts.size}  |  Середня потужність: ${String.format(Locale.US, "%.1f", avgPower)} МВт",
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        items(forecasts, key = { it.id }) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "${item.day}: ${item.predictedPowerMw} МВт", fontWeight = FontWeight.Bold)
                        Text(text = "Витрата газу: ${item.gasFlowM3h} м³/год", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { viewModel.delete(item.id) }) {
                        Text("Видалити")
                    }
                }
            }
        }
    }
}