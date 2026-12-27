package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SafetyColors(
    val safe: Color,
    val safeContainer: Color,
    val caution: Color,
    val cautionContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val borderSubtle: Color,
    val cardElevated: Color,
    val isDark: Boolean,
)

private val LightSafetyColors = SafetyColors(
    safe = SafetyGreen,
    safeContainer = SafetyGreenBgLight,
    caution = CautionAmber,
    cautionContainer = CautionAmberBgLight,
    danger = HazardRed,
    dangerContainer = HazardRedBgLight,
    info = InfoBlue,
    infoContainer = InfoBlueBgLight,
    borderSubtle = Slate200,
    cardElevated = LightSurface,
    isDark = false,
)

private val DarkSafetyColors = SafetyColors(
    safe = SafetyGreenBright,
    safeContainer = SafetyGreenBgDark,
    caution = CautionAmberBright,
    cautionContainer = CautionAmberBgDark,
    danger = HazardRedBright,
    dangerContainer = HazardRedBgDark,
    info = InfoBlueBright,
    infoContainer = InfoBlueBgDark,
    borderSubtle = DarkOutline,
    cardElevated = DarkSurface,
    isDark = true,
)

val LocalSafetyColors = staticCompositionLocalOf { LightSafetyColors }

private val DarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = Slate950,
    primaryContainer = AmberContainerDark,
    onPrimaryContainer = AmberOnContainerDark,
    secondary = Slate400,
    onSecondary = Slate950,
    secondaryContainer = Slate800,
    onSecondaryContainer = Slate100,
    tertiary = HazardRedBright,
    onTertiary = Slate950,
    tertiaryContainer = HazardRedBgDark,
    onTertiaryContainer = Color(0xFFFECACA),
    background = DarkBackground,
    onBackground = Slate100,
    surface = DarkSurface,
    onSurface = Slate100,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Slate400,
    surfaceContainerLowest = Color(0xFF0A0E13),
    surfaceContainerLow = Color(0xFF11161E),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = Color(0xFF1B2330),
    surfaceContainerHighest = Color(0xFF232C3C),
    outline = DarkOutline,
    outlineVariant = Color(0xFF222A38),
    error = HazardRedBright,
    onError = Slate950,
    errorContainer = HazardRedBgDark,
    onErrorContainer = Color(0xFFFECACA),
)

private val LightColorScheme = lightColorScheme(
    primary = AmberDeep,
    onPrimary = Color.White,
    primaryContainer = AmberContainerLight,
    onPrimaryContainer = AmberOnContainerLight,
    secondary = Slate700,
    onSecondary = Color.White,
    secondaryContainer = Slate100,
    onSecondaryContainer = Slate800,
    tertiary = HazardRed,
    onTertiary = Color.White,
    tertiaryContainer = HazardRedBgLight,
    onTertiaryContainer = Color(0xFF7F1D1D),
    background = LightBackground,
    onBackground = Slate900,
    surface = LightSurface,
    onSurface = Slate900,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Slate600,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFC),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = Color(0xFFF1F5F9),
    surfaceContainerHighest = Color(0xFFE7ECF2),
    outline = LightOutline,
    outlineVariant = Slate200,
    error = HazardRed,
    onError = Color.White,
    errorContainer = HazardRedBgLight,
    onErrorContainer = Color(0xFF7F1D1D),
)

val MineQuardShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun MineQuardTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val safetyColors = if (darkTheme) DarkSafetyColors else LightSafetyColors

    CompositionLocalProvider(LocalSafetyColors provides safetyColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MineQuardTypography,
            shapes = MineQuardShapes,
            content = content,
        )
    }
}

object MineQuardThemeExtras {
    val safety: SafetyColors
        @Composable
        get() = LocalSafetyColors.current
}
