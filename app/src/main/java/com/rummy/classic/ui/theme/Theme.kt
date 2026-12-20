package com.rummy.classic.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val TableGreen = Color(0xFF0F4C3A)
val TableFeltDark = Color(0xFF082D22)
val GoldAccent = Color(0xFFD4AF37)
val CreamCard = Color(0xFFFFFDF7)
val AlertRed = Color(0xFFD32F2F)

private val RummyColorScheme = darkColorScheme(
    primary = GoldAccent,
    onPrimary = Color(0xFF1A1A1A),
    secondary = Color(0xFF26A69A),
    background = TableFeltDark,
    surface = TableGreen,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun IndianClassicRummyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RummyColorScheme,
        content = content
    )
}
