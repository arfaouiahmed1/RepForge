package com.repforge.feature.session

import com.repforge.core.data.ExerciseRepository
import com.repforge.core.data.GymRepository
import com.repforge.core.data.LiveSessionRepository
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.LiveSession
import com.repforge.core.model.Muscle
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.PlatePair
import com.repforge.core.model.SetType
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import com.repforge.core.sound.GymFeedback
import com.repforge.core.sound.GymSound
import com.repforge.core.sound.SetCard
import com.repforge.core.sound.SetNotice
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal val START: Instant = Instant.parse("2026-01-05T18:00:00Z")

internal val GYM = Gym(
    bar = Weight.kg(20.0),
    plates = listOf(PlatePair(Weight.kg(20.0), 1), PlatePair(Weight.kg(10.0), 2), PlatePair(Weight.kg(2.5), 1)),
    dumbbells = listOf(10.0, 12.0, 14.0, 16.0, 18.0).map { Weight.kg(it) },
    stackStep = Weight.kg(5.0),
    stackMax = Weight.kg(100.0),
    stackAddOn = Weight.kg(2.5),
)

internal val BENCH = exercise("bench", EquipmentKind.Barbell, Muscle.Chest, setOf(Muscle.Triceps))
internal val CURL = exercise("curl", EquipmentKind.Dumbbell, Muscle.Biceps, setOf(Muscle.Forearms))
internal val FLY = exercise("fly", EquipmentKind.Stack, Muscle.Chest, emptySet())
internal val DIP = exercise("dip", EquipmentKind.BodyWeight, Muscle.LowerBack, setOf(Muscle.Triceps))
internal val SQUAT = exercise("squat", EquipmentKind.Barbell, Muscle.Quads, setOf(Muscle.Glutes))

internal fun exercise(id: String, kind: EquipmentKind, muscle: Muscle, helpers: Set<Muscle>) =
    Exercise(id, id, kind, muscle, helpers, restSeconds = 90, cues = emptyList())

internal fun lift(exercise: Exercise, plannedSets: Int = 3, sets: List<WorkoutSet> = emptyList()) =
    WorkoutLift("lift-${exercise.id}", exercise, plannedSets, 4..6, 1..2, restSeconds = 90, note = "", sets = sets)

internal fun set(id: String, kilograms: Double, reps: Int, at: Instant = START, type: SetType = SetType.Working) =
    WorkoutSet(id, type, Weight.kg(kilograms), reps, repsLeft = null, completedAt = at)

internal fun workout(vararg lifts: WorkoutLift, id: String = "today", endedAt: Instant? = null) =
    Workout(id, "Push", null, START, endedAt, bodyWeight = null, note = "", lifts = lifts.toList())

internal class TestClock(var now: Instant = START) : Clock() {
    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    fun advance(seconds: Long) {
        now = now.plusSeconds(seconds)
    }
}

internal class FakeWorkouts : WorkoutRepository {
    override val active = MutableStateFlow<Workout?>(null)
    override val history = MutableStateFlow<List<Workout>>(emptyList())

    /** While set, saveSet waits for it, like a slow disk. */
    var gate: CompletableDeferred<Unit>? = null
    var writeError: IOException? = null
    var savedSets = 0

    override suspend fun start(day: PlanDay): Workout = checkNotNull(active.value)

    override suspend fun startUnplanned(name: String): Workout = workout().copy(name = name).also { active.value = it }

    override suspend fun addLift(workoutId: String, lift: PlannedExercise): String {
        writeError?.let { throw it }
        active.update { it?.copy(lifts = it.lifts + lift(lift.exercise, plannedSets = lift.sets)) }
        return "lift-${lift.exercise.id}"
    }

    override suspend fun addPlannedSet(liftId: String) {
        writeError?.let { throw it }
        updateLift(liftId) { it.copy(plannedSets = it.plannedSets + 1) }
    }

    override suspend fun setGoal(liftId: String, reps: IntRange, repsLeft: IntRange) {
        writeError?.let { throw it }
        updateLift(liftId) { it.copy(reps = reps, targetRepsLeft = repsLeft) }
    }

    override suspend fun saveSet(liftId: String, set: WorkoutSet) {
        gate?.await()
        writeError?.let { throw it }
        savedSets++
        updateLift(liftId) { lift ->
            val replaced = lift.sets.any { it.id == set.id }
            lift.copy(sets = if (replaced) lift.sets.map { if (it.id == set.id) set else it } else lift.sets + set)
        }
    }

    override suspend fun removeSet(setId: String) {
        writeError?.let { throw it }
        active.update { workout ->
            workout?.copy(lifts = workout.lifts.map { lift -> lift.copy(sets = lift.sets.filter { it.id != setId }) })
        }
    }

    override suspend fun setLiftNote(liftId: String, note: String) {
        writeError?.let { throw it }
        updateLift(liftId) { it.copy(note = note) }
    }

    override suspend fun swapExercise(liftId: String, exercise: Exercise) {
        writeError?.let { throw it }
        updateLift(liftId) {
            check(it.sets.isEmpty())
            it.copy(exercise = exercise)
        }
    }

    override suspend fun finish(workoutId: String, note: String, condition: WorkoutCondition?) {
        writeError?.let { throw it }
        val finished = checkNotNull(active.value).copy(note = note, condition = condition, endedAt = START)
        history.value = listOf(finished) + history.value
        active.value = null
    }

    override suspend fun discard(workoutId: String) {
        writeError?.let { throw it }
        active.value = null
    }

    private fun updateLift(liftId: String, change: (WorkoutLift) -> WorkoutLift) {
        active.update { workout ->
            workout?.copy(lifts = workout.lifts.map { if (it.id == liftId) change(it) else it })
        }
    }

    override suspend fun import(workout: Workout) = error("Not used by a session")

    override suspend fun delete(workoutId: String) = error("Not used by a session")
}

/** What is in memory is lost with the process; what is in [stored] is not. */
internal class FakeLiveSession(private var stored: LiveSession? = null) : LiveSessionRepository {
    override val session = MutableStateFlow<LiveSession?>(null)
    var writeError: IOException? = null

    override suspend fun load() {
        session.value = stored
    }

    override suspend fun update(change: (LiveSession?) -> LiveSession?) {
        writeError?.let { throw it }
        session.update(change)
        stored = session.value
    }

    fun afterProcessDeath() = FakeLiveSession(stored)
}

internal class FakeExercises : ExerciseRepository {
    override val exercises = MutableStateFlow(listOf(BENCH, CURL, FLY, DIP, SQUAT))

    override suspend fun save(exercise: Exercise) = error("Not used by a session")

    override suspend fun delete(exerciseId: String) = error("Not used by a session")
}

internal class FakeGym : GymRepository {
    override val gym = MutableStateFlow(GYM)

    override suspend fun save(gym: Gym) {
        this.gym.value = gym
    }
}

internal class FakeSettings : SettingsRepository {
    override val settings = MutableStateFlow(Settings())

    override suspend fun update(transform: (Settings) -> Settings) {
        settings.update(transform)
    }
}

internal data class Played(val sound: GymSound, val audible: Boolean, val vibrate: Boolean)

internal class FakeSetNotice : SetNotice {
    var set: SetCard? = null

    /** The rest being shown and what follows it, or null. */
    var rest: Pair<Instant, SetCard>? = null

    /** The end of a rest that is not shown, or null. */
    var alarm: Instant? = null

    /** What follows each rest that was announced as over. */
    val over = mutableListOf<SetCard>()

    override fun showSet(set: SetCard) {
        clear()
        this.set = set
    }

    override fun showOver(next: SetCard) {
        clear()
        over += next
    }

    override fun showRest(endsAt: Instant, next: SetCard) {
        clear()
        rest = endsAt to next
    }

    override fun setAlarm(endsAt: Instant, next: SetCard) {
        clear()
        alarm = endsAt
    }

    override fun clear() {
        set = null
        rest = null
        alarm = null
    }
}

internal class FakeFeedback : GymFeedback {
    val played = mutableListOf<Played>()

    override fun play(sound: GymSound, audible: Boolean, vibrate: Boolean) {
        played += Played(sound, audible, vibrate)
    }

    override fun release() = Unit
}
