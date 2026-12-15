package com.homeapp.core.theme

import androidx.compose.runtime.Composable

enum class AppSection { BRAND, PROPERTY, SERVICES, PAYMENTS }

/** Property/services use their section theme; account and payment workflows use Hive branding. */
@Composable
fun SectionTheme(section: AppSection, content: @Composable () -> Unit) {
    when (section) {
        AppSection.PROPERTY, AppSection.SERVICES -> ServicesBrandTheme(content)
        else -> HiveBrandTheme(content)
    }
}
