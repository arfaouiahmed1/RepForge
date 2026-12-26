package com.repforge.core.database

import androidx.room3.migration.Migration
import androidx.sqlite.execSQL

/**
 * When a set began and what was proposed for it, days with a complete food log, deload and illness, and where the
 * running workout stands. Everything logged before keeps null there, because it was never asked.
 */
internal val From1To2 = Migration(1, 2) { connection ->
    connection.execSQL("ALTER TABLE workout ADD COLUMN condition TEXT")
    connection.execSQL("ALTER TABLE workout_set ADD COLUMN suggested_grams INTEGER")
    connection.execSQL("ALTER TABLE workout_set ADD COLUMN suggested_reps INTEGER")
    connection.execSQL("ALTER TABLE workout_set ADD COLUMN started_at INTEGER")
    connection.execSQL(
        """
        CREATE TABLE food_day (
            date TEXT NOT NULL PRIMARY KEY,
            updated_at INTEGER NOT NULL,
            deleted_at INTEGER
        )
        """.trimIndent(),
    )
    connection.execSQL(
        """
        CREATE TABLE live_session (
            id INTEGER NOT NULL PRIMARY KEY,
            workout_id TEXT NOT NULL,
            phase TEXT NOT NULL,
            lift_id TEXT,
            set_type TEXT NOT NULL,
            grams INTEGER,
            reps INTEGER,
            plates TEXT,
            set_started_at INTEGER,
            rest_ends_at INTEGER,
            rest_total_millis INTEGER,
            rest_has_rung INTEGER NOT NULL
        )
        """.trimIndent(),
    )
}
