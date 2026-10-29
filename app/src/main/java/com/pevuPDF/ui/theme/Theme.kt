package com.pevuPDF.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Red = Color(0xFFE5252A)
val Ink = Color(0xFF202124)
val Mist = Color(0xFFF5F6F8)

private val LightColors = lightColorScheme(
    primary = Red, onPrimary = Color.White,
    primaryContainer = Color(0xFFFFEDEC), onPrimaryContainer = Color(0xFF651015),
    secondary = Ink, onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEDEC), onSecondaryContainer = Color(0xFF651015),
    background = Color.White, onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceVariant = Mist, onSurfaceVariant = Color(0xFF5F6368),
    surfaceContainer = Mist, surfaceContainerHigh = Color(0xFFEDEFF2),
    outlineVariant = Color(0xFFE5E5E7),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF6B66), onPrimary = Color(0xFF410002),
    primaryContainer = Color(0xFF7A1613), onPrimaryContainer = Color(0xFFFFDAD7),
    secondary = Color(0xFFE8EAED), onSecondary = Ink,
    secondaryContainer = Color(0xFF442326), onSecondaryContainer = Color(0xFFFFDAD7),
    background = Color(0xFF141517), onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF141517), onSurface = Color(0xFFE8EAED),
    surfaceVariant = Ink, onSurfaceVariant = Color(0xFFBDC1C6),
    surfaceContainer = Ink, surfaceContainerHigh = Color(0xFF2B2C30),
    outlineVariant = Color(0xFF3C4043),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

/** [mode]: 0 sistem, 1 açık, 2 koyu */
@Composable
fun isDark(mode: Int): Boolean = when (mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }

@Composable
fun PevuTheme(mode: Int, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isDark(mode)) DarkColors else LightColors,
        shapes = AppShapes,
        content = content,
    )
}
