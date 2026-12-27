package com.repforge.core.data

import androidx.room3.PooledConnection
import androidx.room3.executeSQL
import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import com.repforge.core.database.LoggedSetRow
import com.repforge.core.database.UserDatabase
import com.repforge.core.model.Settings
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val FORMAT = "repforge-backup"

private const val VERSION = 3

/** Files from here on can be read; what a version added since is optional in the format. */
private const val OLDEST_VERSION = 1

private val HeaderJson = Json { ignoreUnknownKeys = true }

/** Many years of daily logging fit well inside this; anything larger is not read into memory. */
internal const val MAX_BACKUP_BYTES = 64 * 1024 * 1024

/** Every table of the database, children before the rows they point at. */
private val TABLES = listOf(
    "live_session",
    "food_day",
    "meal_entry",
    "food_custom",
    "food_target",
    "body_measure",
    "workout_set",
    "workout_exercise",
    "workout",
    "plan_exercise",
    "plan_day",
    "exercise_muscle",
    "exercise",
    "gym_plate",
    "gym_dumbbell",
    "gym",
)

private const val CSV_HEADER = "date,workout,exercise,set,type,weight_kg,reps,reps_left,note"

/** A spreadsheet runs a cell that starts with one of these as a formula. */
private const val FORMULA_STARTS = "=+-@\t\r"

internal class OfflineBackupRepository(
    private val database: UserDatabase,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : BackupRepository {
    private val dao = database.backupDao()

    override suspend fun export(output: OutputStream) {
        val current = settings.settings.first()
        val data = database.withReadTransaction { read(current) }
        val file = BackupFile(FORMAT, VERSION, clock.instant().toString(), data)
        write(output, Json.encodeToString(file))
    }

    override suspend fun exportCsv(output: OutputStream) {
        var liftId: String? = null
        var number = 0
        val rows = dao.loggedSets().map {
            number = if (it.liftId == liftId) number + 1 else 1
            liftId = it.liftId
            it.toCsv(number)
        }
        write(output, (listOf(CSV_HEADER) + rows).joinToString(separator = "") { "$it\r\n" })
    }

    override suspend fun restore(input: InputStream): RestoreResult {
        val text = withContext(Dispatchers.IO) { readText(input) } ?: return RestoreResult.Unreadable
        val data = try {
            val header = HeaderJson.decodeFromString<BackupHeader>(text)
            if (header.format != FORMAT) return RestoreResult.Unreadable
            if (header.version > VERSION) return RestoreResult.TooNew
            if (header.version < OLDEST_VERSION) return RestoreResult.Unreadable
            Json.decodeFromString<BackupFile>(text).data.also { it.validate() }
        } catch (e: IllegalArgumentException) {
            // Covers damaged JSON as well as content that fails a check.
            return RestoreResult.Unreadable
        }
        val restored = data.settings.toModel()
        database.withWriteTransaction {
            deleteRows()
            insert(data)
        }
        // A backup from an older version lacks the lifts added since.
        database.addCatalogue(clock.millis())
        settings.update { restored }
        return RestoreResult.Restored(data.workouts.count { it.endedAt != null && it.deletedAt == null })
    }

    override suspend fun deleteEverything() {
        database.withWriteTransaction {
            deleteRows()
            starterRows(clock.millis()).forEach { row ->
                usePrepared(row.sql) {
                    row.bind(it)
                    it.step()
                }
            }
        }
        database.addCatalogue(clock.millis())
        settings.update { Settings() }
    }

    private suspend fun PooledConnection.deleteRows() {
        TABLES.forEach { executeSQL("DELETE FROM $it") }
    }

    private suspend fun read(current: Settings) = BackupData(
        exercises = dao.exercises().map { it.toBackup() },
        muscles = dao.muscles().map { it.toBackup() },
        gyms = dao.gyms().map { it.toBackup() },
        plates = dao.plates().map { it.toBackup() },
        dumbbells = dao.dumbbells().map { it.toBackup() },
        planDays = dao.planDays().map { it.toBackup() },
        planExercises = dao.planExercises().map { it.toBackup() },
        workouts = dao.workouts().map { it.toBackup() },
        lifts = dao.lifts().map { it.toBackup() },
        sets = dao.sets().map { it.toBackup() },
        bodyMeasures = dao.bodyMeasures().map { it.toBackup() },
        ownFoods = dao.ownFoods().map { it.toBackup() },
        mealEntries = dao.mealEntries().map { it.toBackup() },
        targets = dao.targets().map { it.toBackup() },
        foodDays = dao.foodDays().map { it.toBackup() },
        settings = current.toBackup(),
    )

    private suspend fun insert(data: BackupData) {
        dao.insertExercises(data.exercises.map { it.toRow() })
        dao.insertMuscles(data.muscles.map { it.toRow() })
        dao.insertGyms(data.gyms.map { it.toRow() })
        dao.insertPlates(data.plates.map { it.toRow() })
        dao.insertDumbbells(data.dumbbells.map { it.toRow() })
        dao.insertPlanDays(data.planDays.map { it.toRow() })
        dao.insertPlanExercises(data.planExercises.map { it.toRow() })
        dao.insertWorkouts(data.workouts.map { it.toRow() })
        dao.insertLifts(data.lifts.map { it.toRow() })
        dao.insertSets(data.sets.map { it.toRow() })
        dao.insertBodyMeasures(data.bodyMeasures.map { it.toRow() })
        dao.insertOwnFoods(data.ownFoods.map { it.toRow() })
        dao.insertMealEntries(data.mealEntries.map { it.toRow() })
        dao.insertTargets(data.targets.map { it.toRow() })
        dao.insertFoodDays(data.foodDays.map { it.toRow() })
    }

    private suspend fun write(output: OutputStream, text: String) {
        withContext(Dispatchers.IO) {
            output.write(text.toByteArray())
            output.flush()
        }
    }

    /** Null if the file cannot be read or is larger than any real backup. */
    private fun readText(input: InputStream): String? {
        val bytes = ByteArrayOutputStream()
        val chunk = ByteArray(DEFAULT_BUFFER_SIZE)
        try {
            while (true) {
                val count = input.read(chunk)
                if (count < 0) return bytes.toString(Charsets.UTF_8.name())
                if (bytes.size() + count > MAX_BACKUP_BYTES) return null
                bytes.write(chunk, 0, count)
            }
        } catch (_: IOException) {
            return null
        }
    }

    private fun LoggedSetRow.toCsv(number: Int): String {
        val date = Instant.ofEpochMilli(startedAt).atOffset(ZoneOffset.ofTotalSeconds(utcOffsetSeconds)).toLocalDate()
        val kilograms = BigDecimal.valueOf(grams.toLong(), 3).stripTrailingZeros().toPlainString()
        return listOf(
            date.toString(),
            textCell(workout),
            textCell(exercise),
            number.toString(),
            type,
            kilograms,
            reps.toString(),
            repsLeft?.toString().orEmpty(),
            textCell(note),
        ).joinToString(",")
    }

    private fun textCell(text: String): String {
        val safe = if (text.isNotEmpty() && text.first() in FORMULA_STARTS) "'$text" else text
        return if (safe.any { it in ",\"\r\n" }) "\"${safe.replace("\"", "\"\"")}\"" else safe
    }
}
