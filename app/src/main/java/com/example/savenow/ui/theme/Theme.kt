package com.example.savenow.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Fallback for Android < 12: neutral greys with a single muted green accent.
private val LightColors = lightColorScheme(
    primary = Color(0xFF1B6C4F),
    onPrimary = Color.White,
    surface = Color(0xFFFAFAF9),
    onSurface = Color(0xFF151517),
    onSurfaceVariant = Color(0xFF6B6B70),
    outlineVariant = Color(0xFFE4E4E7),
    surfaceVariant = Color(0xFFEDEDEF),
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    error = Color(0xFFC62828),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8BD7B3),
    onPrimary = Color(0xFF00382A),
    surface = Color(0xFF0E0E10),
    onSurface = Color(0xFFEDEDEF),
    onSurfaceVariant = Color(0xFF9A9AA1),
    outlineVariant = Color(0xFF26262A),
    surfaceVariant = Color(0xFF232327),
    surfaceContainerHigh = Color(0xFF1C1C1F),
    surfaceContainerHighest = Color(0xFF222226),
    error = Color(0xFFFF8A80),
)

/**
 * Flattens the low container roles onto the plain surface: the minimal look relies on whitespace
 * and hairlines instead of tinted cards. The high roles stay, so dialogs still lift off the page.
 * Material You still provides the accent ([ColorScheme.primary]).
 */
private fun ColorScheme.flattened() = copy(
    background = surface,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceTint = Color.Transparent,
)

@Composable
fun SaveNowTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors.flattened(), typography = SaveNowTypography, content = content)
}
