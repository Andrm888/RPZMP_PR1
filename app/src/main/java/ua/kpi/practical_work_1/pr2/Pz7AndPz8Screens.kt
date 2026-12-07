package ua.kpi.practical_work_1.pr2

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale

// ===================== ПЗ №7: MVVM (ViewModel + StateFlow) =====================
@Composable
fun Pz7MvvmScreen(viewModel: Pz7MonitorViewModel = viewModel()) {
    val powerMw by viewModel.powerMw.collectAsState()
    val gasFlow by viewModel.gasFlowM3h.collectAsState()
    val status by viewModel.status.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "ПЗ 7. MVVM Моніторинг ТЕС",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Стан керується через ViewModel, StateFlow та корутини viewModelScope",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isLoading) {
                    CircularProgressIndicator()
                    Text("Опитування датчиків газової ТЕС...")
                } else {
                    Text(
                        text = "Поточна потужність: $powerMw МВт",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Витрата газу: $gasFlow м³/год",
                        fontSize = 17.sp
                    )
                    Text(
                        text = "Статус: $status",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        Button(
            onClick = { viewModel.refreshTelemetry() },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Оновити телеметрію (ViewModel)")
        }
    }
}

// ===================== ПЗ №8: Room Database + Repository + ViewModel =====================
@Composable
fun Pz8RoomScreen() {
    val context = LocalContext.current
    val repository = remember {
        ThermalRepository(ThermalAppDatabase.getInstance(context).thermalRecordDao())
    }
    val viewModel: Pz8RoomViewModel = viewModel(factory = Pz8RoomViewModel.Factory(repository))

    val records by viewModel.records.collectAsState()
    val avgPower by viewModel.averagePower.collectAsState()

    var unitName by remember { mutableStateOf("Енергоблок № 1") }
    var powerInput by remember { mutableStateOf("215.5") }
    var gasInput by remember { mutableStateOf("48200") }
    var tempInput by remember { mutableStateOf("540") }
    var errorMsg by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "ПЗ 8. Локальна БД Room (ТЕС)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            OutlinedTextField(
                value = unitName,
                onValueChange = { unitName = it },
                label = { Text("Назва енергоблока") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = powerInput,
                    onValueChange = { powerInput = it },
                    label = { Text("Потужність (МВт)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = tempInput,
                    onValueChange = { tempInput = it },
                    label = { Text("Темп. пари (°C)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = gasInput,
                onValueChange = { gasInput = it },
                label = { Text("Витрата природного газу (м³/год)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    val p = powerInput.toDoubleOrNull()
                    val g = gasInput.toDoubleOrNull()
                    val t = tempInput.toDoubleOrNull()
                    if (unitName.isBlank() || p == null || g == null || t == null) {
                        errorMsg = "Перевірте коректність числових параметрів"
                    } else {
                        errorMsg = ""
                        viewModel.addRecord(unitName.trim(), p, g, t)
                        unitName = "Енергоблок № ${records.size + 2}"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Зберегти запис у Room Database")
            }
            if (errorMsg.isNotEmpty()) {
                Text(text = errorMsg, color = MaterialTheme.colorScheme.error)
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(
                    text = "Записів у БД: ${records.size}  |  Середня потужність: ${String.format(Locale.US, "%.1f", avgPower)} МВт",
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        items(records, key = { it.id }) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = item.unitName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(text = "Потужність: ${item.powerMw} МВт • Газ: ${item.gasFlowM3h} м³/год")
                        Text(text = "Температура пари: ${item.temperatureC} °C", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { viewModel.deleteRecord(item) }) {
                        Text("Видалити")
                    }
                }
            }
        }
    }
}