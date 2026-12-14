package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnCyanDark,
    primaryContainer = DeepCyan,
    onPrimaryContainer = Color(0xFFAFF4FF),
    secondary = GuardEmerald,
    onSecondary = OnGuardEmerald,
    secondaryContainer = GuardEmeraldContainer,
    onSecondaryContainer = Color(0xFF9BFFCA),
    tertiary = SafetyAmber,
    onTertiary = Color(0xFF281A00),
    tertiaryContainer = SafetyAmberContainer,
    onTertiaryContainer = Color(0xFFFFE08A),
    error = GhostRed,
    onError = OnGhostRed,
    errorContainer = GhostRedContainer,
    onErrorContainer = Color(0xFFFFB3BE),
    background = DeepCanvas,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerHigh = SlateSurfaceElevated,
    outline = SlateOutline
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlueTeal,
    onPrimary = Color.White,
    primaryContainer = PrimaryBlueTealContainer,
    onPrimaryContainer = Color(0xFF002026),
    secondary = Color(0xFF007B43),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFBDF7D4),
    onSecondaryContainer = Color(0xFF002110),
    tertiary = Color(0xFF8C5A00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE09E),
    onTertiaryContainer = Color(0xFF2B1900),
    error = Color(0xFFC51B3B),
    onError = Color.White,
    errorContainer = Color(0xFFFFD9DF),
    onErrorContainer = Color(0xFF40000D),
    background = LightCanvas,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightOutline
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GhostTouchBlockerTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
