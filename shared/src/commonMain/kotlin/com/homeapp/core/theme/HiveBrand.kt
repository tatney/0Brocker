package com.homeapp.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Hive's welcome-screen palette, shared by account and destination flows. */
object HiveBrand {
 val Plum=Color(0xFF380642)
 val Gold=Color(0xFFFFC526)
 val Cream=Color(0xFFFFECA6)
 val Page=Color(0xFFFBF8FC)
 val Soft=Color(0xFFF3EAF5)
 val Border=Color(0xFFE7DDEB)
 val Input=Color(0xFFFCFAFD)
 val Muted=Color(0xFF74647A)
 val OnPlum=Color(0xFFDAC5DF)
 val Disabled=Color(0xFFE9E1EC)
}

@Composable
fun HiveBrandTheme(content:@Composable ()->Unit) {
 MaterialTheme(colorScheme=MaterialTheme.colorScheme.copy(
  primary=HiveBrand.Plum,onPrimary=Color.White,
  primaryContainer=HiveBrand.Soft,onPrimaryContainer=HiveBrand.Plum,
  secondary=HiveBrand.Gold,onSecondary=HiveBrand.Plum,
  secondaryContainer=HiveBrand.Cream,onSecondaryContainer=HiveBrand.Plum,
  background=HiveBrand.Page,onBackground=HiveBrand.Plum,
  surface=Color.White,onSurface=HiveBrand.Plum,
  surfaceVariant=HiveBrand.Soft,onSurfaceVariant=HiveBrand.Muted,
  surfaceTint=HiveBrand.Plum,outline=HiveBrand.Muted,outlineVariant=HiveBrand.Border,
 ),content=content)
}
