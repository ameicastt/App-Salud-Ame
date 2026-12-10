package com.example.misalud.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.misalud.ui.theme.metricColors
import com.example.misalud.viewmodel.RecordViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: RecordViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val metrics = MaterialTheme.metricColors
    val dateTime = Instant.ofEpochMilli(state.recordedAt).atZone(ZoneId.systemDefault())
    var discard by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val exit = { if (!state.isSaving) { if (state.hasChanges) discard = true else onBack() } }

    BackHandler { exit() }
    LaunchedEffect(state.isSaved) { if (state.isSaved) onSaved() }
    LaunchedEffect(state.isDeleted) { if (state.isDeleted) onDeleted() }

    if (discard) {
        AlertDialog(
            onDismissRequest = { discard = false },
            title = { Text("¿Descartar los cambios?") },
            text = { Text("Los cambios de esta lectura todavía no se han guardado.") },
            confirmButton = { TextButton(onClick = { discard = false; onBack() }) { Text("Descartar") } },
            dismissButton = { TextButton(onClick = { discard = false }) { Text("Seguir editando") } }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) },
            title = { Text("¿Eliminar este registro?") },
            text = { Text("Se eliminarán las lecturas de este registro de forma permanente.") },
            confirmButton = {
                TextButton(
                    onClick = { confirmDelete = false; viewModel.delete() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.id == 0L) "Nueva lectura" else "Editar lectura") },
                navigationIcon = {
                    IconButton(onClick = exit, enabled = !state.isSaving) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())

            Text(
                "Ingresa manualmente tus mediciones del día.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Tarjeta 1: Fecha y hora lado a lado
            FormSectionCard(title = "Fecha y hora") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    viewModel.updateRecordedAt(
                                        dateTime.withDayOfMonth(1).withYear(y).withMonth(m + 1).withDayOfMonth(d)
                                            .toInstant().toEpochMilli()
                                    )
                                },
                                dateTime.year, dateTime.monthValue - 1, dateTime.dayOfMonth
                            ).show()
                        },
                        enabled = !state.isLoading && !state.isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(dateTime.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-MX"))))
                    }
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    viewModel.updateRecordedAt(
                                        dateTime.withHour(h).withMinute(m).withSecond(0).withNano(0)
                                            .toInstant().toEpochMilli()
                                    )
                                },
                                dateTime.hour, dateTime.minute, true
                            ).show()
                        },
                        enabled = !state.isLoading && !state.isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.9f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Schedule, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(dateTime.format(DateTimeFormatter.ofPattern("HH:mm")))
                    }
                }
            }

            // Tarjeta 2: Presión arterial lado a lado
            FormSectionCard(
                title = "Presión arterial",
                icon = {
                    Icon(
                        Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = metrics.pressureAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    MeasurementField(
                        value = state.systolic,
                        onChange = viewModel::updateSystolic,
                        label = "Sistólica",
                        unit = "mmHg",
                        error = state.fieldErrors["systolic"],
                        enabled = !state.isLoading && !state.isSaving,
                        modifier = Modifier.weight(1f)
                    )
                    MeasurementField(
                        value = state.diastolic,
                        onChange = viewModel::updateDiastolic,
                        label = "Diastólica",
                        unit = "mmHg",
                        error = state.fieldErrors["diastolic"],
                        enabled = !state.isLoading && !state.isSaving,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Tarjeta 3: Glucosa y oxigenación
            FormSectionCard(title = "Glucosa y oxigenación") {
                MeasurementField(
                    value = state.glucose,
                    onChange = viewModel::updateGlucose,
                    label = "Glucosa en sangre",
                    unit = "mg/dL",
                    error = state.fieldErrors["glucose"],
                    enabled = !state.isLoading && !state.isSaving,
                    decimal = true,
                    leadingIcon = {
                        Icon(
                            Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = metrics.glucoseAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
                MeasurementField(
                    value = state.oxygen,
                    onChange = viewModel::updateOxygen,
                    label = "Oxigenación (SpO₂)",
                    unit = "%",
                    error = state.fieldErrors["oxygen"],
                    enabled = !state.isLoading && !state.isSaving,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Air,
                            contentDescription = null,
                            tint = metrics.oxygenAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
            }

            // Tarjeta 4: Nota opcional
            FormSectionCard(title = "Observaciones") {
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = viewModel::updateNotes,
                    label = { Text("Nota (opcional)") },
                    placeholder = { Text("Ej. En ayunas o después de caminar") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    enabled = !state.isLoading && !state.isSaving,
                    isError = state.fieldErrors.containsKey("notes"),
                    supportingText = { Text(state.fieldErrors["notes"] ?: "${state.notes.length}/500 caracteres") }
                )
            }

            state.error?.let { error ->
                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                if (state.id != 0L && state.systolic.isEmpty()) {
                    TextButton(onClick = viewModel::retry) { Text("Reintentar carga") }
                }
            }

            Button(
                onClick = { focus.clearFocus(); viewModel.save() },
                enabled = !state.isLoading && !state.isSaving && !state.isSaved && !state.isDeleted,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("Guardando…")
                } else {
                    Text(if (state.id == 0L) "Guardar lectura" else "Guardar cambios")
                }
            }

            if (state.id != 0L) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    enabled = !state.isLoading && !state.isSaving && !state.isDeleted,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Eliminar registro")
                }
            }

            Text(
                "Los tres tipos de medición son obligatorios.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    icon: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                icon?.invoke()
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

@Composable
private fun MeasurementField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    unit: String,
    error: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    decimal: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        suffix = { Text(unit) },
        leadingIcon = leadingIcon,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        isError = error != null,
        enabled = enabled,
        supportingText = error?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = ImeAction.Next
        )
    )
}
