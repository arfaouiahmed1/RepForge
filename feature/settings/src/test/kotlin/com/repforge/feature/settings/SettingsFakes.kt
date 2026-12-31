package com.repforge.feature.settings

import com.repforge.core.data.BackupRepository
import com.repforge.core.data.ExerciseRepository
import com.repforge.core.data.GymRepository
import com.repforge.core.data.RestoreResult
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.food.BarcodeResult
import com.repforge.core.food.ProductLookup
import com.repforge.core.health.HealthLink
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.PlatePair
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.WorkoutSet
import com.repforge.core.sound.GymFeedback
import com.repforge.core.sound.GymSound
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal val START: Instant = Instant.parse("2026-01-05T18:00:00Z")

internal val GYM = Gym(
    bar = Weight.kg(20.0),
    plates = listOf(PlatePair(Weight.kg(20.0), 1), PlatePair(Weight.kg(10.0), 2)),
    dumbbells = listOf(10.0, 12.0).map { Weight.kg(it) },
    stackStep = Weight.kg(5.0),
    stackMax = Weight.kg(100.0),
    stackAddOn = Weight.kg(2.5),
)

internal fun finishedWorkout(id: String) = Workout(
    id = id,
    name = "Push",
    planDayId = null,
    startedAt = START,
    endedAt = START.plusSeconds(1800),
    bodyWeight = null,
    note = "",
    lifts = emptyList(),
)

internal class FakeSettings(initial: Settings = Settings()) : SettingsRepository {
    override val settings = MutableStateFlow(initial)

    override suspend fun update(transform: (Settings) -> Settings) {
        settings.update(transform)
    }
}

internal class FakeGym : GymRepository {
    override val gym = MutableStateFlow(GYM)

    override suspend fun save(gym: Gym) {
        this.gym.value = gym
    }
}

internal class FakeExercises(initial: List<Exercise> = emptyList()) : ExerciseRepository {
    override val exercises = MutableStateFlow(initial)
    val saved = mutableListOf<Exercise>()

    override suspend fun save(exercise: Exercise) {
        saved += exercise
        exercises.update { list -> list.filterNot { it.id == exercise.id } + exercise }
    }

    override suspend fun delete(exerciseId: String) {
        exercises.update { list -> list.filterNot { it.id == exerciseId } }
    }
}

internal class FakeWorkouts : WorkoutRepository {
    override val active = MutableStateFlow<Workout?>(null)
    override val history = MutableStateFlow<List<Workout>>(emptyList())
    val imported = mutableListOf<Workout>()

    override suspend fun start(day: PlanDay): Workout = error("Not used by settings")

    override suspend fun startUnplanned(name: String): Workout = error("Not used by settings")

    override suspend fun addLift(workoutId: String, lift: PlannedExercise): String = error("Not used by settings")

    override suspend fun addPlannedSet(liftId: String) = error("Not used by settings")

    override suspend fun setGoal(liftId: String, reps: IntRange, repsLeft: IntRange) = error("Not used by settings")

    override suspend fun saveSet(liftId: String, set: WorkoutSet) = error("Not used by settings")

    override suspend fun removeSet(setId: String) = error("Not used by settings")

    override suspend fun setLiftNote(liftId: String, note: String) = error("Not used by settings")

    override suspend fun swapExercise(liftId: String, exercise: Exercise) = error("Not used by settings")

    override suspend fun finish(workoutId: String, note: String, condition: WorkoutCondition?) =
        error("Not used by settings")

    override suspend fun discard(workoutId: String) = error("Not used by settings")

    override suspend fun import(workout: Workout) {
        if (history.value.any { it.id == workout.id }) return
        imported += workout
        history.update { listOf(workout) + it }
    }

    override suspend fun delete(workoutId: String) = error("Not used by settings")
}

internal class FakeBackup : BackupRepository {
    var exportContent: String = "{\"format\":\"repforge-backup\"}"
    var csvContent: String = "date,workout\r\n"
    var exportError: IOException? = null
    var restoreResult: RestoreResult = RestoreResult.Restored(workouts = 2)
    var restoreError: IOException? = null
    var restoredContent: String? = null
    var exportCount = 0
    var csvCount = 0
    var deleted = 0
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun export(output: OutputStream) {
        gate?.await()
        exportError?.let { throw it }
        exportCount++
        output.write(exportContent.toByteArray())
    }

    override suspend fun exportCsv(output: OutputStream) {
        gate?.await()
        exportError?.let { throw it }
        csvCount++
        output.write(csvContent.toByteArray())
    }

    override suspend fun restore(input: InputStream): RestoreResult {
        gate?.await()
        restoreError?.let { throw it }
        restoredContent = input.readBytes().toString(Charsets.UTF_8)
        return restoreResult
    }

    override suspend fun deleteEverything() {
        gate?.await()
        deleted++
    }
}

internal class FakeProductLookup : ProductLookup {
    var cleared = 0

    override suspend fun byBarcode(barcode: String): BarcodeResult = BarcodeResult.NotFound

    override suspend fun clear() {
        cleared++
    }
}

internal data class Played(val sound: GymSound, val audible: Boolean, val vibrate: Boolean)

internal class FakeFeedback : GymFeedback {
    val played = mutableListOf<Played>()

    override fun play(sound: GymSound, audible: Boolean, vibrate: Boolean) {
        played += Played(sound, audible, vibrate)
    }

    override fun release() = Unit
}

internal class FakeHealthLink(
    override val isAvailable: Boolean = true,
    override val permissions: Set<String> = setOf("write_exercise", "write_weight"),
    var allowed: Boolean = false,
) : HealthLink {
    override suspend fun isAllowed(): Boolean = allowed

    override suspend fun write(workout: Workout): Boolean = true

    override suspend fun delete(workoutId: String): Boolean = true
}
