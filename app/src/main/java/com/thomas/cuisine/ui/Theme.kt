package com.thomas.cuisine.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import java.util.Locale

private val Light = lightColorScheme(
    primary = Color(0xFF2F4F3E),
    onPrimary = Color.White,
    secondary = Color(0xFF8A7F6A),
    tertiary = Color(0xFFB07A4F),
    background = Color(0xFFFAFAF8),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF0F0EC),
    onBackground = Color(0xFF1C1C1A),
    onSurface = Color(0xFF1C1C1A)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9CC3AB),
    onPrimary = Color(0xFF10261A),
    secondary = Color(0xFFC9BFA8),
    tertiary = Color(0xFFE0A877),
    background = Color(0xFF131412),
    surface = Color(0xFF1B1C1A),
    surfaceVariant = Color(0xFF262725),
    onBackground = Color(0xFFE6E6E1),
    onSurface = Color(0xFFE6E6E1)
)

@Composable
fun CuisineTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}

fun fmt(d: Double): String =
    if (d == Math.floor(d)) d.toLong().toString() else String.format(Locale.US, "%.1f", d)
