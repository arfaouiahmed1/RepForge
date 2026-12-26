package com.repforge.core.database

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query

data class LoggedSetRow(
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "utc_offset_seconds") val utcOffsetSeconds: Int,
    val workout: String,
    val exercise: String,
    @ColumnInfo(name = "lift_id") val liftId: String,
    val type: String,
    val grams: Int,
    val reps: Int,
    @ColumnInfo(name = "reps_left") val repsLeft: Int?,
    val note: String,
)

/** Whole tables, removed rows included, in the order they were written. */
@Dao
interface BackupDao {
    @Query(
        """
        SELECT w.started_at, w.utc_offset_seconds, w.name AS workout, x.name AS exercise, e.id AS lift_id,
            s.type, s.grams, s.reps, s.reps_left, e.note
        FROM workout_set AS s
        JOIN workout_exercise AS e ON e.id = s.workout_exercise_id
        JOIN workout AS w ON w.id = e.workout_id
        JOIN exercise AS x ON x.id = e.exercise_id
        WHERE s.deleted_at IS NULL AND e.deleted_at IS NULL AND w.deleted_at IS NULL
        ORDER BY w.started_at, w.id, e.position, e.id, s.position
        """,
    )
    suspend fun loggedSets(): List<LoggedSetRow>

    @Query("SELECT * FROM exercise ORDER BY rowid")
    suspend fun exercises(): List<ExerciseRow>

    @Query("SELECT * FROM exercise_muscle ORDER BY rowid")
    suspend fun muscles(): List<ExerciseMuscleRow>

    @Query("SELECT * FROM gym ORDER BY rowid")
    suspend fun gyms(): List<GymRow>

    @Query("SELECT * FROM gym_plate ORDER BY rowid")
    suspend fun plates(): List<GymPlateRow>

    @Query("SELECT * FROM gym_dumbbell ORDER BY rowid")
    suspend fun dumbbells(): List<GymDumbbellRow>

    @Query("SELECT * FROM plan_day ORDER BY rowid")
    suspend fun planDays(): List<PlanDayRow>

    @Query("SELECT * FROM plan_exercise ORDER BY rowid")
    suspend fun planExercises(): List<PlanExerciseRow>

    @Query("SELECT * FROM workout ORDER BY rowid")
    suspend fun workouts(): List<WorkoutRow>

    @Query("SELECT * FROM workout_exercise ORDER BY rowid")
    suspend fun lifts(): List<WorkoutExerciseRow>

    @Query("SELECT * FROM workout_set ORDER BY rowid")
    suspend fun sets(): List<WorkoutSetRow>

    @Query("SELECT * FROM body_measure ORDER BY rowid")
    suspend fun bodyMeasures(): List<BodyMeasureRow>

    @Query("SELECT * FROM food_custom ORDER BY rowid")
    suspend fun ownFoods(): List<FoodCustomRow>

    @Query("SELECT * FROM meal_entry ORDER BY rowid")
    suspend fun mealEntries(): List<MealEntryRow>

    @Query("SELECT * FROM food_target ORDER BY rowid")
    suspend fun targets(): List<FoodTargetRow>

    @Query("SELECT * FROM food_day ORDER BY rowid")
    suspend fun foodDays(): List<FoodDayRow>

    @Insert
    suspend fun insertExercises(rows: List<ExerciseRow>)

    @Insert
    suspend fun insertMuscles(rows: List<ExerciseMuscleRow>)

    @Insert
    suspend fun insertGyms(rows: List<GymRow>)

    @Insert
    suspend fun insertPlates(rows: List<GymPlateRow>)

    @Insert
    suspend fun insertDumbbells(rows: List<GymDumbbellRow>)

    @Insert
    suspend fun insertPlanDays(rows: List<PlanDayRow>)

    @Insert
    suspend fun insertPlanExercises(rows: List<PlanExerciseRow>)

    @Insert
    suspend fun insertWorkouts(rows: List<WorkoutRow>)

    @Insert
    suspend fun insertLifts(rows: List<WorkoutExerciseRow>)

    @Insert
    suspend fun insertSets(rows: List<WorkoutSetRow>)

    @Insert
    suspend fun insertBodyMeasures(rows: List<BodyMeasureRow>)

    @Insert
    suspend fun insertOwnFoods(rows: List<FoodCustomRow>)

    @Insert
    suspend fun insertMealEntries(rows: List<MealEntryRow>)

    @Insert
    suspend fun insertTargets(rows: List<FoodTargetRow>)

    @Insert
    suspend fun insertFoodDays(rows: List<FoodDayRow>)
}
