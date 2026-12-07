package ua.kpi.practical_work_1.pr5

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.CombinedChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Description
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.CombinedData
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import kotlin.random.Random

@Composable
fun Pr5Lesson19Screen(level: Pr5Level) {
    when (level) {
        Pr5Level.BASIC -> Lesson19Basic()
        Pr5Level.MEDIUM -> Lesson19Medium()
        Pr5Level.ADVANCED -> Lesson19Advanced()
    }
}

@Composable
private fun Lesson19Basic() {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Добовий графік потужності Газової ТЕС (МВт)",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(12.dp))
        AndroidView(
            factory = { context ->
                LineChart(context).apply {
                    val random = Random(505)
                    val entries = (0..23).map { hour ->
                        val base = if (hour in 8..21) 180f else 130f
                        Entry(hour.toFloat(), base + random.nextFloat() * 45f)
                    }
                    val dataSet = LineDataSet(entries, "Генерація ТЕС (МВт)").apply {
                        color = AndroidColor.BLUE
                        lineWidth = 2.5f
                        setDrawCircles(true)
                        setDrawValues(false)
                    }
                    data = LineData(dataSet)
                    description = Description().apply { text = "Години доби" }
                    axisRight.isEnabled = false
                    setTouchEnabled(true)
                    setPinchZoom(true)
                    setScaleEnabled(true)
                    animateX(800)
                }
            },
            modifier = Modifier.fillMaxWidth().height(320.dp)
        )
    }
}

@Composable
private fun Lesson19Medium() {
    val zones = remember {
        listOf("Блок №1", "Блок №2", "Котельня", "Компресорна", "Вл. потреби")
    }
    var selectedBar by remember { mutableStateOf<Pair<String, Float>?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Порівняння навантаження вузлів Газової ТЕС",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(12.dp))
        Box(modifier = Modifier.fillMaxWidth().height(320.dp)) {
            AndroidView(
                factory = { context ->
                    BarChart(context).apply {
                        val values = listOf(112.4f, 98.7f, 64.2f, 41.5f, 18.9f)
                        val entries = values.mapIndexed { i, v -> BarEntry(i.toFloat(), v) }
                        val dataSet = BarDataSet(entries, "Навантаження (МВт)").apply {
                            color = AndroidColor.rgb(216, 27, 96)
                            valueTextColor = AndroidColor.BLACK
                            valueTextSize = 11f
                            isHighlightEnabled = true
                        }
                        xAxis.valueFormatter = object : ValueFormatter() {
                            override fun getFormattedValue(value: Float): String {
                                val idx = value.toInt()
                                return if (idx in zones.indices) zones[idx] else ""
                            }
                        }
                        xAxis.granularity = 1f
                        xAxis.isGranularityEnabled = true
                        axisRight.isEnabled = false
                        data = BarData(dataSet)
                        description = Description().apply { text = "Вузли станції" }
                        setTouchEnabled(true)
                        setPinchZoom(true)
                        animateY(800)
                        setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                            override fun onValueSelected(e: Entry?, h: Highlight?) {
                                if (e != null) {
                                    val idx = e.x.toInt().coerceIn(0, zones.lastIndex)
                                    selectedBar = zones[idx] to e.y
                                }
                            }
                            override fun onNothingSelected() {
                                selectedBar = null
                            }
                        })
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            selectedBar?.let { (zone, load) ->
                Card(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = "Вузол: $zone\nПотужність: ${"%.1f".format(load)} МВт",
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Lesson19Advanced() {
    val intervals = listOf("Години", "Дні", "Тижні")
    var interval by remember { mutableStateOf("Години") }
    var selectedPoint by remember { mutableStateOf<Pair<String, Float>?>(null) }

    val dataset = remember(interval) {
        val random = Random(519 + interval.hashCode())
        when (interval) {
            "Години" -> (0..23).map { "$it:00" to (140f + random.nextFloat() * 80f) }
            "Дні" -> (1..7).map { "День $it" to (3600f + random.nextFloat() * 900f) }
            else -> (1..4).map { "Тиж. $it" to (24000f + random.nextFloat() * 5000f) }
        }
    }
    val values = dataset.map { it.second }
    val avgVal = values.average().toFloat()
    val maxVal = values.maxOrNull() ?: 0f
    val minVal = values.minOrNull() ?: 0f
    val unit = if (interval == "Години") "МВт" else "МВт·год"

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Комбінований графік Газової ТЕС (Факт + Прогноз)",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            intervals.forEach { item ->
                Button(
                    onClick = {
                        interval = item
                        selectedPoint = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (interval == item) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Text(item)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Додаткові статистичні показники (середнє, пікове, мінімальне)
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Text("Сер: ${"%.1f".format(avgVal)} $unit", style = MaterialTheme.typography.bodySmall)
                Text("Пік: ${"%.1f".format(maxVal)} $unit", style = MaterialTheme.typography.bodySmall)
                Text("Мін: ${"%.1f".format(minVal)} $unit", style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(modifier = Modifier.fillMaxWidth().height(340.dp)) {
            AndroidView(
                factory = { context ->
                    CombinedChart(context).apply {
                        description = Description().apply { text = "Газова ТЕС" }
                        setTouchEnabled(true)
                        setPinchZoom(true)
                        setScaleEnabled(true)
                        axisRight.isEnabled = false
                        xAxis.granularity = 1f
                        xAxis.isGranularityEnabled = true
                    }
                },
                update = { chart ->
                    val labels = dataset.map { it.first }
                    val barEntries = dataset.mapIndexed { i, p -> BarEntry(i.toFloat(), p.second) }
                    val lineEntries = dataset.mapIndexed { i, p ->
                        Entry(i.toFloat(), p.second * (0.97f + (i % 3) * 0.025f))
                    }

                    val barSet = BarDataSet(barEntries, "Факт ($unit)").apply {
                        color = AndroidColor.rgb(186, 104, 200)
                        valueTextSize = 9f
                        setDrawValues(interval != "Години")
                    }
                    val lineSet = LineDataSet(lineEntries, "Прогноз ($unit)").apply {
                        color = AndroidColor.BLUE
                        lineWidth = 2.5f
                        setDrawCircles(true)
                        setDrawValues(false)
                        mode = LineDataSet.Mode.CUBIC_BEZIER
                    }

                    chart.data = CombinedData().apply {
                        setData(BarData(barSet))
                        setData(LineData(lineSet))
                    }
                    chart.xAxis.valueFormatter = object : ValueFormatter() {
                        override fun getFormattedValue(value: Float): String {
                            val idx = value.toInt()
                            return if (idx in labels.indices) labels[idx] else ""
                        }
                    }
                    chart.setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                        override fun onValueSelected(e: Entry?, h: Highlight?) {
                            if (e != null && labels.isNotEmpty()) {
                                val idx = e.x.toInt().coerceIn(0, labels.lastIndex)
                                selectedPoint = labels[idx] to e.y
                            }
                        }
                        override fun onNothingSelected() {
                            selectedPoint = null
                        }
                    })
                    chart.invalidate()
                },
                modifier = Modifier.fillMaxSize()
            )

            selectedPoint?.let { (lbl, value) ->
                Card(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = "$lbl: ${"%.1f".format(value)} $unit",
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}