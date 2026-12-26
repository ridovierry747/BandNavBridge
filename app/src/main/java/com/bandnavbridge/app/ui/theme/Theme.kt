package com.bandnavbridge.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DD0D4),
    onPrimary = Color(0xFF003739),
    primaryContainer = Color(0xFF004F52),
    onPrimaryContainer = Color(0xFFB2F0F2),
    secondary = Color(0xFF81C784),
    onSecondary = Color(0xFF0B3D12),
    secondaryContainer = Color(0xFF1E5225),
    onSecondaryContainer = Color(0xFFC8E6C9),
    tertiary = Color(0xFFFFB74D),
    background = Color(0xFF0F1416),
    onBackground = Color(0xFFE1E8EA),
    surface = Color(0xFF0F1416),
    onSurface = Color(0xFFE1E8EA),
    surfaceVariant = Color(0xFF1C2528),
    onSurfaceVariant = Color(0xFFAAB8BD),
    outline = Color(0xFF39484D),
    error = Color(0xFFFF6B6B),
    errorContainer = Color(0xFF4D1A1A),
    onErrorContainer = Color(0xFFFFD6D6)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF006A6D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCF2F3),
    onPrimaryContainer = Color(0xFF002021),
    secondary = Color(0xFF2E7D32),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7F2D9),
    onSecondaryContainer = Color(0xFF0B3D12),
    tertiary = Color(0xFFEF6C00),
    background = Color(0xFFF4F7F8),
    onBackground = Color(0xFF161D1F),
    surface = Color(0xFFF4F7F8),
    onSurface = Color(0xFF161D1F),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF526368),
    outline = Color(0xFFCFDADE),
    error = Color(0xFFC62828),
    errorContainer = Color(0xFFFFE5E5),
    onErrorContainer = Color(0xFF690005)
)

@Composable
fun BandNavBridgeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
