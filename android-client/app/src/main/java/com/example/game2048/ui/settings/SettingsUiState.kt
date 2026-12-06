package com.example.game2048.ui.settings

import com.example.game2048.domain.settings.ThemeMode

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val loadError: String? = null,
    val errorMessage: String? = null
) {

    val canChangeTheme: Boolean
        get() =
            !isLoading &&
                    !isSaving &&
                    loadError == null
}