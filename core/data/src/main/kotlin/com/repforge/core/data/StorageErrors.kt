package com.repforge.core.data

import android.database.SQLException
import androidx.sqlite.SQLiteException
import java.io.IOException

/** Wraps database write errors as [IOException] so feature modules do not depend on SQLite types. */
internal suspend inline fun <T> saveToDisk(block: suspend () -> T): T = try {
    block()
} catch (error: SQLiteException) {
    throw IOException(error.message ?: "Storage write failed", error)
} catch (error: SQLException) {
    throw IOException(error.message ?: "Storage write failed", error)
}
