package com.projecthub.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF6A1BDB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEBDDFF),
    onPrimaryContainer = Color(0xFF260068),
    secondary = Color(0xFF1FB655),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7F7E1),
    onSecondaryContainer = Color(0xFF00391A),
    tertiary = Color(0xFF9B30FF),
    background = Color(0xFFF6F2FD),
    onBackground = Color(0xFF1A1C25),
    surface = Color.White,
    onSurface = Color(0xFF1A1C25),
    surfaceVariant = Color(0xFFE6DEF4),
    onSurfaceVariant = Color(0xFF4B4560)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD0B0FF),
    onPrimary = Color(0xFF38006F),
    primaryContainer = Color(0xFF4A1C9E),
    onPrimaryContainer = Color(0xFFEBDDFF),
    secondary = Color(0xFF6BE095),
    onSecondary = Color(0xFF00391A),
    secondaryContainer = Color(0xFF0F5A2C),
    onSecondaryContainer = Color(0xFFD2F8DE),
    tertiary = Color(0xFFE0BFFF),
    background = Color(0xFF130F1F),
    onBackground = Color(0xFFE3E4EE),
    surface = Color(0xFF1E1830),
    onSurface = Color(0xFFE3E4EE),
    surfaceVariant = Color(0xFF3A3050),
    onSurfaceVariant = Color(0xFFCFC5E3)
)

@Composable
fun ProjectHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp)
        ),
        content = content
    )
}
