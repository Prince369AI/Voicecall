package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Custom premium dark color scheme
private val DarkColorScheme = darkColorScheme(
    primary = DeepPurple,
    onPrimary = TextPrimary,
    primaryContainer = DeepPurpleDark,
    onPrimaryContainer = TextPrimary,
    secondary = AccentTeal,
    onSecondary = CosmicBackground,
    background = CosmicBackground,
    onBackground = TextPrimary,
    surface = CosmicSurface,
    onSurface = TextPrimary,
    surfaceVariant = CosmicCard,
    onSurfaceVariant = TextSecondary,
    outline = BorderColor,
    error = AccentRed
)

// Fallback light scheme (VoiceCall is highly optimized for deep dark, keeping it responsive)
private val LightColorScheme = lightColorScheme(
    primary = DeepPurple,
    background = TextPrimary,
    surface = TextPrimary,
    onBackground = CosmicBackground,
    onSurface = CosmicBackground
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark-first caller experience
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
