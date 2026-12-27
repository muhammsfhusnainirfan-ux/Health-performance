package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.ThemeMode

data class ExtendedColors(
    val onTime: Color,
    val onTimeContainer: Color,
    val delayed: Color,
    val delayedContainer: Color,
    val partial: Color,
    val partialContainer: Color,
    val skipped: Color,
    val skippedContainer: Color,
    val work: Color,
    val health: Color,
    val learning: Color,
    val personal: Color,
    val isDark: Boolean
)

val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(
        onTime = StatusOnTime,
        onTimeContainer = StatusOnTimeContainerLight,
        delayed = StatusDelayed,
        delayedContainer = StatusDelayedContainerLight,
        partial = StatusPartial,
        partialContainer = StatusPartialContainerLight,
        skipped = StatusSkipped,
        skippedContainer = StatusSkippedContainerLight,
        work = CatWork,
        health = CatHealth,
        learning = CatLearning,
        personal = CatPersonal,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = PulseCobalt,
    onPrimary = Color.White,
    primaryContainer = PulseCobaltContainerLight,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = StatusOnTime,
    onSecondary = Color.White,
    secondaryContainer = StatusOnTimeContainerLight,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = StatusPartial,
    onTertiary = Color.White,
    tertiaryContainer = StatusPartialContainerLight,
    onTertiaryContainer = Color(0xFF4C1D95),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = LightSurfaceHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = StatusSkipped,
    onError = Color.White,
    errorContainer = StatusSkippedContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = PulseCobaltBright,
    onPrimary = Color(0xFF0A192F),
    primaryContainer = PulseCobaltContainerDark,
    onPrimaryContainer = Color(0xFFBFDBFE),
    secondary = StatusOnTimeBright,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = StatusOnTimeContainerDark,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = StatusPartialBright,
    onTertiary = Color(0xFF2E1065),
    tertiaryContainer = StatusPartialContainerDark,
    onTertiaryContainer = Color(0xFFDDD6FE),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF070A0F),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = StatusSkippedBright,
    onError = Color(0xFF450A0A),
    errorContainer = StatusSkippedContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

val RoutinePulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RoutinePulseTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDark) {
        ExtendedColors(
            onTime = StatusOnTimeBright,
            onTimeContainer = StatusOnTimeContainerDark,
            delayed = StatusDelayedBright,
            delayedContainer = StatusDelayedContainerDark,
            partial = StatusPartialBright,
            partialContainer = StatusPartialContainerDark,
            skipped = StatusSkippedBright,
            skippedContainer = StatusSkippedContainerDark,
            work = PulseCobaltBright,
            health = StatusOnTimeBright,
            learning = Color(0xFF818CF8),
            personal = Color(0xFFFB923C),
            isDark = true
        )
    } else {
        ExtendedColors(
            onTime = StatusOnTime,
            onTimeContainer = StatusOnTimeContainerLight,
            delayed = StatusDelayed,
            delayedContainer = StatusDelayedContainerLight,
            partial = StatusPartial,
            partialContainer = StatusPartialContainerLight,
            skipped = StatusSkipped,
            skippedContainer = StatusSkippedContainerLight,
            work = CatWork,
            health = CatHealth,
            learning = CatLearning,
            personal = CatPersonal,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RoutinePulseTypography,
            shapes = RoutinePulseShapes,
            content = content
        )
    }
}

object PulseTheme {
    val colors: ExtendedColors
        @Composable get() = LocalExtendedColors.current
}
