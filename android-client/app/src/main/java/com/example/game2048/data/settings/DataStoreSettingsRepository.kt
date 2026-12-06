package com.example.game2048.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.game2048.domain.settings.AppSettings
import com.example.game2048.domain.settings.SettingsRepository
import com.example.game2048.domain.settings.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>
) : SettingsRepository {

    private companion object {

        val THEME_MODE =
            stringPreferencesKey("theme_mode")
    }

    override val settings: Flow<AppSettings> =
        dataStore.data
            .map { preferences ->

                AppSettings(
                    themeMode = ThemeMode.fromStoredValue(
                        preferences[THEME_MODE]
                    )
                )
            }
            .distinctUntilChanged()

    override suspend fun setThemeMode(
        themeMode: ThemeMode
    ) {

        dataStore.edit { preferences ->

            preferences[THEME_MODE] =
                themeMode.name
        }
    }
}