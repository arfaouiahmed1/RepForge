package com.repforge.core.data

import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutSet
import kotlinx.coroutines.flow.Flow

interface ExerciseRepository {
    val exercises: Flow<List<Exercise>>
}

interface GymRepository {
    val gym: Flow<Gym>

    suspend fun save(gym: Gym)
}

interface PlanRepository {
    /** The active plan's days, in training order. */
    val days: Flow<List<PlanDay>>

    /** Adds the exercise at the end of the day, or replaces the row with the same id. */
    suspend fun save(dayId: String, exercise: PlannedExercise)

    suspend fun remove(plannedExerciseId: String)

    suspend fun reorder(dayId: String, plannedExerciseIds: List<String>)
}

/** Every write is saved before it returns, so a workout survives the app being killed. */
interface WorkoutRepository {
    /** The workout in progress, or null. There is at most one. */
    val active: Flow<Workout?>

    /** Finished workouts, newest first. */
    val history: Flow<List<Workout>>

    /** Starts [day], or returns the workout already in progress. */
    suspend fun start(day: PlanDay): Workout

    /** Adds the set, or replaces the one with the same id. */
    suspend fun saveSet(liftId: String, set: WorkoutSet)

    suspend fun removeSet(setId: String)

    suspend fun setLiftNote(liftId: String, note: String)

    /** Swaps the exercise of a lift that has no sets yet; otherwise throws [IllegalStateException]. */
    suspend fun swapExercise(liftId: String, exercise: Exercise)

    suspend fun finish(workoutId: String, note: String)

    /** Deletes the workout in progress and its sets. */
    suspend fun discard(workoutId: String)
}

interface BodyWeightRepository {
    /** Oldest first. */
    val entries: Flow<List<BodyWeightEntry>>

    suspend fun log(weight: Weight)
}

interface SettingsRepository {
    val settings: Flow<Settings>

    suspend fun update(transform: (Settings) -> Settings)
}

class Repositories(
    val exercises: ExerciseRepository,
    val gym: GymRepository,
    val plan: PlanRepository,
    val workouts: WorkoutRepository,
    val bodyWeight: BodyWeightRepository,
    val settings: SettingsRepository,
)
