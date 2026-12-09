package com.homeapp

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.homeapp.db.HomeAppDatabase
import kotlin.test.*

class PropertyTourStorageTest {
 @Test fun addingTourColumnPreservesOldListingsAndSupportsReplacementAndRemoval() {
  val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
  try {
   // A version-9 installation predates the tour column; migration 9 upgrades it.
   driver.execute(null, "CREATE TABLE properties(id INTEGER PRIMARY KEY, title TEXT NOT NULL)", 0)
   driver.execute(null, "INSERT INTO properties VALUES (1, 'Existing house')", 0)
   HomeAppDatabase.Schema.migrate(driver, 9, 10)
   fun tour(): String? = driver.executeQuery(null, "SELECT virtual_tour_url FROM properties WHERE id = 1", { cursor ->
    cursor.next(); app.cash.sqldelight.db.QueryResult.Value(cursor.getString(0))
   }, 0).value
   assertNull(tour())
   driver.execute(null, "UPDATE properties SET virtual_tour_url = 'https://kuula.co/share/first' WHERE id = 1", 0)
   assertEquals("https://kuula.co/share/first", tour())
   driver.execute(null, "UPDATE properties SET virtual_tour_url = 'https://tours.cloudpano.com/second' WHERE id = 1", 0)
   assertEquals("https://tours.cloudpano.com/second", tour())
   driver.execute(null, "UPDATE properties SET virtual_tour_url = NULL WHERE id = 1", 0)
   assertNull(tour())
   assertEquals("Existing house", driver.executeQuery(null, "SELECT title FROM properties WHERE id = 1", { cursor -> cursor.next(); app.cash.sqldelight.db.QueryResult.Value(cursor.getString(0)) }, 0).value)
  } finally { driver.close() }
 }
}
