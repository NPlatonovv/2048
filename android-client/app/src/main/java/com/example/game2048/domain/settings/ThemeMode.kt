package com.example.game2048.domain.settings

enum class ThemeMode {

    SYSTEM,
    LIGHT,
    DARK;

    fun resolveDarkTheme(
        systemDarkTheme: Boolean
    ): Boolean {

        return when (this) {
            SYSTEM -> systemDarkTheme
            LIGHT -> false
            DARK -> true
        }
    }

    companion object {

        fun fromStoredValue(
            value: String?
        ): ThemeMode {

            return entries.firstOrNull {
                it.name == value
            } ?: SYSTEM
        }
    }
}