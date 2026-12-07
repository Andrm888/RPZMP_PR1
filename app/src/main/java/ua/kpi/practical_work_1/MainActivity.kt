package ua.kpi.practical_work_1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ua.kpi.practical_work_1.pr6.Pz21AnimationScreen
import ua.kpi.practical_work_1.pr6.Pz22CsvJsonScreen
import ua.kpi.practical_work_1.pr6.Pz23MediaDocsScreen
import ua.kpi.practical_work_1.pr6.Pz24PdfReportScreen
import ua.kpi.practical_work_1.pr6.Pz25TestingScreen
import ua.kpi.practical_work_1.pr6.Pz26ResourcesScreen
import ua.kpi.practical_work_1.pr6.Pz27ReleaseScreen
import ua.kpi.practical_work_1.ui.theme.PracticalWork1Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var isDarkTheme by remember { mutableStateOf(false) }
            var selectedPz by remember { mutableIntStateOf(21) }

            PracticalWork1Theme(darkTheme = isDarkTheme) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Thermal Practice • ПР №6 (Варіант 5)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Теплова електростанція на природному газі",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                (21..27).forEach { pz ->
                                    Button(
                                        onClick = { selectedPz = pz },
                                        enabled = selectedPz != pz,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("ПЗ $pz")
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        when (selectedPz) {
                            21 -> Pz21AnimationScreen()
                            22 -> Pz22CsvJsonScreen()
                            23 -> Pz23MediaDocsScreen()
                            24 -> Pz24PdfReportScreen()
                            25 -> Pz25TestingScreen()
                            26 -> Pz26ResourcesScreen(
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = { isDarkTheme = it }
                            )
                            27 -> Pz27ReleaseScreen()
                        }
                    }
                }
            }
        }
    }
}