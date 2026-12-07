package ua.kpi.practical_work_1.pr6

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

// ===================== ПЗ №23: Фотографії та документи ТЕС =====================
data class StationMediaFile(
    val id: Long,
    val type: String, // "Фото" або "Документ"
    val name: String,
    val dateFormatted: String,
    val uri: Uri? = null,
    val thumbnail: ImageBitmap? = null
)

@Composable
fun Pz23MediaDocsScreen() {
    val context = LocalContext.current
    val sdf = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    var files by remember {
        mutableStateOf(
            listOf(
                StationMediaFile(1L, "Документ", "Паспорт_Газової_Турбіни_ГТ-115.pdf", "07.12.2026 10:15"),
                StationMediaFile(2L, "Документ", "Акт_огляду_котлоагрегату.docx", "07.12.2026 11:40")
            )
        )
    }
    var filterType by remember { mutableStateOf("Всі") }
    var sortByType by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<StationMediaFile?>(null) }
    var renameText by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            val bmp = decodeThumbnailSafe(context, it)
            files = listOf(
                StationMediaFile(
                    id = System.currentTimeMillis(),
                    type = "Фото",
                    name = queryDisplayName(context, it),
                    dateFormatted = sdf.format(Date()),
                    uri = it,
                    thumbnail = bmp
                )
            ) + files
        }
    }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            files = listOf(
                StationMediaFile(
                    id = System.currentTimeMillis(),
                    type = "Документ",
                    name = queryDisplayName(context, it),
                    dateFormatted = sdf.format(Date()),
                    uri = it
                )
            ) + files
        }
    }

    val displayed = files
        .filter { filterType == "Всі" || it.type == filterType }
        .let { list -> if (sortByType) list.sortedBy { it.type } else list.sortedByDescending { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "ПЗ 23. Фото та документи ТЕС",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                Text("Додати фото")
            }
            OutlinedButton(onClick = { docPicker.launch("*/*") }, modifier = Modifier.weight(1f)) {
                Text("Додати документ")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Всі", "Фото", "Документ").forEach { t ->
                FilterChip(
                    selected = filterType == t,
                    onClick = { filterType = t },
                    label = { Text(t) }
                )
            }
            FilterChip(
                selected = sortByType,
                onClick = { sortByType = !sortByType },
                label = { Text(if (sortByType) "Сорт: Тип" else "Сорт: Дата") }
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(displayed, key = { it.id }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item.thumbnail?.let { bmp ->
                            Image(
                                bitmap = bmp,
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = item.name, fontWeight = FontWeight.Bold)
                            Text(text = "${item.type} • ${item.dateFormatted}", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = {
                            renameTarget = item
                            renameText = item.name
                        }) { Text("Редагувати") }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Перейменувати файл") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameText.isNotBlank()) {
                        files = files.map { if (it.id == target.id) it.copy(name = renameText.trim()) else it }
                    }
                    renameTarget = null
                }) { Text("Зберегти") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Скасувати") }
            }
        )
    }
}

private fun decodeThumbnailSafe(context: Context, uri: Uri): ImageBitmap? {
    return try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
        }
    } catch (_: Exception) {
        null
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    var result: String? = null
    context.contentResolver.query(uri, arrayOf("_display_name"), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            val idx = c.getColumnIndex("_display_name")
            if (idx >= 0) result = c.getString(idx)
        }
    }
    return result ?: uri.lastPathSegment ?: "Файл_ТЕС"
}

// ===================== ПЗ №24: Генерація багатосторінкового PDF-звіту =====================
@Composable
fun Pz24PdfReportScreen() {
    val context = LocalContext.current
    var pointsCount by remember { mutableStateOf("8") }
    var maxPower by remember { mutableStateOf("320") }
    var minTemp by remember { mutableStateOf("510") }
    var resultInfo by remember { mutableStateOf("Натисніть кнопку для генерації PDF-звіту (3 сторінки)") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "ПЗ 24. Генерація PDF-звіту ТЕС",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Формує багатосторінковий PDF (Android PdfDocument): стор. 1 — таблиця, стор. 2 — графік, стор. 3 — аналітика.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = pointsCount,
            onValueChange = { pointsCount = it },
            label = { Text("Кількість вимірів") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = maxPower,
            onValueChange = { maxPower = it },
            label = { Text("Максимальна потужність (МВт)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = minTemp,
            onValueChange = { minTemp = it },
            label = { Text("Мінімальна температура пари (°C)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val n = (pointsCount.toIntOrNull() ?: 8).coerceIn(3, 15)
                val pMax = (maxPower.toIntOrNull() ?: 320).coerceAtLeast(100)
                val tMin = (minTemp.toIntOrNull() ?: 510).coerceAtLeast(300)
                val pdfFile = generateThermalPdfReport(context, n, pMax, tMin)
                resultInfo = if (pdfFile != null) {
                    "PDF успішно згенеровано!\nФайл: ${pdfFile.name}\nРозмір: ${pdfFile.length() / 1024} КБ\nШлях: ${pdfFile.absolutePath}"
                } else {
                    "Помилка при створенні PDF-файлу"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Згенерувати багатосторінковий PDF")
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Text(text = resultInfo, modifier = Modifier.padding(14.dp))
        }
    }
}

private fun generateThermalPdfReport(
    context: Context,
    points: Int,
    maxPowerMw: Int,
    minTempC: Int
): File? {
    return try {
        val pdf = PdfDocument()
        val titlePaint = Paint().apply { textSize = 18f; isFakeBoldText = true; color = AndroidColor.BLACK }
        val textPaint = Paint().apply { textSize = 12f; color = AndroidColor.BLACK }
        val linePaint = Paint().apply { color = AndroidColor.BLUE; strokeWidth = 3f }
        val axisPaint = Paint().apply { color = AndroidColor.DKGRAY; strokeWidth = 2f }

        val values = List(points) { idx ->
            Triple(
                String.format(Locale.US, "%02d:00", (idx * 2) % 24),
                Random.nextInt((maxPowerMw * 0.55).toInt(), maxPowerMw + 1),
                Random.nextInt(minTempC, minTempC + 35)
            )
        }

        // Сторінка 1: Таблиця показників
        val p1 = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        var y = 60f
        p1.canvas.drawText("Звіт газової теплової електростанції (Варіант №5)", 40f, y, titlePaint)
        y += 28f
        p1.canvas.drawText("Час          | Потужність (МВт)   | Температура пари (°C)", 40f, y, textPaint)
        y += 12f
        p1.canvas.drawLine(40f, y, 540f, y, axisPaint)
        y += 20f
        values.forEach { (time, power, temp) ->
            p1.canvas.drawText("$time        | $power МВт              | $temp °C", 40f, y, textPaint)
            y += 22f
        }
        pdf.finishPage(p1)

        // Сторінка 2: Графік потужності
        val p2 = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 2).create())
        p2.canvas.drawText("Графік добової потужності газової ТЕС (МВт)", 40f, 60f, titlePaint)
        val left = 60f; val bottom = 420f; val width = 460f; val height = 280f
        p2.canvas.drawLine(left, bottom, left + width, bottom, axisPaint)
        p2.canvas.drawLine(left, bottom - height, left, bottom, axisPaint)
        val stepX = width / (values.size - 1).coerceAtLeast(1)
        for (i in 0 until values.size - 1) {
            val x1 = left + i * stepX
            val y1 = bottom - (values[i].second.toFloat() / maxPowerMw) * height
            val x2 = left + (i + 1) * stepX
            val y2 = bottom - (values[i + 1].second.toFloat() / maxPowerMw) * height
            p2.canvas.drawLine(x1, y1, x2, y2, linePaint)
        }
        pdf.finishPage(p2)

        // Сторінка 3: Аналітичні висновки
        val p3 = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 3).create())
        val avgP = values.map { it.second }.average()
        p3.canvas.drawText("Аналітичні висновки та рекомендації", 40f, 60f, titlePaint)
        p3.canvas.drawText("Кількість вимірів: $points", 40f, 100f, textPaint)
        p3.canvas.drawText("Середня потужність: ${String.format(Locale.US, "%.1f", avgP)} МВт", 40f, 125f, textPaint)
        p3.canvas.drawText("Рекомендація: оптимізувати тиск газу у пікові години.", 40f, 155f, textPaint)
        pdf.finishPage(p3)

        val outFile = File(context.filesDir, "Thermal_TES_Report_PR6.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        outFile
    } catch (_: Exception) {
        null
    }
}