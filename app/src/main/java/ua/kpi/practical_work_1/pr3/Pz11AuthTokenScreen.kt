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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class Pz11AuthViewModel(
    private val tokenStorage: TokenStorage,
    private val api: ThermalApiService
) : ViewModel() {
    var token by mutableStateOf(tokenStorage.getToken())
        private set
    var role by mutableStateOf(tokenStorage.getRole())
        private set
    var statusMessage by mutableStateOf("")
        private set
    var isError by mutableStateOf(false)
        private set
    var adminStations by mutableStateOf<List<GasStationDto>>(emptyList())
        private set

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            isError = true
            statusMessage = "Введіть логін та пароль"
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val res = api.login(LoginRequest(username.trim(), password.trim()))
                tokenStorage.saveSession(res.token, res.role)
                withContext(Dispatchers.Main) {
                    token = res.token
                    role = res.role
                    isError = false
                    adminStations = emptyList()
                    statusMessage = "Авторизація успішна! Роль: ${res.role} (TTL: ${res.expiresInSec} с)"
                }
            } catch (e: HttpException) {
                withContext(Dispatchers.Main) {
                    isError = true
                    statusMessage = "Помилка входу: HTTP ${e.code()} (перевірте логін/пароль)"
                }
            }
        }
    }

    fun loadProtected() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val res = api.getProtectedData()
                withContext(Dispatchers.Main) {
                    isError = false
                    statusMessage = res.message
                }
            } catch (e: HttpException) {
                withContext(Dispatchers.Main) {
                    isError = true
                    statusMessage = "Доступ заборонено: HTTP ${e.code()} (потрібен дійсний JWT-токен)"
                }
            }
        }
    }

    fun loadAdminStations() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val list = api.getAdminStations()
                withContext(Dispatchers.Main) {
                    adminStations = list
                    isError = false
                    statusMessage = "Завантажено адміністративний реєстр ТЕС (${list.size} об'єктів)"
                }
            } catch (e: HttpException) {
                withContext(Dispatchers.Main) {
                    isError = true
                    statusMessage = "Помилка доступу: HTTP ${e.code()} (потрібна роль ADMIN)"
                }
            }
        }
    }

    fun logout() {
        tokenStorage.clear()
        token = null
        role = null
        adminStations = emptyList()
        isError = false
        statusMessage = "Токен очищено, сесію завершено"
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return Pz11AuthViewModel(
                tokenStorage = TokenStorage(context),
                api = ThermalRetrofitClient.createService(context)
            ) as T
        }
    }
}

@Composable
fun Pz11AuthTokenScreen() {
    val context = LocalContext.current
    val viewModel: Pz11AuthViewModel = viewModel(factory = Pz11AuthViewModel.Factory(context))
    var username by remember { mutableStateOf("admin") }
    var password by remember { mutableStateOf("admin123") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "ПЗ 11. Токен-автентифікація (JWT)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        if (viewModel.token == null) {
            Text(
                text = "Тестові акаунти: admin / admin123 (ADMIN) або operator / user123 (USER)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Логін") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Пароль") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.login(username, password) },
                    modifier = Modifier.weight(1f)
                ) { Text("Увійти (POST /login)") }
                OutlinedButton(
                    onClick = { viewModel.loadProtected() },
                    modifier = Modifier.weight(1f)
                ) { Text("Тест 401") }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "Активна роль: ${viewModel.role}", fontWeight = FontWeight.Bold)
                    Text(
                        text = "Bearer JWT: ${viewModel.token?.take(42)}...",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Button(
                onClick = { viewModel.loadProtected() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Завантажити захищені дані (GET /protected)") }

            if (viewModel.role == "ADMIN") {
                Button(
                    onClick = { viewModel.loadAdminStations() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Реєстр ТЕС для ADMIN (GET /admin/stations)") }
            }

            viewModel.adminStations.forEach { st ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = st.name, fontWeight = FontWeight.Bold)
                        Text(text = "${st.location} • Потужність: ${st.capacityMw} МВт")
                    }
                }
            }

            OutlinedButton(
                onClick = { viewModel.logout() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Вийти (очистити токен)") }
        }

        if (viewModel.statusMessage.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (viewModel.isError)
                        MaterialTheme.colorScheme.errorContainer
                    else
                        MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Text(
                    text = viewModel.statusMessage,
                    color = if (viewModel.isError)
                        MaterialTheme.colorScheme.onErrorContainer
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}