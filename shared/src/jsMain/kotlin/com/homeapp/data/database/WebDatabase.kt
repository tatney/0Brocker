package com.homeapp.data.database

import com.homeapp.db.HomeAppDatabase
import kotlin.js.Promise

/**
 * Boots the browser database. The SQL.js runtime and its WASM binary are
 * loaded by `sqljs/sql-wasm.js` from `index.html`, then this opens an
 * in-memory database, creates the SQLDelight schema, and seeds the app.
 *
 * The returned promise completes after [DatabaseProvider] is ready and the
 * common `App()` composable can safely be rendered.
 */
fun initializeWebDatabase(): Promise<Unit> =
    initSqlJs(js("({ locateFile: function(file) { return 'sqljs/' + file; } })")).then { sql ->
        val sqlJs = sql.asDynamic()
        val driver = SqlJsDriver(js("(sqlJs) => new sqlJs.Database()")(sqlJs))
        HomeAppDatabase.Schema.create(driver)
        DatabaseProvider.initialize(driver)
    }
