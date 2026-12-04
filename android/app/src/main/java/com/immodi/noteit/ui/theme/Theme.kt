package com.immodi.noteit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Paper,
    primaryContainer = AccentSoft,
    onPrimaryContainer = AccentStrong,
    secondary = Accent,
    onSecondary = Paper,
    secondaryContainer = AccentSoft,
    onSecondaryContainer = AccentStrong,
    tertiary = Star,
    onTertiary = Paper,
    tertiaryContainer = AccentSoft,
    onTertiaryContainer = Star,
    background = Paper,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = AccentSoft,
    onSurfaceVariant = AccentStrong,
    outline = Border,
    error = Danger,
    errorContainer = DangerSoft,
    onErrorContainer = Danger,
)

private val DarkColors = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkPaper,
    primaryContainer = DarkAccentSoft,
    onPrimaryContainer = DarkAccent,
    secondary = DarkAccent,
    onSecondary = DarkPaper,
    secondaryContainer = DarkAccentSoft,
    onSecondaryContainer = DarkAccent,
    tertiary = Star,
    onTertiary = DarkPaper,
    tertiaryContainer = DarkAccentSoft,
    onTertiaryContainer = Star,
    background = DarkPaper,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkAccentSoft,
    onSurfaceVariant = DarkAccent,
    outline = DarkBorder,
    error = Danger,
    errorContainer = DarkDangerSoft,
    onErrorContainer = Danger,
)

@Composable
fun NoteitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = NoteitTypography,
        content = content,
    )
}
