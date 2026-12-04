package com.homeapp.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class AppSection { BRAND, PROPERTY, SERVICES, PAYMENTS }

/** Retains each storefront's identity while sharing typography and components. */
@Composable
fun SectionTheme(section: AppSection, content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    val accent = when (section) {
        AppSection.BRAND -> base.primary
        AppSection.PROPERTY -> Color(0xFF004E58)
        AppSection.SERVICES -> Color(0xFF651DB0)
        AppSection.PAYMENTS -> Color(0xFF303D80)
    }
    val tint = when (section) {
        AppSection.BRAND -> base.primaryContainer
        AppSection.PROPERTY -> Color(0xFFDCEFF1)
        AppSection.SERVICES -> Color(0xFFEFE7FB)
        AppSection.PAYMENTS -> Color(0xFFE8ECFA)
    }
    MaterialTheme(
        colorScheme = base.copy(primary = accent, onPrimary = Color.White,
            primaryContainer = tint, onPrimaryContainer = accent, surfaceTint = accent,
            secondary = if (section == AppSection.BRAND) base.secondary else accent,
            secondaryContainer = if (section == AppSection.BRAND) base.secondaryContainer else tint,
            onSecondaryContainer = if (section == AppSection.BRAND) base.onSecondaryContainer else accent),
        content = content,
    )
}
