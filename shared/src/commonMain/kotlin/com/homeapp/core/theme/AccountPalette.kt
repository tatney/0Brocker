package com.homeapp.core.theme
import androidx.compose.ui.graphics.Color
import com.homeapp.features.settings.AppSettings
/** Warm, quiet surfaces; Hive plum and gold remain action/brand accents. */
object AccountPalette {
 val Page get()=if(AppSettings.dark) Color(0xFF171518) else Color(0xFFF3F0EB)
 val Surface get()=if(AppSettings.dark) Color(0xFF242125) else Color(0xFFFFFEFC)
 val Row get()=if(AppSettings.dark) Color(0xFF302C31) else Color(0xFFEEEAE4)
 val Input get()=if(AppSettings.dark) Color(0xFF2B272C) else Color(0xFFFAF8F5)
 val Border get()=if(AppSettings.highContrast) {if(AppSettings.dark) Color(0xFFBDB5BE) else Color(0xFF81766F)} else if(AppSettings.dark) Color(0xFF5B535D) else Color(0xFFD9D4CC)
 val Muted get()=if(AppSettings.dark) Color(0xFFD2CBD3) else Color(0xFF6E675F)
}
