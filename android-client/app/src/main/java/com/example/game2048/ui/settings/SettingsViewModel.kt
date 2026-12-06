package com.example.game2048.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game2048.domain.settings.SettingsRepository
import com.example.game2048.domain.settings.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(SettingsUiState())

    val uiState = _uiState.asStateFlow()

    private var observationJob: Job? = null

    init {
        observeSettings()
    }

    private fun observeSettings() {

        observationJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                loadError = null
            )
        }

        observationJob = viewModelScope.launch {

            try {
                repository.settings.collect { settings ->

                    _uiState.update {
                        it.copy(
                            themeMode = settings.themeMode,
                            isLoading = false,
                            loadError = null
                        )
                    }
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError =
                            "Unable to load settings."
                    )
                }
            }
        }
    }

    fun setThemeMode(
        themeMode: ThemeMode
    ) {

        val state = _uiState.value

        if (
            !state.canChangeTheme ||
            state.themeMode == themeMode
        ) {
            return
        }

        _uiState.update {
            it.copy(
                isSaving = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {

            try {
                repository.setThemeMode(
                    themeMode
                )

                _uiState.update {
                    it.copy(
                        themeMode = themeMode,
                        isSaving = false
                    )
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage =
                            "Unable to save settings."
                    )
                }
            }
        }
    }

    fun retryLoading() {

        if (_uiState.value.loadError == null) {
            return
        }

        observeSettings()
    }

    fun dismissError() {

        _uiState.update {
            it.copy(
                errorMessage = null
            )
        }
    }
}