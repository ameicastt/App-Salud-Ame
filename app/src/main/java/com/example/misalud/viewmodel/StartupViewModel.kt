package com.example.misalud.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.misalud.data.OnboardingPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StartupUiState(
    val onboardingCompleted: Boolean? = null,
    val isSaving: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class StartupViewModel @Inject constructor(private val preferences: OnboardingPreferences) : ViewModel() {
    private val _uiState = MutableStateFlow(StartupUiState())
    val uiState = _uiState.asStateFlow()
    private var observation: Job? = null

    init { retry() }

    fun retry() {
        observation?.cancel()
        observation = viewModelScope.launch {
            _uiState.update { it.copy(error = null) }
            try {
                preferences.completed.collect { completed ->
                    _uiState.update { it.copy(onboardingCompleted = completed, error = null) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(error = "No se pudo cargar la configuración. Intenta de nuevo.") }
            }
        }
    }

    fun completeOnboarding() {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                preferences.complete()
                _uiState.update { it.copy(onboardingCompleted = true, isSaving = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false, error = "No se pudo guardar la bienvenida. Intenta de nuevo.") }
            }
        }
    }
}
