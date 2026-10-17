package com.example.savenow.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Monochrome colour tokens, shared with the EasyTotal app so both look like one family. */
@Immutable
data class Palette(
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val text: Color,
    val textMuted: Color,
    val textFaint: Color,
    val border: Color,
    val divider: Color,
    val primary: Color,
    val onPrimary: Color,
    /** Header: one step above the background. */
    val bar: Color,
    /** Dark grey (light theme) / light grey (dark theme) for emphasis without pure black/white. */
    val strong: Color,
    /** The one colour accent: a muted red for problems and destructive actions. */
    val destructive: Color,
)

private fun hex(v: Long) = Color(0xFF000000 or v)

val LightPalette = Palette(
    dark = false,
    bg = hex(0xf4f4f5),
    surface = hex(0xffffff),
    surfaceAlt = hex(0xf2f2f2),
    text = hex(0x000000),
    textMuted = hex(0x666666),
    textFaint = hex(0x7d7d7d),
    border = hex(0xe4e4e7),
    divider = hex(0xeaeaec),
    primary = hex(0x000000),
    onPrimary = hex(0xffffff),
    bar = hex(0xffffff),
    strong = hex(0x2e2e2e),
    destructive = hex(0xc0392b),
)

val DarkPalette = Palette(
    dark = true,
    bg = hex(0x0b0b0b),
    surface = hex(0x18181a),
    surfaceAlt = hex(0x1e1e20),
    text = hex(0xffffff),
    textMuted = hex(0xb5b5b5),
    textFaint = hex(0x858585),
    border = hex(0x2e2e31),
    divider = hex(0x242427),
    primary = hex(0xffffff),
    onPrimary = hex(0x000000),
    bar = hex(0x141414),
    strong = hex(0xd6d6d6),
    destructive = hex(0xf28b82),
)

object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object Radius {
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val pill = 999.dp
}

object TypeScale {
    val title = 22.sp
    val subtitle = 18.sp
    val body = 16.sp
    val label = 14.sp
    val caption = 12.sp
}

val LocalPalette = staticCompositionLocalOf { LightPalette }

@Composable
fun SaveNowTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val c = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(primary = c.primary, onPrimary = c.onPrimary, background = c.bg, surface = c.surface, onSurface = c.text, onBackground = c.text)
    } else {
        lightColorScheme(primary = c.primary, onPrimary = c.onPrimary, background = c.bg, surface = c.surface, onSurface = c.text, onBackground = c.text)
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalPalette provides c, content = content)
    }
}
