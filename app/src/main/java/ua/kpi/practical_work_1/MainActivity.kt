package ua.kpi.practical_work_1

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import ua.kpi.practical_work_1.pr5.GasPlantNotificationConfig
import ua.kpi.practical_work_1.pr5.Pr5Lesson
import ua.kpi.practical_work_1.pr5.Pr5Lesson17Screen
import ua.kpi.practical_work_1.pr5.Pr5Lesson18Screen
import ua.kpi.practical_work_1.pr5.Pr5Lesson19Screen
import ua.kpi.practical_work_1.pr5.Pr5Lesson20Screen
import ua.kpi.practical_work_1.pr5.Pr5LessonBar
import ua.kpi.practical_work_1.pr5.Pr5Level
import ua.kpi.practical_work_1.pr5.Pr5LevelSelector
import ua.kpi.practical_work_1.ui.theme.PracticalWork1Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        // Створення каналів та запит дозволу на сповіщення (Android 13+)
        GasPlantNotificationConfig.createChannels(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }

        val sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager

        setContent {
            PracticalWork1Theme {
                var selectedLesson by remember { mutableStateOf(Pr5Lesson.PZ17) }
                var selectedLevel by remember { mutableStateOf(Pr5Level.BASIC) }

                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                        Pr5LessonBar(
                            selected = selectedLesson,
                            onSelect = { selectedLesson = it }
                        )
                        Pr5LevelSelector(
                            selected = selectedLevel,
                            onSelectedChange = { selectedLevel = it }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        HorizontalDivider()

                        when (selectedLesson) {
                            Pr5Lesson.PZ17 -> Pr5Lesson17Screen(selectedLevel, sensorManager)
                            Pr5Lesson.PZ18 -> Pr5Lesson18Screen(selectedLevel, sensorManager)
                            Pr5Lesson.PZ19 -> Pr5Lesson19Screen(selectedLevel)
                            Pr5Lesson.PZ20 -> Pr5Lesson20Screen(selectedLevel, sensorManager)
                        }
                    }
                }
            }
        }
    }
}