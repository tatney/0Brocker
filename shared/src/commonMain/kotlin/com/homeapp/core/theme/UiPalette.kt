package com.homeapp.core.theme

import androidx.compose.ui.graphics.Color
import com.homeapp.features.settings.AppSettings

object UiPalette {
    val Surface: Color get() = if(AppSettings.dark) Color(0xFF211C2B) else Color.White
    val Text: Color get() = if(AppSettings.dark) Color(0xFFF3EDF7) else HiveBrand.Plum
    val Muted: Color get() = if(AppSettings.dark) Color(0xFFD0C6DA) else if(AppSettings.highContrast) Color(0xFF514258) else Color(0xFF74647A)
}
