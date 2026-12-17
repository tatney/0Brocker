package com.homeapp.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Blue-violet palette shared with the landing screen's Home Services card. */
object ServicesBrand {
    val Primary = Color(0xFF2D2063)
    val Mid = Color(0xFF3B2B85)
    val Accent = Color(0xFF4C36A6)
    val Soft get() = if(com.homeapp.features.settings.AppSettings.dark) Color(0xFF2C263D) else Color(0xFFF0EDFA)
    val Page get() = if(com.homeapp.features.settings.AppSettings.dark) Color(0xFF14111E) else Color(0xFFFAF9FE)
    val Border get() = if(com.homeapp.features.settings.AppSettings.highContrast) { if(com.homeapp.features.settings.AppSettings.dark) Color(0xFFBAB0D4) else Color(0xFF86759E) } else if(com.homeapp.features.settings.AppSettings.dark) Color(0xFF605774) else Color(0xFFDED8EF)
    val Input get() = if(com.homeapp.features.settings.AppSettings.dark) Color(0xFF282234) else Color(0xFFFCFBFF)
    val Muted get() = UiPalette.Muted
    val Ink get() = if(com.homeapp.features.settings.AppSettings.dark) Color(0xFFE5D9FF) else Primary
    val OnPrimary = Color(0xFFDCD5F5)
    val Disabled = Color(0xFFE8E3F2)
    val Gradient = listOf(Primary, Mid, Accent)
}

@Composable
fun ServicesBrandTheme(content: @Composable () -> Unit) {
    HiveBrandTheme {
        MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(
            primary = if(com.homeapp.features.settings.AppSettings.dark) Color(0xFFCCB9FF) else ServicesBrand.Primary, onPrimary = if(com.homeapp.features.settings.AppSettings.dark) ServicesBrand.Primary else Color.White,
            primaryContainer = ServicesBrand.Soft, onPrimaryContainer = ServicesBrand.Ink,
            onSecondary = ServicesBrand.Primary, onSecondaryContainer = ServicesBrand.Primary,
            tertiary = ServicesBrand.Accent, onTertiary = Color.White,
            tertiaryContainer = ServicesBrand.Soft, onTertiaryContainer = ServicesBrand.Primary,
            background = ServicesBrand.Page, onBackground = ServicesBrand.Ink,
            surface = UiPalette.Surface, onSurface = ServicesBrand.Ink,
            surfaceVariant = ServicesBrand.Soft, onSurfaceVariant = ServicesBrand.Muted,
            surfaceTint = ServicesBrand.Primary, outline = ServicesBrand.Muted,
            outlineVariant = ServicesBrand.Border,
            surfaceBright = UiPalette.Surface, surfaceDim = ServicesBrand.Soft,
            surfaceContainerLowest = UiPalette.Surface, surfaceContainerLow = ServicesBrand.Input,
            surfaceContainer = UiPalette.Surface, surfaceContainerHigh = ServicesBrand.Soft,
            surfaceContainerHighest = ServicesBrand.Border,
        ), content = content)
    }
}
