package com.homeapp.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private fun lightColors() = lightColorScheme(
    primary = kPrimaryRed,
    onPrimary = kSurface,
    primaryContainer = kPrimaryRedLight,
    onPrimaryContainer = kPrimaryRed,
    secondary = HiveBrand.Gold,
    onSecondary = HiveBrand.Plum,
    secondaryContainer = HiveBrand.Cream,
    onSecondaryContainer = HiveBrand.Plum,
    tertiary = kAccentPurple,
    onTertiary = kSurface,
    tertiaryContainer = kPurpleLight,
    onTertiaryContainer = kAccentPurple,
    error = kStatusDanger,
    onError = kSurface,
    errorContainer = kStatusDangerLight,
    onErrorContainer = kStatusDanger,
    background = kBackground,
    onBackground = kTextPrimary,
    surface = kSurface,
    onSurface = kTextPrimary,
    surfaceVariant = kSurfaceSunken,
    surfaceTint = kPrimaryRed,
    surfaceBright = kSurface,
    surfaceDim = kSurfaceSunken,
    surfaceContainerLowest = kSurface,
    surfaceContainerLow = kSurfaceRaised,
    surfaceContainer = kSurfaceCard,
    surfaceContainerHigh = kSurfaceSunken,
    surfaceContainerHighest = kDivider,
    onSurfaceVariant = kTextSecondary,
    outline = kTextSecondary,
    outlineVariant = kDivider,
)

private val DarkColors = darkColorScheme(
    primary = HiveBrand.Gold,
    onPrimary = HiveBrand.Plum,
    primaryContainer = kPrimaryRedLight.copy(alpha = 0.2f),
    onPrimaryContainer = kPrimaryRedLight,
    secondary = HiveBrand.Cream,
    onSecondary = HiveBrand.Plum,
    secondaryContainer = HiveBrand.Plum,
    onSecondaryContainer = HiveBrand.Cream,
    tertiary = kAccentPurple,
    tertiaryContainer = kPurpleLight.copy(alpha = 0.2f),
    onTertiaryContainer = kPurpleLight,
    background = kDarkBackground,
    onBackground = kSurface,
    surface = kDarkSurface,
    onSurface = kSurface,
    surfaceVariant = kDarkSurfaceVariant,
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFB9BEC8),
    outline = androidx.compose.ui.graphics.Color(0xFF8D94A2),
    outlineVariant = kDarkSurfaceVariant,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HomeAppTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else lightColors(),
        typography = appTypography(),
        shapes = AppShapes,
        content = content,
    )
}
