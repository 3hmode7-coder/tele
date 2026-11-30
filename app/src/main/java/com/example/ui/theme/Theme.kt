package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val CyberDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = CyberNavyDark,
    primaryContainer = TelegramBlueDeep,
    onPrimaryContainer = TextPrimaryDark,
    secondary = TelegramBlue,
    onSecondary = Color.White,
    secondaryContainer = CyberCardDark,
    onSecondaryContainer = ElectricCyan,
    tertiary = AmberWarning,
    onTertiary = CyberNavyDark,
    error = CrimsonAlert,
    onError = Color.White,
    background = CyberNavyDark,
    onBackground = TextPrimaryDark,
    surface = CyberSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = CyberCardDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = CyberBorderDark
)

private val CyberLightColorScheme = lightColorScheme(
    primary = TelegramBlueDeep,
    onPrimary = Color.White,
    primaryContainer = CyberCardLight,
    onPrimaryContainer = TextPrimaryLight,
    secondary = TelegramBlue,
    onSecondary = Color.White,
    secondaryContainer = CyberCardLight,
    onSecondaryContainer = TelegramBlueDeep,
    tertiary = AmberWarning,
    onTertiary = TextPrimaryLight,
    error = CrimsonAlert,
    onError = Color.White,
    background = CyberBgLight,
    onBackground = TextPrimaryLight,
    surface = CyberSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = CyberCardLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = CyberBorderLight
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Default to Cyber Shield dark aesthetic
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CyberDarkColorScheme else CyberLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
