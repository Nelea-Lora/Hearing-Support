package com.example.hearingsupport.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = GentlePurpleContainer,
    onPrimary = GentlePurpleDark,
    primaryContainer = GentlePurpleDark,
    onPrimaryContainer = GentlePurpleContainer,
    secondary = GentleBlueContainer,
    onSecondary = GentleBlueDark,
    secondaryContainer = GentleBlueDark,
    onSecondaryContainer = GentleBlueContainer,
    tertiary = MutedAccentContainer,
    onTertiary = GentlePurpleDark,
    tertiaryContainer = MutedAccent,
    onTertiaryContainer = MutedAccentContainer,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextVariant,
    outline = DarkOutline,
    error = AppErrorContainer,
    onError = AppError,
    errorContainer = AppError,
    onErrorContainer = AppErrorContainer
)

private val LightColorScheme = lightColorScheme(
    primary = GentlePurple,
    onPrimary = AppOnColor,
    primaryContainer = GentlePurpleContainer,
    onPrimaryContainer = GentlePurpleDark,
    secondary = GentleBlue,
    onSecondary = AppOnColor,
    secondaryContainer = GentleBlueContainer,
    onSecondaryContainer = GentleBlueDark,
    tertiary = MutedAccent,
    onTertiary = AppOnColor,
    tertiaryContainer = MutedAccentContainer,
    onTertiaryContainer = GentlePurpleDark,
    background = AppBackground,
    onBackground = AppText,
    surface = AppSurface,
    onSurface = AppText,
    surfaceVariant = AppSurfaceVariant,
    onSurfaceVariant = AppTextVariant,
    outline = AppOutline,
    error = AppError,
    onError = AppOnColor,
    errorContainer = AppErrorContainer,
    onErrorContainer = AppError
)

@Composable
fun HearingSupportTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
