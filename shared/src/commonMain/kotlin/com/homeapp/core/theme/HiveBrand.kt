package com.homeapp.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Hive's welcome-screen palette, shared across the app. */
object HiveBrand {
 val Plum=Color(0xFF380642)
 val Gold=Color(0xFFFFC526)
 val Cream=Color(0xFFFFECA6)
 val Page get()=if(com.homeapp.features.settings.AppSettings.dark) Color(0xFF14101B) else Color(0xFFFBF8FC)
 val Soft get()=if(com.homeapp.features.settings.AppSettings.dark) Color(0xFF302538) else Color(0xFFF3EAF5)
 val Border get()=if(com.homeapp.features.settings.AppSettings.highContrast) { if(com.homeapp.features.settings.AppSettings.dark) Color(0xFFBDAFC8) else Color(0xFF8A7894) } else if(com.homeapp.features.settings.AppSettings.dark) Color(0xFF66586E) else Color(0xFFE7DDEB)
 val Input get()=if(com.homeapp.features.settings.AppSettings.dark) Color(0xFF292232) else Color(0xFFFCFAFD)
 val Muted get()=UiPalette.Muted
 val OnPlum=Color(0xFFDAC5DF)
 val Disabled=Color(0xFFE9E1EC)
}

@Composable
fun HiveBrandTheme(content: @Composable () -> Unit) {
    val scheme = if(com.homeapp.features.settings.AppSettings.dark) {
        androidx.compose.material3.darkColorScheme(
            primary=Color(0xFFE2B7EE),onPrimary=HiveBrand.Plum,
            primaryContainer=HiveBrand.Soft,onPrimaryContainer=UiPalette.Text,
            secondary=HiveBrand.Gold,onSecondary=HiveBrand.Plum,
            secondaryContainer=Color(0xFF51410B),onSecondaryContainer=HiveBrand.Cream,
            tertiary=Color(0xFFD4B7EA),onTertiary=HiveBrand.Plum,
            background=HiveBrand.Page,onBackground=UiPalette.Text,
            surface=UiPalette.Surface,onSurface=UiPalette.Text,
            surfaceVariant=HiveBrand.Soft,onSurfaceVariant=UiPalette.Muted,
            outline=UiPalette.Muted,outlineVariant=HiveBrand.Border,
        )
    } else {
        MaterialTheme.colorScheme.copy(
            primary=HiveBrand.Plum,onPrimary=Color.White,
            primaryContainer=HiveBrand.Soft,onPrimaryContainer=HiveBrand.Plum,
            secondary=HiveBrand.Gold,onSecondary=HiveBrand.Plum,
            secondaryContainer=HiveBrand.Cream,onSecondaryContainer=HiveBrand.Plum,
            tertiary=HiveBrand.Plum,onTertiary=Color.White,
            tertiaryContainer=HiveBrand.Soft,onTertiaryContainer=HiveBrand.Plum,
            background=HiveBrand.Page,onBackground=HiveBrand.Plum,
            surface=Color.White,onSurface=HiveBrand.Plum,
            surfaceVariant=HiveBrand.Soft,onSurfaceVariant=HiveBrand.Muted,
            surfaceTint=HiveBrand.Plum,outline=HiveBrand.Muted,outlineVariant=HiveBrand.Border,
        )
    }
    // One stable content call preserves navigation and form state during theme changes.
    MaterialTheme(colorScheme=scheme,content=content)
}
