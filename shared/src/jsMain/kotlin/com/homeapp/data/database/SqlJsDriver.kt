package com.homeapp.data.database

import app.cash.sqldelight.Query
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import kotlin.js.Promise
import org.khronos.webgl.Uint8Array

/**
 * Loads the SQL.js runtime from the script tag in `index.html`.
 *
 * The global is provided by `sql-wasm.js`; its WASM binary is served from
 * `sqljs/sql-wasm.wasm` by the same static host as the web app.
 */
external fun initSqlJs(config: dynamic): Promise<Any>

/**
 * Synchronous SQLDelight driver backed by SQL.js.
 *
 * SQLDelight itself is compiled with synchronous query APIs. SQL.js keeps the
 * database in memory and exposes synchronous prepared statements, which makes
 * it a good fit for the existing common code. The database starts empty on
 * each page load; the browser entry point creates the schema and seeds it.
 */
class SqlJsDriver(private val db: dynamic) : SqlDriver {

    private var activeTransaction: SqlJsTransaction? = null
    private val listeners = mutableMapOf<String, MutableSet<Query.Listener>>()

    override fun <R> executeQuery(
        identifier: Int?,
        sql: String,
        mapper: (SqlCursor) -> QueryResult<R>,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<R> {
        val statement = db.prepare(sql)
        try {
            if (parameters > 0) {
                val prepared = SqlJsPreparedStatement(parameters)
                binders?.invoke(prepared)
                statement.bind(prepared.values)
            }
            return mapper(SqlJsCursor(statement))
        } finally {
            statement.free()
        }
    }

    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> {
        val statement = db.prepare(sql)
        try {
            if (parameters > 0) {
                val prepared = SqlJsPreparedStatement(parameters)
                binders?.invoke(prepared)
                statement.bind(prepared.values)
            }
            statement.step()
            val changed = db.getRowsModified() as? Number
            return QueryResult.Value(changed?.toLong() ?: 0L)
        } finally {
            statement.free()
        }
    }

    override fun newTransaction(): QueryResult<Transacter.Transaction> {
        val enclosing = activeTransaction
        if (enclosing == null) {
            db.run("BEGIN")
        }
        val transaction = SqlJsTransaction(enclosing)
        activeTransaction = transaction
        return QueryResult.Value(transaction)
    }

    override fun currentTransaction(): Transacter.Transaction? = activeTransaction

    override fun addListener(vararg queryKeys: String, listener: Query.Listener) {
        queryKeys.forEach { key ->
            listeners.getOrPut(key) { mutableSetOf() }.add(listener)
        }
    }

    override fun removeListener(vararg queryKeys: String, listener: Query.Listener) {
        queryKeys.forEach { key ->
            listeners[key]?.remove(listener)
            if (listeners[key].isNullOrEmpty()) listeners.remove(key)
        }
    }

    override fun notifyListeners(vararg queryKeys: String) {
        val changed = mutableSetOf<Query.Listener>()
        queryKeys.forEach { key -> listeners[key]?.let { changed.addAll(it) } }
        changed.forEach { it.queryResultsChanged() }
    }

    override fun close() {
        db.close()
    }

    private inner class SqlJsTransaction(
        override val enclosingTransaction: Transacter.Transaction?,
    ) : Transacter.Transaction() {
        override fun endTransaction(successful: Boolean): QueryResult<Unit> {
            if (enclosingTransaction == null) {
                if (successful) db.run("COMMIT") else db.run("ROLLBACK")
            }
            activeTransaction = enclosingTransaction as? SqlJsTransaction
            return QueryResult.Unit
        }
    }
}

private class SqlJsPreparedStatement(size: Int) : SqlPreparedStatement {
    val values: Array<Any?> = Array(size) { null }

    override fun bindBytes(index: Int, bytes: ByteArray?) {
        if (bytes == null) {
            values[index] = null
            return
        }
        values[index] = Uint8Array(bytes.toTypedArray())
    }

    override fun bindLong(index: Int, long: Long?) {
        // Kotlin/JS Long is boxed and is not a JS number. SQL.js binds JS
        // numbers directly, so convert before handing the value over.
        values[index] = long?.toDouble()
    }

    override fun bindDouble(index: Int, double: Double?) {
        values[index] = double
    }

    override fun bindString(index: Int, string: String?) {
        values[index] = string
    }

    override fun bindBoolean(index: Int, boolean: Boolean?) {
        values[index] = boolean
    }
}

private class SqlJsCursor(private val statement: dynamic) : SqlCursor {
    override fun next(): QueryResult<Boolean> = QueryResult.Value(statement.step() as Boolean)

    override fun getString(index: Int): String? {
        val value = value(index) ?: return null
        return value.toString()
    }

    override fun getLong(index: Int): Long? = when (val value = value(index)) {
        null -> null
        is Number -> value.toLong()
        else -> value.toString().toLongOrNull()
    }

    override fun getBytes(index: Int): ByteArray? {
        val value = value(index) as? Uint8Array ?: return null
        val array = value.asDynamic()
        return ByteArray(value.length) { (array[it] as Number).toByte() }
    }

    override fun getDouble(index: Int): Double? = when (val value = value(index)) {
        null -> null
        is Number -> value.toDouble()
        else -> value.toString().toDoubleOrNull()
    }

    override fun getBoolean(index: Int): Boolean? = when (val value = value(index)) {
        null -> null
        is Boolean -> value
        is Number -> value.toInt() != 0
        else -> value.toString().toIntOrNull()?.let { it != 0 }
    }

    private fun value(index: Int): dynamic {
        val values = js("(statement) => statement.get()")(statement)
        return values[index]
    }
}
