package com.repforge.core.data

import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.Exercise
import com.repforge.core.model.Food
import com.repforge.core.model.FoodTarget
import com.repforge.core.model.Gym
import com.repforge.core.model.LiveSession
import com.repforge.core.model.Meal
import com.repforge.core.model.MealEntry
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.WorkoutSet
import java.io.InputStream
import java.io.OutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface ExerciseRepository {
    val exercises: Flow<List<Exercise>>

    /** Adds one of the lifter's own exercises, or replaces the one with the same id. */
    suspend fun save(exercise: Exercise)

    /** Hides an own exercise. Plans lose it; logged workouts keep it. */
    suspend fun delete(exerciseId: String)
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

    /** Adds an empty day at the end and returns its id. */
    suspend fun addDay(name: String, weekday: DayOfWeek?): String

    suspend fun updateDay(dayId: String, name: String, weekday: DayOfWeek?)

    /** Also removes the day's exercises. Logged workouts stay. */
    suspend fun removeDay(dayId: String)
}

/** Every write is saved before it returns, so a workout survives the app being killed. */
interface WorkoutRepository {
    /** The workout in progress, or null. There is at most one. */
    val active: Flow<Workout?>

    /** Finished workouts, newest first. */
    val history: Flow<List<Workout>>

    /** Starts [day], or returns the workout already in progress. */
    suspend fun start(day: PlanDay): Workout

    /** Starts a workout without a plan or lifts, or returns the workout already in progress. */
    suspend fun startUnplanned(name: String): Workout

    /** Adds a lift at the end of the workout in progress and returns its id. */
    suspend fun addLift(workoutId: String, lift: PlannedExercise): String

    /** Plans one set more than the lift has room for now. */
    suspend fun addPlannedSet(liftId: String)

    /** Changes what this lift aims for, here and not in the plan. */
    suspend fun setGoal(liftId: String, reps: IntRange, repsLeft: IntRange)

    /** Adds the set, or replaces the one with the same id. A removed set comes back where it was. */
    suspend fun saveSet(liftId: String, set: WorkoutSet)

    suspend fun removeSet(setId: String)

    suspend fun setLiftNote(liftId: String, note: String)

    /** Swaps the exercise of a lift that has no sets yet; otherwise throws [IllegalStateException]. */
    suspend fun swapExercise(liftId: String, exercise: Exercise)

    suspend fun finish(workoutId: String, note: String, condition: WorkoutCondition?)

    /** Deletes the workout in progress and its sets. */
    suspend fun discard(workoutId: String)

    /** Adds a finished workout logged on the watch. Does nothing if its id was ever used, even if deleted since. */
    suspend fun import(workout: Workout)

    /** Deletes a finished workout and its sets. */
    suspend fun delete(workoutId: String)
}

/** Where the running workout stands. One instance serves the whole process, so every screen and receiver agrees. */
interface LiveSessionRepository {
    /** Null while nothing is remembered, and until [load] has returned. */
    val session: StateFlow<LiveSession?>

    /** Reads what an earlier process left behind. Only the first call does anything. */
    suspend fun load()

    /** Shows in [session] before it suspends, and is saved before it returns. */
    suspend fun update(change: (LiveSession?) -> LiveSession?)
}

interface BodyWeightRepository {
    /** Oldest first. */
    val entries: Flow<List<BodyWeightEntry>>

    suspend fun log(weight: Weight)

    suspend fun remove(entryId: String)

    /** Puts back an entry that [remove] took out. */
    suspend fun restore(entry: BodyWeightEntry)
}

interface SettingsRepository {
    val settings: Flow<Settings>

    suspend fun update(transform: (Settings) -> Settings)
}

interface FoodDiaryRepository {
    fun entries(from: LocalDate, to: LocalDate): Flow<List<MealEntry>>

    /** Different foods logged lately, newest first, at most [limit]. */
    fun recent(limit: Int): Flow<List<Food>>

    val ownFoods: Flow<List<Food>>

    /** The target in force today, or null until one is set. */
    val target: Flow<FoodTarget?>

    /** Every target, oldest first, to compare past days with what applied then. */
    val targets: Flow<List<FoodTarget>>

    /** The days the lifter marked as fully logged. */
    val completeDays: Flow<Set<LocalDate>>

    suspend fun setComplete(date: LocalDate, isComplete: Boolean)

    /** Copies the food's numbers for [grams] into a new entry. */
    suspend fun log(date: LocalDate, meal: Meal, food: Food, grams: Int)

    suspend fun setGrams(entryId: String, grams: Int)

    suspend fun remove(entryId: String)

    /** Copies every entry of [meal] from one day to another. */
    suspend fun copyMeal(meal: Meal, from: LocalDate, to: LocalDate)

    suspend fun saveOwnFood(food: Food)

    suspend fun deleteOwnFood(foodId: String)

    /** Replaces the target of the same first day, if there is one. */
    suspend fun setTarget(target: FoodTarget)
}

sealed interface RestoreResult {
    data class Restored(val workouts: Int) : RestoreResult

    /** Not a RepForge backup, or damaged. Nothing was changed. */
    data object Unreadable : RestoreResult

    /** Written by a newer version of the app. Nothing was changed. */
    data object TooNew : RestoreResult
}

interface BackupRepository {
    /** Everything typed or logged, and the settings, as one JSON document. Does not close [output]. */
    suspend fun export(output: OutputStream)

    /** Finished sets, one per row, for spreadsheets. */
    suspend fun exportCsv(output: OutputStream)

    /** Replaces everything. The whole file is checked before anything changes, and it is all or nothing. */
    suspend fun restore(input: InputStream): RestoreResult

    /** Removes all records and settings, and leaves the app as on a first start. */
    suspend fun deleteEverything()
}

class Repositories(
    val exercises: ExerciseRepository,
    val gym: GymRepository,
    val plan: PlanRepository,
    val workouts: WorkoutRepository,
    val liveSession: LiveSessionRepository,
    val bodyWeight: BodyWeightRepository,
    val settings: SettingsRepository,
    val foodDiary: FoodDiaryRepository,
    val backup: BackupRepository,
)
