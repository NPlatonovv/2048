package com.example.game2048.domain.settings

import org.junit.Assert.*
import org.junit.Test

class ThemeModeTest {

    @Test
    fun shouldUseSystemLightTheme() {

        assertFalse(
            ThemeMode.SYSTEM.resolveDarkTheme(
                systemDarkTheme = false
            )
        )
    }

    @Test
    fun shouldUseSystemDarkTheme() {

        assertTrue(
            ThemeMode.SYSTEM.resolveDarkTheme(
                systemDarkTheme = true
            )
        )
    }

    @Test
    fun shouldUseLightThemeRegardlessOfSystem() {

        assertFalse(
            ThemeMode.LIGHT.resolveDarkTheme(
                systemDarkTheme = false
            )
        )

        assertFalse(
            ThemeMode.LIGHT.resolveDarkTheme(
                systemDarkTheme = true
            )
        )
    }

    @Test
    fun shouldUseDarkThemeRegardlessOfSystem() {

        assertTrue(
            ThemeMode.DARK.resolveDarkTheme(
                systemDarkTheme = false
            )
        )

        assertTrue(
            ThemeMode.DARK.resolveDarkTheme(
                systemDarkTheme = true
            )
        )
    }

    @Test
    fun shouldRestoreEveryThemeMode() {

        ThemeMode.entries.forEach { mode ->

            assertEquals(
                mode,
                ThemeMode.fromStoredValue(
                    mode.name
                )
            )
        }
    }

    @Test
    fun shouldUseSystemThemeForMissingValue() {

        assertEquals(
            ThemeMode.SYSTEM,
            ThemeMode.fromStoredValue(null)
        )
    }

    @Test
    fun shouldUseSystemThemeForUnknownValue() {

        assertEquals(
            ThemeMode.SYSTEM,
            ThemeMode.fromStoredValue("UNKNOWN")
        )
    }

    @Test
    fun shouldUseSystemThemeByDefault() {

        assertEquals(
            ThemeMode.SYSTEM,
            AppSettings().themeMode
        )
    }
}