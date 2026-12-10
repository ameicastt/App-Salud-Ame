package com.example.misalud.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.misalud.data.HealthRecord
import com.example.misalud.data.HealthRepository
import com.example.misalud.domain.RecordValidation
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecordUiState(
    val id: Long = 0,
    val recordedAt: Long = System.currentTimeMillis(),
    val systolic: String = "",
    val diastolic: String = "",
    val glucose: String = "",
    val oxygen: String = "",
    val notes: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val isDeleted: Boolean = false,
    val hasChanges: Boolean = false,
    val error: String? = null,
    val fieldErrors: Map<String, String> = emptyMap()
)

@HiltViewModel
class RecordViewModel @Inject constructor(
    private val repository: HealthRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {
    private val recordId: Long = savedState["id"] ?: 0L
    private var existingRecordLoaded = recordId == 0L || savedState.get<Boolean>("form_initialized") == true
    private val _uiState = MutableStateFlow(
        RecordUiState(
            id = recordId,
            recordedAt = savedState["recordedAt"] ?: System.currentTimeMillis(),
            systolic = savedState["systolic"] ?: "",
            diastolic = savedState["diastolic"] ?: "",
            glucose = savedState["glucose"] ?: "",
            oxygen = savedState["oxygen"] ?: "",
            notes = savedState["notes"] ?: "",
            isLoading = !existingRecordLoaded
        )
    )
    val uiState = _uiState.asStateFlow()
    private var originalForm = RecordUiState(
        id = recordId,
        recordedAt = savedState["original_recordedAt"] ?: _uiState.value.recordedAt,
        systolic = savedState["original_systolic"] ?: "",
        diastolic = savedState["original_diastolic"] ?: "",
        glucose = savedState["original_glucose"] ?: "",
        oxygen = savedState["original_oxygen"] ?: "",
        notes = savedState["original_notes"] ?: ""
    )

    init {
        if (existingRecordLoaded) {
            _uiState.update { it.copy(hasChanges = differsFromOriginal(it)) }
            persistOriginal()
            persistForm()
        } else loadRecord()
    }

    fun retry() {
        if (!existingRecordLoaded && !_uiState.value.isLoading) loadRecord()
    }

    private fun loadRecord() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val record = repository.getById(recordId)
                if (record == null) {
                    _uiState.update { it.copy(isLoading = false, error = "Este registro ya no existe. Vuelve al historial.") }
                } else {
                    _uiState.value = RecordUiState(
                        id = record.id,
                        recordedAt = record.recordedAt,
                        systolic = record.systolic.toString(),
                        diastolic = record.diastolic.toString(),
                        glucose = record.glucose.toString(),
                        oxygen = record.oxygen.toString(),
                        notes = record.notes
                    )
                    existingRecordLoaded = true
                    originalForm = _uiState.value
                    persistOriginal()
                    persistForm()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, error = "No se pudo cargar el registro. Intenta de nuevo.") }
            }
        }
    }

    fun updateRecordedAt(value: Long) = updateField { copy(recordedAt = value) }
    fun updateSystolic(value: String) = updateField { copy(systolic = value) }
    fun updateDiastolic(value: String) = updateField { copy(diastolic = value) }
    fun updateGlucose(value: String) = updateField { copy(glucose = value) }
    fun updateOxygen(value: String) = updateField { copy(oxygen = value) }
    fun updateNotes(value: String) = updateField { copy(notes = value) }

    private fun updateField(change: RecordUiState.() -> RecordUiState) {
        if (_uiState.value.isSaving || _uiState.value.isLoading || !existingRecordLoaded) return
        _uiState.update { current ->
            val changed = current.change()
            val errors = if (current.fieldErrors.isEmpty()) emptyMap() else
                RecordValidation.validate(changed.systolic, changed.diastolic, changed.glucose, changed.oxygen, changed.notes)
            changed.copy(error = null, fieldErrors = errors, hasChanges = differsFromOriginal(changed))
        }
        persistForm()
    }

    private fun differsFromOriginal(form: RecordUiState): Boolean =
        form.recordedAt != originalForm.recordedAt || form.systolic != originalForm.systolic ||
            form.diastolic != originalForm.diastolic || form.glucose != originalForm.glucose ||
            form.oxygen != originalForm.oxygen || form.notes != originalForm.notes

    private fun persistOriginal() {
        savedState["original_recordedAt"] = originalForm.recordedAt
        savedState["original_systolic"] = originalForm.systolic
        savedState["original_diastolic"] = originalForm.diastolic
        savedState["original_glucose"] = originalForm.glucose
        savedState["original_oxygen"] = originalForm.oxygen
        savedState["original_notes"] = originalForm.notes
    }

    private fun persistForm() {
        val form = _uiState.value
        savedState["form_initialized"] = true
        savedState["recordedAt"] = form.recordedAt
        savedState["systolic"] = form.systolic
        savedState["diastolic"] = form.diastolic
        savedState["glucose"] = form.glucose
        savedState["oxygen"] = form.oxygen
        savedState["notes"] = form.notes
    }

    fun save() {
        val form = _uiState.value
        if (form.isSaving || form.isLoading || form.isSaved || form.isDeleted || !existingRecordLoaded) return
        val errors = RecordValidation.validate(form.systolic, form.diastolic, form.glucose, form.oxygen, form.notes)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors, error = "Revisa los campos marcados antes de guardar.") }
            return
        }
        val record = HealthRecord(
            id = recordId,
            recordedAt = form.recordedAt,
            systolic = form.systolic.trim().toInt(),
            diastolic = form.diastolic.trim().toInt(),
            glucose = requireNotNull(RecordValidation.parseGlucose(form.glucose)),
            oxygen = form.oxygen.trim().toInt(),
            notes = form.notes.trim()
        )
        _uiState.update { it.copy(isSaving = true, error = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            try {
                if (recordId == 0L) {
                    repository.insert(record)
                } else if (repository.update(record) != 1) {
                    _uiState.update { it.copy(isSaving = false, error = "Este registro ya no existe. Vuelve al historial.") }
                    return@launch
                }
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false, error = "No se pudo guardar. Tus datos siguen en el formulario; intenta de nuevo.") }
            }
        }
    }

    fun delete() {
        val form = _uiState.value
        if (recordId == 0L || form.isSaving || form.isLoading || form.isDeleted || !existingRecordLoaded) return
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val existing = repository.getById(recordId)
                if (existing == null || repository.delete(existing) != 1) {
                    _uiState.update { it.copy(isSaving = false, error = "Este registro ya no existe. Vuelve al historial.") }
                    return@launch
                }
                _uiState.update { it.copy(isSaving = false, isDeleted = true) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false, error = "No se pudo eliminar el registro. Intenta de nuevo.") }
            }
        }
    }
}
