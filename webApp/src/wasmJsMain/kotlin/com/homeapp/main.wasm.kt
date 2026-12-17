package com.homeapp

/**
 * The JavaScript browser build uses SQL.js and is the supported browser
 * preview. The Wasm build is kept compiling for now, but has no database
 * bootstrap yet.
 */
actual fun startWebApp() {
    renderApp()
}
