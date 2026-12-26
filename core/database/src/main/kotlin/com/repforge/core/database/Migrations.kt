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

/**
 * Ranges for reps left and rest, food targets without carbs or fat, a calorie band, and a notification that stays
 * away. An old target keeps the band that new ones start with.
 */
internal val From2To3 = Migration(2, 3) { connection ->
    for (table in listOf("plan_exercise", "workout_exercise")) {
        connection.execSQL("ALTER TABLE $table ADD COLUMN target_reps_left_max INTEGER")
        connection.execSQL("ALTER TABLE $table ADD COLUMN rest_min_seconds INTEGER")
    }
    connection.execSQL("ALTER TABLE live_session ADD COLUMN notice_dismissed INTEGER NOT NULL DEFAULT 0")
    // SQLite cannot drop NOT NULL from a column.
    connection.execSQL(
        """
        CREATE TABLE food_target_new (
            id TEXT NOT NULL PRIMARY KEY,
            valid_from TEXT NOT NULL,
            kcal INTEGER NOT NULL,
            protein INTEGER NOT NULL,
            carbs INTEGER,
            fat INTEGER,
            band_percent INTEGER NOT NULL,
            updated_at INTEGER NOT NULL,
            deleted_at INTEGER
        )
        """.trimIndent(),
    )
    connection.execSQL(
        "INSERT INTO food_target_new " +
            "SELECT id, valid_from, kcal, protein, carbs, fat, 5, updated_at, deleted_at FROM food_target",
    )
    connection.execSQL("DROP TABLE food_target")
    connection.execSQL("ALTER TABLE food_target_new RENAME TO food_target")
    connection.execSQL("CREATE UNIQUE INDEX index_food_target_valid_from ON food_target (valid_from)")
}
