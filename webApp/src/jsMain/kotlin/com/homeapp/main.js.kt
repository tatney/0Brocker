package com.homeapp

import com.homeapp.data.cloud.CloudRuntime
import com.homeapp.data.database.initializeWebDatabase

/**
 * Public, non-secret Supabase values for the hosted 0Brocker test project.
 * Override them by setting `window.HOMEAPP_SUPABASE_URL` and
 * `window.HOMEAPP_SUPABASE_ANON_KEY` before the app script runs.
 */
private const val DEFAULT_SUPABASE_URL = "https://snvplaeaoxmuimtpxxpn.supabase.co"
private const val DEFAULT_SUPABASE_ANON_KEY = "sb_publishable_nhI33Mk5Z8DJ5mj1WXoO5Q_c5_7dX39"

actual fun startWebApp() {
    configureCloud()
    initializeWebDatabase().then(
        {
            // Remove the loading spinner before Compose takes over the body.
            js("document.body.innerHTML = ''")
            renderApp()
        },
        { error -> showError(error) },
    )
}

private fun configureCloud() {
    if (offlinePreviewRequested()) {
        CloudRuntime.configure("", "", preview = true)
        return
    }
    val url = (js("typeof window.HOMEAPP_SUPABASE_URL === 'string' ? window.HOMEAPP_SUPABASE_URL : null") as? String)
        ?.takeIf { it.isNotBlank() }
        ?: DEFAULT_SUPABASE_URL
    val key = (js("typeof window.HOMEAPP_SUPABASE_ANON_KEY === 'string' ? window.HOMEAPP_SUPABASE_ANON_KEY : null") as? String)
        ?.takeIf { it.isNotBlank() }
        ?: DEFAULT_SUPABASE_ANON_KEY
    CloudRuntime.configure(url, key)
    CloudRuntime.loadSession = {
        js("window.localStorage.getItem('homeapp.session')") as? String
    }
    CloudRuntime.saveSession = { session ->
        if (session == null) {
            js("window.localStorage.removeItem('homeapp.session')")
        } else {
            js("(value) => window.localStorage.setItem('homeapp.session', value)")(session)
        }
    }
}

private fun offlinePreviewRequested(): Boolean =
    js("window.location.search.indexOf('offline=1') >= 0") as Boolean

private fun showError(error: Throwable) {
    val stack = error.asDynamic().stack as? String
    val message = buildString {
        append(error.message ?: error.toString())
        if (!stack.isNullOrBlank()) append("\n\n").append(stack)
    }
    js("(message) => { document.body.textContent = message; }")(message)
}
