package com.homeapp.data.database

import app.cash.sqldelight.db.SqlDriver

/**
 * The JS target uses [SqlJsDriver], which needs an asynchronously-loaded
 * SQL.js runtime. It cannot be created by the synchronous
 * [createPlatformDriver] hook; the browser entry point calls
 * [initializeWebDatabase] instead.
 */
actual fun isDatabaseSupported(): Boolean = true

actual fun createPlatformDriver(): SqlDriver =
    error("JS uses SqlJsDriver through initializeWebDatabase().")
