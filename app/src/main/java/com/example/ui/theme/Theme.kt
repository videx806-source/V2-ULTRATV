package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val VidexColorScheme = darkColorScheme(
    primary = Accent,
    onPrimary = BgDark,
    secondary = RedLive,
    onSecondary = TextPrimary,
    tertiary = GroupMusica,
    background = BgDark,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = TextSecondary
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VidexColorScheme,
        typography = Typography,
        content = content
    )
}
