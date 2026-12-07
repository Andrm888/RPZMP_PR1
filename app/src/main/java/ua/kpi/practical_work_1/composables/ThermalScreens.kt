package ua.kpi.practical_work_1.composables

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.kpi.practical_work_1.R
import ua.kpi.practical_work_1.data.GasStationCalculator
import java.util.Locale

// ===================== ПЗ №2: Калькулятор потужності =====================
@Composable
fun Pz2CalculatorScreen() {
    var gasFlowInput by remember { mutableStateOf("45000") }
    var efficiencyInput by remember { mutableStateOf("42") }
    var unitsInput by remember { mutableStateOf("2") }
    var resultText by remember { mutableStateOf("Натисніть «Розрахувати» для обчислення потужності") }
    var isError by remember { mutableStateOf(false) }

    val calculator = remember { GasStationCalculator() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "ПЗ 2. Калькулятор потужності ТЕС",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        OutlinedTextField(
            value = gasFlowInput,
            onValueChange = { gasFlowInput = it },
            label = { Text("Витрата газу на блок (м³/год)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = efficiencyInput,
            onValueChange = { efficiencyInput = it },
            label = { Text("ККД газотурбінного блока (%)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = unitsInput,
            onValueChange = { unitsInput = it },
            label = { Text("Кількість активних енергоблоків") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "Формула: P = (Q × 9.5 × η / 100 × N) / 1000",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = {
                val power = calculator.calculatePowerMw(gasFlowInput, efficiencyInput, unitsInput)
                if (power == null) {
                    isError = true
                    resultText = "Помилка: перевірте параметри (ККД 1–100%, блоки > 0)"
                } else {
                    isError = false
                    resultText = "Розрахункова потужність: ${String.format(Locale.US, "%.2f", power)} МВт"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Розрахувати")
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isError)
                    MaterialTheme.colorScheme.errorContainer
                else
                    MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Text(
                text = resultText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isError)
                    MaterialTheme.colorScheme.onErrorContainer
                else
                    MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

// ===================== ПЗ №3: Панель керування ТЕС =====================
@Composable
fun Pz3ModesScreen() {
    var mode by remember { mutableStateOf("Базовий") }
    var powerMw by remember { mutableIntStateOf(220) }
    var comment by remember { mutableStateOf("Номінальне навантаження, стабільний тиск газу") }
    var isStationEnabled by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "ПЗ 3. Панель керування ТЕС",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    mode = "Базовий"
                    powerMw = 220
                    comment = "Номінальне навантаження, стабільний тиск газу"
                },
                modifier = Modifier.weight(1f)
            ) { Text("Базовий", maxLines = 1) }

            Button(
                onClick = {
                    mode = "Піковий"
                    powerMw = 340
                    comment = "Максимальна генерація, підключено резервну турбіну"
                },
                modifier = Modifier.weight(1f)
            ) { Text("Піковий", maxLines = 1) }

            Button(
                onClick = {
                    mode = "Економ"
                    powerMw = 130
                    comment = "Нічний режим, знижена витрата природного газу"
                },
                modifier = Modifier.weight(1f)
            ) { Text("Економ", maxLines = 1) }
        }

        Image(
            painter = painterResource(id = R.drawable.ic_thermal_station),
            contentDescription = "Схема теплової електростанції на природному газі",
            modifier = Modifier
                .height(170.dp)
                .fillMaxWidth()
        )

        StationInfoCard(
            status = if (isStationEnabled) "Активна" else "Зупинена",
            mode = mode,
            powerMw = if (isStationEnabled) powerMw else 0,
            comment = if (isStationEnabled) comment else "Енергоблоки вимкнено оператором"
        )

        OutlinedButton(
            onClick = { isStationEnabled = !isStationEnabled },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isStationEnabled) "Зупинити станцію" else "Запустити станцію")
        }
    }
}

@Composable
private fun StationInfoCard(status: String, mode: String, powerMw: Int, comment: String) {
    Card(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = "Стан станції: $status", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(text = "Режим роботи: $mode", fontSize = 16.sp)
            Text(
                text = "Потужність генерації: $powerMw МВт",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(text = "Коментар: $comment", fontSize = 14.sp)
        }
    }
}

// ===================== ПЗ №4: Авторизація та реєстрація =====================
@Composable
fun Pz4AuthScreen() {
    var isRegisterMode by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isRegisterMode) {
            RegistrationForm(
                onSwitchToLogin = { isRegisterMode = false }
            )
        } else {
            LoginForm(
                onSwitchToRegister = { isRegisterMode = true }
            )
        }
    }
}

@Composable
private fun LoginForm(onSwitchToRegister: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Text(
        text = "ПЗ 4. Авторизація оператора ТЕС",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
    )

    OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        label = { Text("Email оператора") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(10.dp))

    OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("Пароль") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(16.dp))

    Button(
        onClick = {
            message = when {
                email.isBlank() || password.isBlank() -> "Будь ласка, заповніть усі поля"
                !email.contains("@") -> "Некоректний формат Email"
                password.length < 6 -> "Пароль має містити мінімум 6 символів"
                else -> "Авторизація успішна! Оператор: $email"
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Увійти")
    }

    Spacer(modifier = Modifier.height(8.dp))

    TextButton(onClick = onSwitchToRegister) {
        Text("Немає облікового запису? Зареєструватися")
    }

    if (message.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            color = if (message.contains("успішна"))
                MaterialTheme.colorScheme.primary
            else
                MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun RegistrationForm(onSwitchToLogin: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Text(
        text = "ПЗ 4. Реєстрація оператора ТЕС",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
    )

    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("ПІБ інженера") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(8.dp))

    OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        label = { Text("Email") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(8.dp))

    OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("Пароль") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(8.dp))

    OutlinedTextField(
        value = confirmPassword,
        onValueChange = { confirmPassword = it },
        label = { Text("Підтвердження пароля") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(16.dp))

    Button(
        onClick = {
            message = when {
                name.isBlank() || email.isBlank() || password.isBlank() || confirmPassword.isBlank() ->
                    "Заповніть усі поля"
                !email.contains("@") ->
                    "Некоректний формат Email"
                password.length < 6 ->
                    "Пароль має містити щонайменше 6 символів"
                password != confirmPassword ->
                    "Паролі не співпадають"
                else ->
                    "Реєстрація успішна! Оператор $name доданий."
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Зареєструватися")
    }

    Spacer(modifier = Modifier.height(8.dp))

    TextButton(onClick = onSwitchToLogin) {
        Text("Вже є акаунт? Увійти")
    }

    if (message.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            color = if (message.contains("успішна"))
                MaterialTheme.colorScheme.primary
            else
                MaterialTheme.colorScheme.error
        )
    }
}