package com.homeapp.core.theme

import androidx.compose.runtime.Composable

enum class AppSection { BRAND, PROPERTY, SERVICES, PAYMENTS }

/** Property, services, communications and payments share Services blue; Destinations keeps its brand theme. */
@Composable
fun SectionTheme(section: AppSection, content: @Composable () -> Unit) {
    when (section) {
        AppSection.PROPERTY, AppSection.SERVICES, AppSection.PAYMENTS -> ServicesBrandTheme(content)
        else -> HiveBrandTheme(content)
    }
}
