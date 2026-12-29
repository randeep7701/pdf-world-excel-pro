package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val A1LightColorScheme = lightColorScheme(
    primary = A1Crimson,
    onPrimary = Color.White,
    primaryContainer = A1CrimsonSoft,
    onPrimaryContainer = A1CrimsonDark,
    secondary = A1WordBlue,
    onSecondary = Color.White,
    secondaryContainer = A1WordBlueSoft,
    onSecondaryContainer = A1WordBlueDark,
    tertiary = A1ExcelGreen,
    onTertiary = Color.White,
    tertiaryContainer = A1ExcelGreenSoft,
    onTertiaryContainer = A1ExcelGreenDark,
    background = StudioBgLight,
    onBackground = StudioInkLight,
    surface = StudioSurfaceLight,
    onSurface = StudioInkLight,
    surfaceVariant = StudioSurfaceVariantLight,
    onSurfaceVariant = StudioMutedLight,
    outline = StudioOutlineLight,
    outlineVariant = Color(0xFFECEDF3),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAFC),
    surfaceContainer = Color(0xFFF3F4F8),
    surfaceContainerHigh = Color(0xFFECEEF4),
    surfaceContainerHighest = Color(0xFFE4E6EE),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
)

private val A1DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF6B63),
    onPrimary = Color(0xFF4C0805),
    primaryContainer = Color(0xFF5A1612),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFF7EB2FF),
    onSecondary = Color(0xFF0A2A5E),
    secondaryContainer = Color(0xFF15376E),
    onSecondaryContainer = Color(0xFFD6E4FF),
    tertiary = Color(0xFF69D294),
    onTertiary = Color(0xFF05391E),
    tertiaryContainer = Color(0xFF0E4F2C),
    onTertiaryContainer = Color(0xFFC2F5D4),
    background = StudioBgDark,
    onBackground = StudioInkDark,
    surface = StudioSurfaceDark,
    onSurface = StudioInkDark,
    surfaceVariant = StudioSurfaceVariantDark,
    onSurfaceVariant = StudioMutedDark,
    outline = StudioOutlineDark,
    outlineVariant = Color(0xFF252A36),
    surfaceContainerLowest = Color(0xFF0B0D12),
    surfaceContainerLow = Color(0xFF14171E),
    surfaceContainer = Color(0xFF1A1E27),
    surfaceContainerHigh = Color(0xFF222733),
    surfaceContainerHighest = Color(0xFF2B303E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

val A1Shapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun A1ProTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) A1DarkColorScheme else A1LightColorScheme,
        typography = A1Typography,
        shapes = A1Shapes,
        content = content,
    )
}
