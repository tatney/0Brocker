package com.homeapp.data.database

import app.cash.sqldelight.db.SqlDriver
import kotlin.concurrent.Volatile
import com.homeapp.db.HomeAppDatabase

/**
 * Initializes the SQLDelight [HomeAppDatabase] once using the platform driver,
 * and seeds sample data when the database is empty.
 *
 * Call [initialize] from each platform entry point before `App()`:
 * - **Android**: in `MainActivity.onCreate()` (after `setAndroidContext`)
 * - **Desktop/JVM**: in `main()` before `Window()`
 * - **iOS**: in `MainViewController` before `App()`
 * - **Web**: in `main()` after the browser SQLite driver is ready, passing the
 *   already-open [SqlDriver] so the async WASM bootstrap can finish first.
 */
object DatabaseProvider {

    @Volatile
    private var _database: HomeAppDatabase? = null
    val database: HomeAppDatabase
        get() = requireNotNull(_database) {
            "DatabaseProvider.initialize() has not been called. " +
                "Call it from the platform entry point before App()."
        }

    fun initialize(driver: SqlDriver = createPlatformDriver()) {
        if (_database != null) return
        val db = HomeAppDatabase(driver)
        if (db.homeAppDatabaseQueries.userCount().executeAsOne() == 0L && db.homeAppDatabaseQueries.settingByKey("seeded").executeAsOneOrNull() != "true") {
            SeedData.seed(db)
        }
        db.homeAppDatabaseQueries.saveSetting("seeded","true")
        SeedData.ensureTestAccount(db)
        SeedData.ensureRoleTestAccounts(db)
        _database = db
    }
}
