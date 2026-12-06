package com.example.game2048.domain.settings

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    val settings: Flow<AppSettings>

    suspend fun setThemeMode(
        themeMode: ThemeMode
    )
}