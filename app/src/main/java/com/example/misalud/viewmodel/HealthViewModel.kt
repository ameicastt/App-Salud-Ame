package com.example.misalud.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.misalud.data.HealthRecord
import com.example.misalud.data.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HealthUiState(
    val records: List<HealthRecord> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val message: String? = null,
    val isDeleting: Boolean = false
)

@HiltViewModel
class HealthViewModel @Inject constructor(private val repository: HealthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(HealthUiState())
    val uiState = _uiState.asStateFlow()
    private var observation: Job? = null

    init { retry() }

    fun retry() {
        observation?.cancel()
        observation = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                repository.observeAll().collect { records ->
                    _uiState.update { it.copy(records = records, isLoading = false, error = null) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, error = "No se pudieron leer los registros. Intenta de nuevo.") }
            }
        }
    }

    fun delete(record: HealthRecord) {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            try {
                val deleted = repository.delete(record)
                _uiState.update { it.copy(message = if (deleted == 1) "Registro eliminado." else "El registro ya no existe.") }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(message = "No se pudo eliminar. Intenta de nuevo.") }
            } finally {
                _uiState.update { it.copy(isDeleting = false) }
            }
        }
    }

    fun clearMessage() { _uiState.update { it.copy(message = null) } }
}
