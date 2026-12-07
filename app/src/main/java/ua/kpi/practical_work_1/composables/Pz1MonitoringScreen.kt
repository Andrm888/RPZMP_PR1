package ua.kpi.practical_work_1.composables

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

/**
 * Екран ПЗ №1 (просунутий рівень):
 * моніторинг потужності та витрати палива газової ТЕС із плавною анімацією State.
 */
@Composable
fun Pz1MonitoringScreen(modifier: Modifier = Modifier) {
    // Стан для поточної потужності (МВт) та витрати природного газу (м³/год)
    var powerMw by remember { mutableIntStateOf(180) }
    var gasFlow by remember { mutableIntStateOf(42300) }

    // Плавна анімація зміни числових значень при оновленні стану
    val animatedPower by animateIntAsState(
        targetValue = powerMw,
        label = "PowerAnimation"
    )
    val animatedGas by animateIntAsState(
        targetValue = gasFlow,
        label = "GasAnimation"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "ТЕС на природному газі",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "ПЗ №1 • Базовий моніторинг генерації",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Компонування показників у Row та Column всередині картки Material 3
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Активна потужність:", fontSize = 18.sp)
                    Text(
                        text = "$animatedPower МВт",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Витрата газу:", fontSize = 18.sp)
                    Text(
                        text = "$animatedGas м³/год",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Кнопка динамічного оновлення даних
        Button(
            onClick = {
                powerMw = Random.nextInt(120, 350)
                gasFlow = powerMw * 235 + Random.nextInt(-600, 600)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Оновити показники")
        }
    }
}