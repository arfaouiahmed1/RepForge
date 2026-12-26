package com.repforge.feature.you

import com.repforge.core.data.BodyWeightRepository
import com.repforge.core.data.PlanRepository
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Muscle
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.SetType
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal val TODAY_TIME: Instant = Instant.parse("2026-03-18T10:00:00Z")
internal val TODAY: LocalDate = LocalDate.of(2026, 3, 18)

internal val BENCH = exercise("bench", "Bench press", Muscle.Chest)
internal val SQUAT = exercise("squat", "Back squat", Muscle.Quads)
internal val DEADLIFT = exercise("deadlift", "Deadlift", Muscle.Hamstrings)
internal val ROW = exercise("row", "Barbell row", Muscle.Back)
internal val PRESS = exercise("press", "Overhead press", Muscle.Shoulders)
internal val CURL = exercise("curl", "Barbell curl", Muscle.Biceps)

internal fun exercise(id: String, name: String, muscle: Muscle) =
    Exercise(id, name, EquipmentKind.Barbell, muscle, emptySet(), restSeconds = 90, cues = emptyList())

internal fun planDay(id: String, vararg exercises: Exercise) = PlanDay(
    id = id,
    name = id,
    weekday = null,
    exercises = exercises.map { PlannedExercise("planned-$id-${it.id}", it, 3, 5..8, 90, 1..2) },
)

internal fun lift(exercise: Exercise, kilograms: Double, reps: Int = 1, at: Instant = TODAY_TIME) = WorkoutLift(
    id = "lift-${exercise.id}",
    exercise = exercise,
    plannedSets = 3,
    reps = 5..8,
    targetRepsLeft = 1..2,
    restSeconds = 90,
    note = "",
    sets = listOf(WorkoutSet("set-${exercise.id}", SetType.Working, Weight.kg(kilograms), reps, null, at)),
)

internal fun trained(date: String, vararg lifts: WorkoutLift, id: String = date): Workout {
    val start = Instant.parse("${date}T10:00:00Z")
    return Workout(
        id = id,
        name = "Session",
        planDayId = null,
        startedAt = start,
        endedAt = start.plusSeconds(3_600),
        bodyWeight = null,
        note = "",
        lifts = lifts.toList(),
    )
}

internal fun weighIn(at: String, kilograms: Double, id: String = at) =
    BodyWeightEntry(id, Instant.parse(at), Weight.kg(kilograms))

internal class TestClock(var now: Instant = TODAY_TIME) : Clock() {
    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}

internal class FakePlan(initial: List<PlanDay> = emptyList()) : PlanRepository {
    override val days = MutableStateFlow(initial)

    override suspend fun save(dayId: String, exercise: PlannedExercise) = error("Not used by You")

    override suspend fun remove(plannedExerciseId: String) = error("Not used by You")

    override suspend fun reorder(dayId: String, plannedExerciseIds: List<String>) = error("Not used by You")

    override suspend fun addDay(name: String, weekday: DayOfWeek?): String = error("Not used by You")

    override suspend fun updateDay(dayId: String, name: String, weekday: DayOfWeek?) = error("Not used by You")

    override suspend fun removeDay(dayId: String) = error("Not used by You")
}

internal class FakeWorkouts : WorkoutRepository {
    override val active = MutableStateFlow<Workout?>(null)
    override val history = MutableStateFlow<List<Workout>>(emptyList())

    override suspend fun start(day: PlanDay): Workout = error("Not used by You")

    override suspend fun startUnplanned(name: String): Workout = error("Not used by You")

    override suspend fun addLift(workoutId: String, lift: PlannedExercise): String = error("Not used by You")

    override suspend fun addPlannedSet(liftId: String) = error("Not used by You")

    override suspend fun setGoal(liftId: String, reps: IntRange, repsLeft: IntRange) = error("Not used by You")

    override suspend fun saveSet(liftId: String, set: WorkoutSet) = error("Not used by You")

    override suspend fun removeSet(setId: String) = error("Not used by You")

    override suspend fun setLiftNote(liftId: String, note: String) = error("Not used by You")

    override suspend fun swapExercise(liftId: String, exercise: Exercise) = error("Not used by You")

    override suspend fun finish(workoutId: String, note: String, condition: WorkoutCondition?) =
        error("Not used by You")

    override suspend fun discard(workoutId: String) = error("Not used by You")

    override suspend fun import(workout: Workout) = error("Not used by You")

    override suspend fun delete(workoutId: String) = error("Not used by You")
}

internal class FakeBodyWeight(private val clock: Clock) : BodyWeightRepository {
    override val entries = MutableStateFlow<List<BodyWeightEntry>>(emptyList())
    private var nextId = 0

    override suspend fun log(weight: Weight) {
        val entry = BodyWeightEntry("bw-${++nextId}", clock.instant(), weight)
        entries.update { (it + entry).sortedBy { item -> item.measuredAt } }
    }

    override suspend fun remove(entryId: String) {
        entries.update { list -> list.filterNot { it.id == entryId } }
    }

    override suspend fun restore(entry: BodyWeightEntry) {
        entries.update { (it + entry).sortedBy { item -> item.measuredAt } }
    }
}

internal class FakeSettings(initial: Settings = Settings()) : SettingsRepository {
    override val settings = MutableStateFlow(initial)

    override suspend fun update(transform: (Settings) -> Settings) {
        settings.update(transform)
    }
}
