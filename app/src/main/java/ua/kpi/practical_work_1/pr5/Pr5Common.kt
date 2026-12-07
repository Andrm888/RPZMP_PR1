package ua.kpi.practical_work_1.pr5

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class Pr5Lesson(val title: String) {
    PZ17("ПЗ 17"),
    PZ18("ПЗ 18"),
    PZ19("ПЗ 19"),
    PZ20("ПЗ 20")
}

enum class Pr5Level(val label: String) {
    BASIC("Базовий"),
    MEDIUM("Середній"),
    ADVANCED("Просунутий")
}

@Composable
fun Pr5LessonBar(
    selected: Pr5Lesson,
    onSelect: (Pr5Lesson) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Pr5Lesson.entries.forEach { lesson ->
            FilterChip(
                selected = lesson == selected,
                onClick = { onSelect(lesson) },
                label = { Text(lesson.title) }
            )
        }
    }
}

@Composable
fun Pr5LevelSelector(
    selected: Pr5Level,
    onSelectedChange: (Pr5Level) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Вибір рівня складності (Газова ТЕС)",
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Pr5Level.entries.forEach { level ->
                Button(
                    onClick = { onSelectedChange(level) },
                    enabled = level != selected,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(level.label, maxLines = 1)
                }
            }
        }
    }
}