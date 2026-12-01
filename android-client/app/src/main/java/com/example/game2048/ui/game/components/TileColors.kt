package com.example.game2048.ui.game.components

import androidx.compose.ui.graphics.Color

internal object TileColors {

    fun background(
        value: Long,
        darkTheme: Boolean
    ): Color {
        return when (value) {
            0L -> if (darkTheme) {
                Color(0xFF606168)
            } else {
                Color(0xFFCDC1B4)
            }

            2L -> Color(0xFFEEE4DA)
            4L -> Color(0xFFEDE0C8)
            8L -> Color(0xFFF2B179)
            16L -> Color(0xFFF59563)
            32L -> Color(0xFFF67C5F)
            64L -> Color(0xFFF65E3B)
            128L -> Color(0xFFEDCF72)
            256L -> Color(0xFFEDCC61)
            512L -> Color(0xFFEDC850)
            1024L -> Color(0xFFEDC53F)
            2048L -> Color(0xFFEDC22E)

            else -> Color(0xFF3C3A32)
        }
    }

    fun foreground(value: Long): Color {
        return when (value) {
            2L, 4L -> Color(0xFF776E65)
            else -> Color(0xFFF9F6F2)
        }
    }

    fun boardBackground(darkTheme: Boolean): Color {
        return if (darkTheme) {
            Color(0xFF45454A)
        } else {
            Color(0xFFBBADA0)
        }
    }
}