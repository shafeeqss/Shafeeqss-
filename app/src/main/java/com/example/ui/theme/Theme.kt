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
import com.example.data.preferences.AppThemeMode

@Immutable
data class ShieldSemanticColors(
    val safe: Color,
    val safeContainer: Color,
    val caution: Color,
    val cautionContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val accentCyan: Color,
    val cardBorder: Color,
    val heroOverlayStart: Color,
    val heroOverlayEnd: Color
)

val LocalShieldColors = staticCompositionLocalOf {
    ShieldSemanticColors(
        safe = SafeEmeraldDark,
        safeContainer = SafeEmeraldBgDark,
        caution = CautionAmberDark,
        cautionContainer = CautionAmberBgDark,
        danger = DangerCrimsonDark,
        dangerContainer = DangerCrimsonBgDark,
        accentCyan = CyanSecondary,
        cardBorder = ObsidianOutline,
        heroOverlayStart = ObsidianBackground.copy(alpha = 0.92f),
        heroOverlayEnd = ObsidianBackground.copy(alpha = 0.40f)
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = CyanSecondary,
    onSecondary = CyanOnSecondary,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanOnContainer,
    tertiary = CautionAmberDark,
    background = ObsidianBackground,
    onBackground = SlateOnDark,
    surface = ObsidianSurface,
    onSurface = SlateOnDark,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = SlateMutedOnDark,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceContainerHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = DangerCrimsonDark,
    errorContainer = DangerCrimsonBgDark,
    onErrorContainer = Color(0xFFFFD9DE)
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldLightPrimary,
    onPrimary = EmeraldLightOnPrimary,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = EmeraldLightOnContainer,
    secondary = CyanLightSecondary,
    onSecondary = CyanLightOnSecondary,
    secondaryContainer = CyanLightContainer,
    onSecondaryContainer = CyanLightOnContainer,
    tertiary = CautionAmberLight,
    background = DaylightBackground,
    onBackground = InkOnLight,
    surface = DaylightSurface,
    onSurface = InkOnLight,
    surfaceVariant = DaylightSurfaceVariant,
    onSurfaceVariant = InkMutedOnLight,
    surfaceContainer = DaylightSurfaceContainer,
    surfaceContainerHigh = DaylightSurfaceContainerHigh,
    outline = DaylightOutline,
    outlineVariant = DaylightOutlineVariant,
    error = DangerCrimsonLight,
    errorContainer = DangerCrimsonBgLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val ShieldShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OtpShieldTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val semanticColors = if (isDark) {
        ShieldSemanticColors(
            safe = SafeEmeraldDark,
            safeContainer = SafeEmeraldBgDark,
            caution = CautionAmberDark,
            cautionContainer = CautionAmberBgDark,
            danger = DangerCrimsonDark,
            dangerContainer = DangerCrimsonBgDark,
            accentCyan = CyanSecondary,
            cardBorder = ObsidianOutline,
            heroOverlayStart = ObsidianBackground.copy(alpha = 0.94f),
            heroOverlayEnd = ObsidianBackground.copy(alpha = 0.32f)
        )
    } else {
        ShieldSemanticColors(
            safe = SafeEmeraldLight,
            safeContainer = SafeEmeraldBgLight,
            caution = CautionAmberLight,
            cautionContainer = CautionAmberBgLight,
            danger = DangerCrimsonLight,
            dangerContainer = DangerCrimsonBgLight,
            accentCyan = CyanLightSecondary,
            cardBorder = DaylightOutline,
            heroOverlayStart = Color(0xFF0A141E).copy(alpha = 0.90f),
            heroOverlayEnd = Color(0xFF0A141E).copy(alpha = 0.45f)
        )
    }

    CompositionLocalProvider(LocalShieldColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ShieldShapes,
            content = content
        )
    }
}
