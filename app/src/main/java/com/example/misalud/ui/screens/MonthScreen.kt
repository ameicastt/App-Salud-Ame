package com.example.misalud.ui.screens

import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.misalud.data.HealthRecord
import com.example.misalud.domain.DailyHealthPoint
import com.example.misalud.domain.dailyHealthPoints
import com.example.misalud.domain.recordsForMonth
import com.example.misalud.domain.summarize
import com.example.misalud.ui.components.*
import com.example.misalud.ui.theme.metricColors
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.max

private enum class MonthMetric(val label: String, val unit: String) {
    GLUCOSE("Glucosa", "mg/dL"),
    PRESSURE("Presión", "mmHg"),
    OXYGEN("Oxigenación", "% SpO₂")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthScreen(
    records: List<HealthRecord>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit
) {
    val currentMonth = YearMonth.from(rememberCurrentDate())
    var selectedMonth by rememberSaveable { mutableStateOf<String?>(null) }
    var showValues by rememberSaveable { mutableStateOf(false) }
    var selectedMetricName by rememberSaveable { mutableStateOf(MonthMetric.GLUCOSE.name) }
    val selectedMetric = MonthMetric.valueOf(selectedMetricName)
    val month = selectedMonth?.let { YearMonth.parse(it) } ?: currentMonth
    val selectMonth: (YearMonth) -> Unit = { selectedMonth = if (it == currentMonth) null else it.toString() }
    val monthRecords = recordsForMonth(records, month)
    val summary = summarize(monthRecords)
    val dailyPoints = dailyHealthPoints(records, month)
    val pointsByDay = dailyPoints.associateBy { it.date.dayOfMonth }
    val monthTitle = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", SpanishLocale))
        .replaceFirstChar { it.titlecase(SpanishLocale) }
    val metrics = MaterialTheme.metricColors

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = { selectMonth(month.minusMonths(1)) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Mes anterior")
                    }
                    Text(
                        monthTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { selectMonth(month.plusMonths(1)) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Mes siguiente")
                    }
                }
            }
        }

        when {
            isLoading -> item { LoadingRecords() }
            error != null -> item { ErrorRecords(error, onRetry) }
            monthRecords.isEmpty() -> item {
                EmptyRecords(
                    title = "Este mes aún está vacío",
                    description = "Cuando guardes lecturas en $monthTitle, verás aquí tus promedios mensuales y las gráficas por día."
                )
            }
            else -> {
                item {
                    Text(
                        "${readingCount(summary.count)} en ${dailyPoints.size} ${if (dailyPoints.size == 1) "día" else "días"}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Tarjetas de promedio mensual lado a lado
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricBadge(
                            label = "Glucosa prom.",
                            value = summary.avgGlucose?.measureText() ?: "—",
                            unit = "mg/dL",
                            container = metrics.glucoseBg,
                            foreground = metrics.glucoseFg,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadge(
                            label = "Presión prom.",
                            value = "${summary.avgSystolic?.measureText() ?: "—"}/${summary.avgDiastolic?.measureText() ?: "—"}",
                            unit = "mmHg",
                            container = metrics.pressureBg,
                            foreground = metrics.pressureFg,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadge(
                            label = "Oxígeno prom.",
                            value = summary.avgOxygen?.measureText() ?: "—",
                            unit = "% SpO₂",
                            container = metrics.oxygenBg,
                            foreground = metrics.oxygenFg,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Selector interactivo de métrica para la gráfica mensual
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Tendencia diaria del mes",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MonthMetric.entries.forEach { metric ->
                                    FilterChip(
                                        selected = selectedMetric == metric,
                                        onClick = { selectedMetricName = metric.name },
                                        label = { Text(metric.label) }
                                    )
                                }
                            }

                            val primaryColor = when (selectedMetric) {
                                MonthMetric.GLUCOSE -> metrics.glucoseAccent
                                MonthMetric.PRESSURE -> metrics.pressureAccent
                                MonthMetric.OXYGEN -> metrics.oxygenAccent
                            }
                            val secondaryColor = MaterialTheme.colorScheme.secondary

                            MonthlyMetricChart(
                                metric = selectedMetric,
                                pointsByDay = pointsByDay,
                                daysInMonth = month.lengthOfMonth(),
                                averageLine = when (selectedMetric) {
                                    MonthMetric.GLUCOSE -> summary.avgGlucose
                                    MonthMetric.PRESSURE -> summary.avgSystolic
                                    MonthMetric.OXYGEN -> summary.avgOxygen
                                },
                                primaryColor = primaryColor,
                                secondaryColor = secondaryColor
                            )

                            val minVal = when (selectedMetric) {
                                MonthMetric.GLUCOSE -> dailyPoints.minOf { it.avgGlucose }.measureText()
                                MonthMetric.PRESSURE -> "${dailyPoints.minOf { it.avgSystolic }.measureText()}/${dailyPoints.minOf { it.avgDiastolic }.measureText()}"
                                MonthMetric.OXYGEN -> dailyPoints.minOf { it.avgOxygen }.measureText()
                            }
                            val maxVal = when (selectedMetric) {
                                MonthMetric.GLUCOSE -> dailyPoints.maxOf { it.avgGlucose }.measureText()
                                MonthMetric.PRESSURE -> "${dailyPoints.maxOf { it.avgSystolic }.measureText()}/${dailyPoints.maxOf { it.avgDiastolic }.measureText()}"
                                MonthMetric.OXYGEN -> dailyPoints.maxOf { it.avgOxygen }.measureText()
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Mínimo: $minVal ${selectedMetric.unit}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Máximo: $maxVal ${selectedMetric.unit}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                if (selectedMetric == MonthMetric.PRESSURE)
                                    "Barra alta: sistólica · barra oscura: diastólica. Línea punteada: promedio sistólico."
                                else
                                    "Cada barra es el promedio de ese día. Línea punteada: promedio del mes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    TextButton(onClick = { showValues = !showValues }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (showValues) "Ocultar tabla diaria" else "Ver tabla diaria")
                        Icon(if (showValues) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                    }
                }

                if (showValues) {
                    dailyPoints.forEach { point ->
                        item(key = "value-${point.date}") {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(point.date.shortText(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(readingCount(point.count), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Glucosa: ${point.avgGlucose.measureText()} mg/dL", style = MaterialTheme.typography.bodySmall)
                                        Text("Presión: ${point.avgSystolic.measureText()}/${point.avgDiastolic.measureText()}", style = MaterialTheme.typography.bodySmall)
                                        Text("SpO₂: ${point.avgOxygen.measureText()}%", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyMetricChart(
    metric: MonthMetric,
    pointsByDay: Map<Int, DailyHealthPoint>,
    daysInMonth: Int,
    averageLine: Double?,
    primaryColor: Color,
    secondaryColor: Color
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val chartDescription = "Gráfica mensual de ${metric.label} en ${metric.unit}."

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .padding(top = 8.dp)
            .semantics { contentDescription = chartDescription }
    ) {
        val left = 40.dp.toPx()
        val right = 8.dp.toPx()
        val top = 12.dp.toPx()
        val bottom = size.height - 28.dp.toPx()
        val chartWidth = size.width - left - right
        val chartHeight = bottom - top

        val rawMax = when (metric) {
            MonthMetric.GLUCOSE -> pointsByDay.values.maxOfOrNull { it.avgGlucose } ?: 100.0
            MonthMetric.PRESSURE -> pointsByDay.values.maxOfOrNull { it.avgSystolic } ?: 140.0
            MonthMetric.OXYGEN -> 100.0
        }
        val maxValue = if (metric == MonthMetric.OXYGEN) 100.0 else max(20.0, ceil(rawMax / 20.0) * 20.0)
        val cellWidth = chartWidth / daysInMonth
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor.toArgb()
            textSize = 11.sp.toPx()
        }

        listOf(0.0, maxValue / 2, maxValue).forEach { value ->
            val y = bottom - (value / maxValue * chartHeight).toFloat()
            drawLine(gridColor, Offset(left, y), Offset(size.width - right, y), strokeWidth = 1.dp.toPx())
            paint.textAlign = Paint.Align.RIGHT
            drawContext.canvas.nativeCanvas.drawText(value.toInt().toString(), left - 6.dp.toPx(), y + 4.dp.toPx(), paint)
        }

        pointsByDay.forEach { (day, point) ->
            when (metric) {
                MonthMetric.GLUCOSE, MonthMetric.OXYGEN -> {
                    val value = if (metric == MonthMetric.GLUCOSE) point.avgGlucose else point.avgOxygen
                    val height = (value / maxValue * chartHeight).toFloat().coerceAtMost(chartHeight)
                    val width = max(3.dp.toPx(), cellWidth * 0.62f)
                    val x = left + (day - 0.5f) * cellWidth - width / 2
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(x, bottom - height),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(3.dp.toPx())
                    )
                }
                MonthMetric.PRESSURE -> {
                    val sysHeight = (point.avgSystolic / maxValue * chartHeight).toFloat().coerceAtMost(chartHeight)
                    val diaHeight = (point.avgDiastolic / maxValue * chartHeight).toFloat().coerceAtMost(chartHeight)
                    val width = max(2.dp.toPx(), cellWidth * 0.34f)
                    val centerX = left + (day - 0.5f) * cellWidth
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(centerX - width - 0.5.dp.toPx(), bottom - sysHeight),
                        size = Size(width, sysHeight),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                    drawRoundRect(
                        color = secondaryColor,
                        topLeft = Offset(centerX + 0.5.dp.toPx(), bottom - diaHeight),
                        size = Size(width, diaHeight),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }
            }
        }

        if (averageLine != null && maxValue > 0) {
            val avgY = bottom - (averageLine / maxValue * chartHeight).toFloat().coerceIn(0f, chartHeight)
            drawLine(
                color = primaryColor.copy(alpha = 0.8f),
                start = Offset(left, avgY),
                end = Offset(size.width - right, avgY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )
        }

        listOf(1, 8, 15, 22, daysInMonth).distinct().forEach { day ->
            val x = left + (day - 0.5f) * cellWidth
            paint.textAlign = Paint.Align.CENTER
            drawContext.canvas.nativeCanvas.drawText(day.toString(), x, bottom + 18.dp.toPx(), paint)
        }
    }
}
