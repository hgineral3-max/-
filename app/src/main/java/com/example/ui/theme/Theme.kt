package com.example.ui.theme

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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class TasbihExtendedColors(
    val accentPrimary: Color,      // Deep greenish-black in light mode, warm sand-ivory in dark mode
    val accentTurquoise: Color,    // Crisp turquoise accent in both themes
    val warmSandContainer: Color,  // Soft light brown surface accent
    val pausedAmber: Color,
    val cardBorder: Color,
    val ringTrack: Color,
    val onAccentPrimary: Color,
    val isDark: Boolean
)

val LocalTasbihColors = staticCompositionLocalOf {
    TasbihExtendedColors(
        accentPrimary = ForestBlackGreen,
        accentTurquoise = TurquoisePrimary,
        warmSandContainer = SoftSandSurface,
        pausedAmber = AmberPaused,
        cardBorder = SandBorder,
        ringTrack = SoftSandDeep,
        onAccentPrimary = PureWhite,
        isDark = false
    )
}

private val TasbihLightScheme = lightColorScheme(
    primary = ForestBlackGreen,
    onPrimary = PureWhite,
    primaryContainer = SoftSandSurface,
    onPrimaryContainer = ForestBlackGreen,
    secondary = TurquoisePrimary,
    onSecondary = PureWhite,
    secondaryContainer = TurquoiseSoftContainer,
    onSecondaryContainer = ForestBlackGreen,
    tertiary = TurquoiseLuminous,
    onTertiary = ForestBlackGreen,
    background = WarmWhiteBg,
    onBackground = ForestBlackGreen,
    surface = WarmCreamCard,
    onSurface = ForestBlackGreen,
    surfaceVariant = SoftSandSurface,
    onSurfaceVariant = LightBrownMuted,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFFAF6F0),
    surfaceContainer = WarmCreamCard,
    surfaceContainerHigh = SoftSandSurface,
    surfaceContainerHighest = SoftSandDeep,
    outline = SandBorder,
    outlineVariant = Color(0xFFE7DDD0),
    error = AlertRed,
    onError = PureWhite
)

private val TasbihDarkScheme = darkColorScheme(
    primary = TurquoiseBright,
    onPrimary = DeepGreenBlackBg,
    primaryContainer = DeepForestElevated,
    onPrimaryContainer = WarmCreamText,
    secondary = WarmSandAccent,
    onSecondary = DeepGreenBlackBg,
    secondaryContainer = TurquoiseDarkContainer,
    onSecondaryContainer = WarmCreamText,
    tertiary = TurquoiseLuminous,
    onTertiary = DeepGreenBlackBg,
    background = DeepGreenBlackBg,
    onBackground = WarmCreamText,
    surface = DeepForestCard,
    onSurface = WarmCreamText,
    surfaceVariant = DeepForestElevated,
    onSurfaceVariant = WarmSandMuted,
    surfaceContainerLowest = DeepGreenBlackBg,
    surfaceContainerLow = Color(0xFF101C16),
    surfaceContainer = DeepForestCard,
    surfaceContainerHigh = DeepForestElevated,
    surfaceContainerHighest = Color(0xFF233B30),
    outline = DeepForestBorder,
    outlineVariant = Color(0xFF1B2E25),
    error = Color(0xFFEF4444),
    onError = PureWhite
)

val TasbihShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TasbihNoorTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TasbihDarkScheme else TasbihLightScheme
    val extended = if (darkTheme) {
        TasbihExtendedColors(
            accentPrimary = WarmSandAccent,
            accentTurquoise = TurquoiseBright,
            warmSandContainer = DeepForestElevated,
            pausedAmber = AmberPausedBright,
            cardBorder = DeepForestBorder,
            ringTrack = Color(0xFF20362C),
            onAccentPrimary = DeepGreenBlackBg,
            isDark = true
        )
    } else {
        TasbihExtendedColors(
            accentPrimary = ForestBlackGreen,
            accentTurquoise = TurquoisePrimary,
            warmSandContainer = SoftSandSurface,
            pausedAmber = AmberPaused,
            cardBorder = SandBorder,
            ringTrack = SoftSandDeep,
            onAccentPrimary = PureWhite,
            isDark = false
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalTasbihColors provides extended
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TasbihTypography,
            shapes = TasbihShapes,
            content = content
        )
    }
}
