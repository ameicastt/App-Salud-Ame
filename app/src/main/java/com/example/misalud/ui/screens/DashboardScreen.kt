package com.example.misalud.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.misalud.data.HealthRecord
import com.example.misalud.domain.recordsForDay
import com.example.misalud.domain.summarize
import com.example.misalud.ui.components.*
import com.example.misalud.ui.theme.metricColors
import java.time.LocalDate

@Composable
fun DashboardScreen(
    records: List<HealthRecord>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onHistory: () -> Unit
) {
    val today = rememberCurrentDate()
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedDate = selectedDay?.let { LocalDate.ofEpochDay(it) } ?: today
    val dayRecords = recordsForDay(records, selectedDate).sortedByDescending { it.recordedAt }
    val summary = summarize(dayRecords)
    val count = summary.count
    val colors = MaterialTheme.colorScheme
    val metrics = MaterialTheme.metricColors

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DaySelector(selectedDate) { selectedDay = if (it == today) null else it.toEpochDay() }
        }

        // Tarjeta resumen del día: muestra capacidad diaria y cuántas mediciones de cada una se han capturado.
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = colors.primaryContainer)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (selectedDate == today) "Resumen de hoy" else "Resumen del día",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimaryContainer
                            )
                            Text(
                                "${readingCount(count)} · ${count * 3} mediciones en total",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        FilledTonalButton(
                            onClick = onAdd,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Agregar")
                        }
                    }

                    if (count > 0) {
                        HorizontalDivider(color = colors.onPrimaryContainer.copy(alpha = 0.14f))

                        Text(
                            "Por tipo: $count de glucosa · $count de presión · $count de oxigenación",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onPrimaryContainer.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        when {
            isLoading -> item { LoadingRecords() }
            error != null -> item { ErrorRecords(error, onRetry) }
            else -> {
                item {
                    Text(
                        "Promedios del día",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Tarjeta destacada: Presión arterial
                item {
                    FeaturedMetricCard(
                        title = "Presión arterial",
                        value = "${summary.avgSystolic?.measureText() ?: "—"} / ${summary.avgDiastolic?.measureText() ?: "—"}",
                        unit = "mmHg (sistólica / diastólica)",
                        count = count,
                        icon = Icons.Default.FavoriteBorder,
                        container = metrics.pressureBg,
                        foreground = metrics.pressureFg,
                        accent = metrics.pressureAccent
                    )
                }

                // Cuadrícula de 2 columnas para Glucosa y Oxigenación (o vertical si la fuente es muy grande)
                item {
                    if (LocalDensity.current.fontScale > 1.2f) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CompactMetricCard(
                                title = "Glucosa en sangre",
                                value = summary.avgGlucose?.measureText() ?: "—",
                                unit = "mg/dL",
                                count = count,
                                icon = Icons.Default.WaterDrop,
                                container = metrics.glucoseBg,
                                foreground = metrics.glucoseFg,
                                accent = metrics.glucoseAccent
                            )
                            CompactMetricCard(
                                title = "Oxigenación",
                                value = summary.avgOxygen?.measureText() ?: "—",
                                unit = "% SpO₂",
                                count = count,
                                icon = Icons.Default.Air,
                                container = metrics.oxygenBg,
                                foreground = metrics.oxygenFg,
                                accent = metrics.oxygenAccent
                            )
                        }
                    } else {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CompactMetricCard(
                                title = "Glucosa",
                                value = summary.avgGlucose?.measureText() ?: "—",
                                unit = "mg/dL",
                                count = count,
                                icon = Icons.Default.WaterDrop,
                                container = metrics.glucoseBg,
                                foreground = metrics.glucoseFg,
                                accent = metrics.glucoseAccent,
                                modifier = Modifier.weight(1f)
                            )
                            CompactMetricCard(
                                title = "Oxigenación",
                                value = summary.avgOxygen?.measureText() ?: "—",
                                unit = "% SpO₂",
                                count = count,
                                icon = Icons.Default.Air,
                                container = metrics.oxygenBg,
                                foreground = metrics.oxygenFg,
                                accent = metrics.oxygenAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (dayRecords.isNotEmpty()) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Lecturas del día",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Toca para editar",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    items(dayRecords.take(3), key = { "dash-${it.id}" }) { record ->
                        DayPreviewRow(record = record, onClick = { onEdit(record.id) })
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onHistory,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) {
                        Text("Ver todos los registros por fecha")
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }

            }
        }
    }
}

@Composable
private fun DayPreviewRow(record: HealthRecord, onClick: () -> Unit) {
    val metrics = MaterialTheme.metricColors
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(record.timeText(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (record.notes.isNotBlank()) {
                    Text(
                        record.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricBadge(
                    label = "Presión",
                    value = "${record.systolic}/${record.diastolic}",
                    unit = "mmHg",
                    container = metrics.pressureBg,
                    foreground = metrics.pressureFg,
                    modifier = Modifier.weight(1f)
                )
                MetricBadge(
                    label = "Glucosa",
                    value = record.glucose.measureText(),
                    unit = "mg/dL",
                    container = metrics.glucoseBg,
                    foreground = metrics.glucoseFg,
                    modifier = Modifier.weight(1f)
                )
                MetricBadge(
                    label = "SpO₂",
                    value = "${record.oxygen}%",
                    unit = "Oxígeno",
                    container = metrics.oxygenBg,
                    foreground = metrics.oxygenFg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun DashboardScreenPreview() {
    com.example.misalud.ui.theme.MiSaludTheme {
        val now = System.currentTimeMillis()
        DashboardScreen(
            records = listOf(
                HealthRecord(1, now, 120, 80, 98.0, 98, "En ayunas"),
                HealthRecord(2, now - 3_600_000, 126, 84, 114.0, 97, "Después de comer")
            ),
            isLoading = false,
            error = null,
            onRetry = {},
            onAdd = {},
            onEdit = {},
            onHistory = {}
        )
    }
}
