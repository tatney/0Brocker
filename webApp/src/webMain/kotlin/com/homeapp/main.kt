package com.homeapp

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

fun main() {
    startWebApp()
}

/** Starts the browser build after platform-specific database bootstrapping. */
expect fun startWebApp()

@OptIn(ExperimentalComposeUiApi::class)
fun renderApp() {
    ComposeViewport {
        App()
    }
}
