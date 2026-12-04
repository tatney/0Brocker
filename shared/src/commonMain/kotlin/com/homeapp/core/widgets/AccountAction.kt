package com.homeapp.core.widgets

import androidx.compose.runtime.staticCompositionLocalOf

/** The navigation host supplies the sign-in prompt; browsing never creates a session. */
val LocalAccountAction = staticCompositionLocalOf<(String, () -> Unit) -> Unit> {
    { _, _ -> error("Account actions require the application navigation host") }
}
