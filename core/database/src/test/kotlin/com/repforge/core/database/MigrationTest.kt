package com.repforge.core.database

import android.database.sqlite.SQLiteDatabase
import androidx.room3.RoomDatabase
import java.io.File
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

private const val NAME = "migration.db"

/** Room checks every table against its entities after a migration, so opening the file is half of the test. */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private var database: UserDatabase? = null

    @After
    fun close() {
        database?.close()
    }

    /** Builds the file as that version of the app did, from the schema it exported. */
    private fun createVersion(version: Int, fill: SQLiteDatabase.() -> Unit) {
        val file = File("schemas/${UserDatabase::class.java.name}/$version.json")
        val schema = JSONObject(file.readText()).getJSONObject("database")
        val path = context.getDatabasePath(NAME)
        checkNotNull(path.parentFile).mkdirs()
        SQLiteDatabase.openOrCreateDatabase(path, null).use { old ->
            val entities = schema.getJSONArray("entities")
            for (index in 0 until entities.length()) {
                val entity = entities.getJSONObject(index)
                val table = entity.getString("tableName")
                old.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (position in 0 until indices.length()) {
                    val sql = indices.getJSONObject(position).getString("createSql")
                    old.execSQL(sql.replace("\${TABLE_NAME}", table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (index in 0 until setup.length()) old.execSQL(setup.getString(index))
            old.version = version
            old.fill()
        }
    }

    private fun open(): UserDatabase =
        createUserDatabase(context, object : RoomDatabase.Callback() {}, NAME).also { database = it }

    private fun SQLiteDatabase.addWorkout(id: String, endedAt: Long?) {
        execSQL(
            "INSERT INTO workout VALUES (?, NULL, 'Push', 1000, ?, 3600, 'heavy', 80000, 2000, NULL)",
            arrayOf<Any?>(id, endedAt),
        )
        execSQL(
            "INSERT INTO workout_exercise VALUES (?, ?, 'bench', 0, 3, 4, 6, 2, 150, 'slow', NULL, 2000, NULL)",
            arrayOf<Any?>("lift-$id", id),
        )
        execSQL(
            "INSERT INTO workout_set VALUES (?, ?, 0, 'Working', 62500, 5, 2, 1500, 2000, NULL)",
            arrayOf<Any?>("set-$id", "lift-$id"),
        )
    }

    @Test
    fun version1KeepsItsWorkoutsAndFood() = runTest {
        createVersion(1) {
            execSQL("INSERT INTO exercise VALUES ('bench', 'Bench press', 'Barbell', 150, '', 0, 1000, NULL)")
            addWorkout("done", endedAt = 5000)
            addWorkout("running", endedAt = null)
            execSQL("INSERT INTO food_target VALUES ('t', '2026-01-05', 2600, 160, 300, 80, 1000, NULL)")
        }

        val migrated = open()
        val dao = migrated.workoutDao()

        val done = WorkoutRow("done", null, "Push", 1000, 5000, 3600, "heavy", 80_000, null, 2000, null)
        assertEquals(listOf(done), dao.history())
        assertEquals(done.copy(id = "running", endedAt = null), dao.active())
        val set = WorkoutSetRow(
            id = "set-done",
            workoutExerciseId = "lift-done",
            position = 0,
            type = "Working",
            grams = 62_500,
            reps = 5,
            repsLeft = 2,
            suggestedGrams = null,
            suggestedReps = null,
            startedAt = null,
            completedAt = 1500,
            updatedAt = 2000,
            deletedAt = null,
        )
        assertEquals(listOf(set), dao.historySets())
        assertEquals(2600, migrated.foodDao().targets().single().kcal)
        assertNull(migrated.liveSessionDao().session())
    }

    @Test
    fun version1CanStoreWhatIsNew() = runTest {
        createVersion(1) {
            execSQL("INSERT INTO exercise VALUES ('bench', 'Bench press', 'Barbell', 150, '', 0, 1000, NULL)")
            addWorkout("running", endedAt = null)
        }
        val migrated = open()
        val dao = migrated.workoutDao()
        val set = checkNotNull(dao.setIncludingDeleted("set-running"))
            .copy(suggestedGrams = 60_000, suggestedReps = 6, startedAt = 1400)
        val session = LiveSessionRow(
            workoutId = "running",
            phase = "Resting",
            liftId = "lift-running",
            setType = "Working",
            grams = 62_500,
            reps = 5,
            plates = "20000,1250",
            setStartedAt = null,
            restEndsAt = 9000,
            restTotalMillis = 7500,
            restHasRung = false,
        )

        dao.upsertSet(set)
        migrated.liveSessionDao().upsert(session)
        migrated.foodDao().upsertDay(FoodDayRow("2026-01-05", 3000, null))
        dao.finish("running", "light", "Deload", 6000)

        assertEquals(set, dao.setIncludingDeleted("set-running"))
        assertEquals(session, migrated.liveSessionDao().session())
        assertEquals(listOf("2026-01-05"), migrated.foodDao().completeDays())
        assertEquals("Deload", dao.history().single().condition)
    }

    @Test
    fun version2KeepsItsPlanTargetAndRunningWorkout() = runTest {
        createVersion(2) {
            execSQL("INSERT INTO exercise VALUES ('bench', 'Bench press', 'Barbell', 150, '', 0, 1000, NULL)")
            execSQL("INSERT INTO plan_day VALUES ('push', 'Push', 5, 0, 1000, NULL)")
            execSQL("INSERT INTO plan_exercise VALUES ('p', 'push', 'bench', 0, 4, 4, 6, 2, 150, 1000, NULL)")
            execSQL("INSERT INTO food_target VALUES ('t', '2026-01-05', 2600, 160, 300, 80, 1000, NULL)")
            execSQL(
                "INSERT INTO live_session VALUES " +
                    "(1, 'w', 'Resting', 'l', 'Working', NULL, NULL, NULL, NULL, 9000, 7500, 0)",
            )
        }

        val migrated = open()

        val planned = PlanExerciseRow("p", "push", "bench", 0, 4, 4, 6, 2, null, 150, null, 1000, null)
        assertEquals(listOf(planned), migrated.planDao().exercises())
        val target = FoodTargetRow("t", "2026-01-05", 2600, 160, 300, 80, 5, 1000, null)
        assertEquals(listOf(target), migrated.foodDao().targets())
        val session = checkNotNull(migrated.liveSessionDao().session())
        assertEquals(9000L, session.restEndsAt)
        assertFalse(session.noticeDismissed)

        val proteinOnly = target.copy(id = "u", validFrom = "2026-02-01", carbs = null, fat = null, bandPercent = 10)
        migrated.foodDao().upsertTarget(proteinOnly)
        assertEquals(listOf(target, proteinOnly), migrated.foodDao().targets())
    }
}
