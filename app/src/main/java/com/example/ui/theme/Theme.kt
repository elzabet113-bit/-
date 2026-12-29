package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.example.data.model.AppThemeMode

private val LightColorScheme = lightColorScheme(
    primary = MedicalBlueLight,
    onPrimary = OnMedicalBlueLight,
    primaryContainer = MedicalBlueContainerLight,
    onPrimaryContainer = OnMedicalBlueContainerLight,
    secondary = TurquoiseLight,
    onSecondary = OnTurquoiseLight,
    secondaryContainer = TurquoiseContainerLight,
    onSecondaryContainer = OnTurquoiseContainerLight,
    tertiary = HeartAccentLight,
    onTertiary = OnHeartAccentLight,
    tertiaryContainer = HeartAccentContainerLight,
    onTertiaryContainer = OnHeartAccentContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = MedicalBlueDark,
    onPrimary = OnMedicalBlueDark,
    primaryContainer = MedicalBlueContainerDark,
    onPrimaryContainer = OnMedicalBlueContainerDark,
    secondary = TurquoiseDark,
    onSecondary = OnTurquoiseDark,
    secondaryContainer = TurquoiseContainerDark,
    onSecondaryContainer = OnTurquoiseContainerDark,
    tertiary = HeartAccentDark,
    onTertiary = OnHeartAccentDark,
    tertiaryContainer = HeartAccentContainerDark,
    onTertiaryContainer = OnHeartAccentContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

@Composable
fun SehatyTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme,
        typography = SehatyTypography,
        shapes = SehatyShapes,
        content = content
    )
}
