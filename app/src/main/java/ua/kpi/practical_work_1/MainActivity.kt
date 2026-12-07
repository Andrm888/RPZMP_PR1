package ua.kpi.practical_work_1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ua.kpi.practical_work_1.pr3.Pz10RestApiScreen
import ua.kpi.practical_work_1.pr3.Pz11AuthTokenScreen
import ua.kpi.practical_work_1.pr3.Pz12ErrorHandlingScreen
import ua.kpi.practical_work_1.pr3.Pz9RepositoryScreen
import ua.kpi.practical_work_1.ui.theme.PracticalWork1Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PracticalWork1Theme {
                var selectedPz by remember { mutableIntStateOf(9) }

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
                                text = "Thermal Practice • ПР №3 (Варіант 5)",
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
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(9, 10, 11, 12).forEach { pz ->
                                    Button(
                                        onClick = { selectedPz = pz },
                                        enabled = selectedPz != pz,
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("ПЗ $pz")
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        when (selectedPz) {
                            9 -> Pz9RepositoryScreen()
                            10 -> Pz10RestApiScreen()
                            11 -> Pz11AuthTokenScreen()
                            12 -> Pz12ErrorHandlingScreen()
                        }
                    }
                }
            }
        }
    }
}