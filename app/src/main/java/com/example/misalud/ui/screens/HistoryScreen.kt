package com.example.misalud.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.misalud.data.HealthRecord
import com.example.misalud.domain.localDate
import com.example.misalud.domain.recordsForDay
import com.example.misalud.ui.components.*
import com.example.misalud.ui.theme.metricColors
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    records: List<HealthRecord>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (HealthRecord) -> Unit
) {
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var filterMode by rememberSaveable { mutableStateOf("all") }
    var pendingDelete by remember { mutableStateOf<HealthRecord?>(null) }
    val context = LocalContext.current
    val today = rememberCurrentDate()
    val filteredDate = when (filterMode) {
        "today" -> today
        "date" -> selectedDay?.let { LocalDate.ofEpochDay(it) } ?: today
        else -> null
    }
    val filtered = filteredDate?.let { recordsForDay(records, it) } ?: records
    val grouped = filtered.groupBy { it.localDate() }.toSortedMap(compareByDescending { it })

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    modifier = Modifier.heightIn(min = 44.dp),
                    selected = filterMode == "all",
                    onClick = { filterMode = "all" },
                    label = { Text("Todos") }
                )
                FilterChip(
                    modifier = Modifier.heightIn(min = 44.dp),
                    selected = filterMode == "today",
                    onClick = { filterMode = "today" },
                    label = { Text("Hoy") }
                )
                FilterChip(
                    modifier = Modifier.heightIn(min = 44.dp),
                    selected = filterMode == "date",
                    onClick = {
                        val start = filteredDate ?: today
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                selectedDay = LocalDate.of(year, month + 1, day).toEpochDay()
                                filterMode = "date"
                            },
                            start.year, start.monthValue - 1, start.dayOfMonth
                        ).show()
                    },
                    label = {
                        Text(
                            if (filterMode == "date" && filteredDate != null) filteredDate.shortText()
                            else "Por fecha"
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
        }

        when {
            isLoading -> item { LoadingRecords() }
            error != null -> item { ErrorRecords(error, onRetry) }
            filtered.isEmpty() -> item {
                EmptyRecords(
                    title = "No hay registros",
                    description = if (filteredDate == null) "Tus lecturas aparecerán aquí, ordenadas por fecha." else "No hay lecturas del ${filteredDate.fullText()}.",
                    onAdd = onAdd
                )
            }
            else -> {
                item {
                    Text(
                        "${readingCount(filtered.size)}${if (filteredDate == null) { if (filtered.size == 1) " guardado" else " guardados" } else " en la fecha elegida"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                grouped.forEach { (date, dayRecords) ->
                    item(key = "day-$date") {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                date.fullText(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    "${dayRecords.size} c/u",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    items(dayRecords.sortedByDescending { it.recordedAt }, key = { it.id }) { record ->
                        val swipeState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) pendingDelete = record
                                false
                            }
                        )
                        SwipeToDismissBox(
                            state = swipeState,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                Box(
                                    Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.errorContainer).padding(24.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Eliminar registro",
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        ) {
                            RecordCard(
                                record = record,
                                onEdit = { onEdit(record.id) },
                                onDelete = { pendingDelete = record }
                            )
                        }
                    }
                }
                item {
                    Text(
                        "Toca una tarjeta para editar o desliza a la izquierda para eliminar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    pendingDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            icon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) },
            title = { Text("¿Eliminar este registro?") },
            text = { Text("Se eliminarán las lecturas del ${record.localDate().shortText()} a las ${record.timeText()}. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = { pendingDelete = null; onDelete(record) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun RecordCard(record: HealthRecord, onEdit: () -> Unit, onDelete: () -> Unit) {
    val metrics = MaterialTheme.metricColors
    Card(
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    record.timeText(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Editar registro de las ${record.timeText()}",
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Eliminar registro de las ${record.timeText()}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (LocalDensity.current.fontScale > 1.25f) {
                Column(Modifier.padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBadge("Presión", "${record.systolic}/${record.diastolic}", "mmHg", metrics.pressureBg, metrics.pressureFg, Modifier.fillMaxWidth())
                    MetricBadge("Glucosa", record.glucose.measureText(), "mg/dL", metrics.glucoseBg, metrics.glucoseFg, Modifier.fillMaxWidth())
                    MetricBadge("Oxigenación", "${record.oxygen}%", "SpO₂", metrics.oxygenBg, metrics.oxygenFg, Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                        label = "Oxígeno",
                        value = "${record.oxygen}%",
                        unit = "SpO₂",
                        container = metrics.oxygenBg,
                        foreground = metrics.oxygenFg,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (record.notes.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Notes,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            record.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
