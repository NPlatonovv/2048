package com.example.game2048.data.settings

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

internal val Context.settingsDataStore
        by preferencesDataStore(
            name = "app_settings"
        )