package com.repforge.feature.train

import com.repforge.core.data.PlanRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Muscle
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.WorkoutSet
import java.time.DayOfWeek
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal val START: Instant = Instant.parse("2026-03-18T10:00:00Z")

internal val BENCH = exercise("bench", "Bench press", EquipmentKind.Barbell, Muscle.Chest, setOf(Muscle.Triceps))
internal val ROW = exercise("row", "Barbell row", EquipmentKind.Barbell, Muscle.Back, setOf(Muscle.Biceps))
internal val CURL = exercise("curl", "Dumbbell curl", EquipmentKind.Dumbbell, Muscle.Biceps, setOf(Muscle.Forearms))
internal val SQUAT = exercise("squat", "Back squat", EquipmentKind.Barbell, Muscle.Quads, setOf(Muscle.Glutes))

internal fun exercise(id: String, name: String, kind: EquipmentKind, muscle: Muscle, helpers: Set<Muscle>) =
    Exercise(id, name, kind, muscle, helpers, restSeconds = 90, cues = emptyList())

internal fun planned(
    exercise: Exercise,
    sets: Int = 3,
    reps: IntRange = 5..8,
    restSeconds: Int = exercise.restSeconds,
    targetRepsLeft: IntRange = 1..2,
    id: String = "planned-${exercise.id}",
) = PlannedExercise(id, exercise, sets, reps, restSeconds, targetRepsLeft)

internal fun planDay(id: String, name: String, weekday: DayOfWeek?, vararg exercises: PlannedExercise) =
    PlanDay(id, name, weekday, exercises.toList())

internal class FakePlan(initial: List<PlanDay> = emptyList()) : PlanRepository {
    override val days = MutableStateFlow(initial)
    private var nextDayId = 0

    override suspend fun save(dayId: String, exercise: PlannedExercise) {
        days.update { current ->
            current.map { day ->
                if (day.id != dayId) {
                    day
                } else {
                    val exists = day.exercises.any { it.id == exercise.id }
                    val updated = if (exists) {
                        day.exercises.map { if (it.id == exercise.id) exercise else it }
                    } else {
                        day.exercises + exercise
                    }
                    day.copy(exercises = updated)
                }
            }
        }
    }

    override suspend fun remove(plannedExerciseId: String) {
        days.update { current ->
            current.map { day ->
                day.copy(exercises = day.exercises.filterNot { it.id == plannedExerciseId })
            }
        }
    }

    override suspend fun reorder(dayId: String, plannedExerciseIds: List<String>) {
        days.update { current ->
            current.map { day ->
                if (day.id != dayId) {
                    day
                } else {
                    val byId = day.exercises.associateBy { it.id }
                    val ordered = plannedExerciseIds.mapNotNull { byId[it] } +
                        day.exercises.filterNot { it.id in plannedExerciseIds }
                    day.copy(exercises = ordered)
                }
            }
        }
    }

    override suspend fun addDay(name: String, weekday: DayOfWeek?): String {
        val id = "day-${++nextDayId}"
        days.update { it + PlanDay(id, name, weekday, emptyList()) }
        return id
    }

    override suspend fun updateDay(dayId: String, name: String, weekday: DayOfWeek?) {
        days.update { current ->
            current.map { day -> if (day.id == dayId) day.copy(name = name, weekday = weekday) else day }
        }
    }

    override suspend fun removeDay(dayId: String) {
        days.update { current -> current.filterNot { it.id == dayId } }
    }
}

internal class FakeWorkouts : WorkoutRepository {
    override val active = MutableStateFlow<Workout?>(null)
    override val history = MutableStateFlow<List<Workout>>(emptyList())
    val startedDays = mutableListOf<PlanDay>()

    override suspend fun start(day: PlanDay): Workout {
        active.value?.let { return it }
        startedDays += day
        val started = Workout(
            id = "active-${day.id}",
            name = day.name,
            planDayId = day.id,
            startedAt = START,
            endedAt = null,
            bodyWeight = null,
            note = "",
            lifts = emptyList(),
        )
        active.value = started
        return started
    }

    override suspend fun startUnplanned(name: String): Workout =
        start(PlanDay(id = "unplanned", name = name, weekday = null, exercises = emptyList()))

    override suspend fun addLift(workoutId: String, lift: PlannedExercise): String = error("Not used by Train")

    override suspend fun addPlannedSet(liftId: String) = error("Not used by Train")

    override suspend fun setGoal(liftId: String, reps: IntRange, repsLeft: IntRange) = error("Not used by Train")

    override suspend fun saveSet(liftId: String, set: WorkoutSet) = error("Not used by Train")

    override suspend fun removeSet(setId: String) = error("Not used by Train")

    override suspend fun setLiftNote(liftId: String, note: String) = error("Not used by Train")

    override suspend fun swapExercise(liftId: String, exercise: Exercise) = error("Not used by Train")

    override suspend fun finish(workoutId: String, note: String, condition: WorkoutCondition?) =
        error("Not used by Train")

    override suspend fun discard(workoutId: String) = error("Not used by Train")

    override suspend fun import(workout: Workout) = error("Not used by Train")

    override suspend fun delete(workoutId: String) = error("Not used by Train")
}
