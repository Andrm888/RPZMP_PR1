package ua.kpi.practical_work_1.pr2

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Pz6FormScreen() {
    var stationName by remember { mutableStateOf("") }
    var operatorEmail by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var powerCapacity by remember { mutableStateOf("") }

    var nameError by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf(false) }
    var capacityError by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var isSubmitted by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "ПЗ 6. Реєстрація газової ТЕС",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        ValidatedField(
            value = stationName,
            onValueChange = { stationName = it; nameError = false },
            label = "Назва теплової електростанції",
            helperText = "Введіть офіційну назву, наприклад: Київська ТЕЦ-5",
            errorText = "Назва станції не може бути порожньою",
            isError = nameError
        )

        ValidatedField(
            value = operatorEmail,
            onValueChange = { operatorEmail = it; emailError = false },
            label = "Email диспетчера",
            helperText = "Формат: operator@tes.ua",
            errorText = "Некоректний формат Email (потрібні @ та крапка)",
            isError = emailError,
            keyboardType = KeyboardType.Email
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it; passwordError = false },
            label = { Text("Пароль доступу") },
            isError = passwordError,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = if (passwordError)
                "Пароль має містити ≥8 символів, велику літеру та цифру"
            else
                "Мін. 8 символів, велика літера та цифра",
            style = MaterialTheme.typography.bodySmall,
            color = if (passwordError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )

        ValidatedField(
            value = powerCapacity,
            onValueChange = { powerCapacity = it; capacityError = false },
            label = "Встановлена потужність (МВт)",
            helperText = "Наприклад: 350",
            errorText = "Введіть число більше 0",
            isError = capacityError,
            keyboardType = KeyboardType.Number
        )

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = {
                isSubmitted = false
                var valid = true
                if (stationName.isBlank()) { nameError = true; valid = false }
                if (!operatorEmail.contains("@") || !operatorEmail.contains(".")) { emailError = true; valid = false }
                if (password.length < 8 || !password.any { it.isUpperCase() } || !password.any { it.isDigit() }) {
                    passwordError = true; valid = false
                }
                val cap = powerCapacity.toDoubleOrNull()
                if (cap == null || cap <= 0.0) { capacityError = true; valid = false }

                if (valid) {
                    isLoading = true
                    scope.launch {
                        delay(1200)
                        isLoading = false
                        isSubmitted = true
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Зареєструвати об'єкт")
        }

        if (isLoading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
            }
        }

        if (isSubmitted) {
            Text(
                text = "Станцію «$stationName» (${powerCapacity} МВт) успішно зареєстровано та перевірено!",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun ValidatedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    helperText: String,
    errorText: String,
    isError: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth()
    )
    Text(
        text = if (isError) errorText else helperText,
        style = MaterialTheme.typography.bodySmall,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    )
}