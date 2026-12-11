package com.immodi.noteit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    primaryContainer = AccentSoft,
    onPrimaryContainer = AccentStrong,
    secondary = Accent,
    onSecondary = OnAccent,
    secondaryContainer = AccentSoft,
    onSecondaryContainer = AccentStrong,
    tertiary = Gold,
    onTertiary = OnAccent,
    tertiaryContainer = GoldSoft,
    onTertiaryContainer = Gold,
    background = Paper,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = AccentSoft,
    onSurfaceVariant = AccentStrong,
    surfaceTint = Accent,
    outline = BorderStrong,
    outlineVariant = Border,
    error = Danger,
    onError = OnAccent,
    errorContainer = DangerSoft,
    onErrorContainer = Danger,
)

private val DarkColors = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkPaper,
    primaryContainer = DarkAccentSoft,
    onPrimaryContainer = DarkAccentStrong,
    secondary = DarkAccent,
    onSecondary = DarkPaper,
    secondaryContainer = DarkAccentSoft,
    onSecondaryContainer = DarkAccentStrong,
    tertiary = DarkGold,
    onTertiary = DarkPaper,
    tertiaryContainer = DarkGoldSoft,
    onTertiaryContainer = DarkGold,
    background = DarkPaper,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkAccentSoft,
    onSurfaceVariant = DarkAccentStrong,
    surfaceTint = DarkAccent,
    outline = DarkBorderStrong,
    outlineVariant = DarkBorder,
    error = DarkDanger,
    onError = DarkPaper,
    errorContainer = DarkDangerSoft,
    onErrorContainer = DarkDanger,
)

val NoteitShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun NoteitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = NoteitTypography,
        shapes = NoteitShapes,
        content = content,
    )
}
