package com.repforge.core.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Upsert

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercise WHERE deleted_at IS NULL ORDER BY name")
    suspend fun exercises(): List<ExerciseRow>

    /** For plans and logged workouts, which must keep naming an exercise after it is deleted. */
    @Query("SELECT * FROM exercise")
    suspend fun referencedExercises(): List<ExerciseRow>

    @Query("SELECT * FROM exercise_muscle WHERE deleted_at IS NULL")
    suspend fun muscles(): List<ExerciseMuscleRow>

    @Query("SELECT * FROM exercise WHERE id = :id")
    suspend fun exerciseIncludingDeleted(id: String): ExerciseRow?

    @Upsert
    suspend fun upsert(exercise: ExerciseRow)

    @Upsert
    suspend fun upsertMuscles(muscles: List<ExerciseMuscleRow>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(exercises: List<ExerciseRow>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingMuscles(muscles: List<ExerciseMuscleRow>)

    @Query(
        """
        UPDATE exercise_muscle SET deleted_at = :now, updated_at = :now
        WHERE exercise_id = :exerciseId AND deleted_at IS NULL
        """,
    )
    suspend fun deleteMuscles(exerciseId: String, now: Long)

    @Query("UPDATE exercise SET deleted_at = :now, updated_at = :now WHERE id = :id AND deleted_at IS NULL")
    suspend fun delete(id: String, now: Long)
}

@Dao
interface GymDao {
    @Query("SELECT * FROM gym WHERE active = 1 AND deleted_at IS NULL LIMIT 1")
    suspend fun activeGym(): GymRow?

    @Query("SELECT * FROM gym_plate WHERE gym_id = :gymId AND deleted_at IS NULL ORDER BY grams DESC")
    suspend fun plates(gymId: String): List<GymPlateRow>

    @Query("SELECT * FROM gym_dumbbell WHERE gym_id = :gymId AND deleted_at IS NULL ORDER BY grams")
    suspend fun dumbbells(gymId: String): List<GymDumbbellRow>

    @Upsert
    suspend fun upsertGym(gym: GymRow)

    @Upsert
    suspend fun upsertPlates(plates: List<GymPlateRow>)

    @Upsert
    suspend fun upsertDumbbells(dumbbells: List<GymDumbbellRow>)

    @Query("UPDATE gym_plate SET deleted_at = :now, updated_at = :now WHERE gym_id = :gymId AND deleted_at IS NULL")
    suspend fun deletePlates(gymId: String, now: Long)

    @Query("UPDATE gym_dumbbell SET deleted_at = :now, updated_at = :now WHERE gym_id = :gymId AND deleted_at IS NULL")
    suspend fun deleteDumbbells(gymId: String, now: Long)
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM plan_day WHERE deleted_at IS NULL ORDER BY position")
    suspend fun days(): List<PlanDayRow>

    @Query("SELECT * FROM plan_exercise WHERE deleted_at IS NULL ORDER BY position")
    suspend fun exercises(): List<PlanExerciseRow>

    @Query("SELECT * FROM plan_exercise WHERE day_id = :dayId AND deleted_at IS NULL ORDER BY position")
    suspend fun exercisesOf(dayId: String): List<PlanExerciseRow>

    @Query("SELECT * FROM plan_exercise WHERE id = :id AND deleted_at IS NULL")
    suspend fun exercise(id: String): PlanExerciseRow?

    @Upsert
    suspend fun upsert(exercise: PlanExerciseRow)

    @Query("UPDATE plan_exercise SET position = :position, updated_at = :now WHERE id = :id")
    suspend fun setPosition(id: String, position: Int, now: Long)

    @Query("UPDATE plan_exercise SET deleted_at = :now, updated_at = :now WHERE id = :id AND deleted_at IS NULL")
    suspend fun delete(id: String, now: Long)

    @Query(
        """
        UPDATE plan_exercise SET deleted_at = :now, updated_at = :now
        WHERE exercise_id = :exerciseId AND deleted_at IS NULL
        """,
    )
    suspend fun deleteUsesOf(exerciseId: String, now: Long)

    @Query("SELECT * FROM plan_day WHERE id = :id")
    suspend fun dayIncludingDeleted(id: String): PlanDayRow?

    @Query("SELECT MAX(position) FROM plan_day")
    suspend fun lastDayPosition(): Int?

    @Upsert
    suspend fun upsertDay(day: PlanDayRow)

    @Query(
        """
        UPDATE plan_day SET name = :name, weekday = :weekday, updated_at = :now
        WHERE id = :id AND deleted_at IS NULL
        """,
    )
    suspend fun updateDay(id: String, name: String, weekday: Int?, now: Long)

    @Query("UPDATE plan_day SET deleted_at = :now, updated_at = :now WHERE id = :id AND deleted_at IS NULL")
    suspend fun deleteDay(id: String, now: Long)

    @Query("UPDATE plan_exercise SET deleted_at = :now, updated_at = :now WHERE day_id = :dayId AND deleted_at IS NULL")
    suspend fun deleteExercisesOf(dayId: String, now: Long)
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout WHERE ended_at IS NULL AND deleted_at IS NULL LIMIT 1")
    suspend fun active(): WorkoutRow?

    @Query("SELECT * FROM workout WHERE ended_at IS NOT NULL AND deleted_at IS NULL ORDER BY started_at DESC")
    suspend fun history(): List<WorkoutRow>

    @Query("SELECT * FROM workout_exercise WHERE workout_id = :workoutId AND deleted_at IS NULL ORDER BY position")
    suspend fun liftsOf(workoutId: String): List<WorkoutExerciseRow>

    @Query(
        """
        SELECT s.* FROM workout_set AS s
        JOIN workout_exercise AS e ON e.id = s.workout_exercise_id
        WHERE e.workout_id = :workoutId AND e.deleted_at IS NULL AND s.deleted_at IS NULL
        ORDER BY s.position
        """,
    )
    suspend fun setsOf(workoutId: String): List<WorkoutSetRow>

    // Joins rather than an id list: a long history would pass SQLite's limit on bound values.
    @Query(
        """
        SELECT e.* FROM workout_exercise AS e
        JOIN workout AS w ON w.id = e.workout_id
        WHERE w.ended_at IS NOT NULL AND w.deleted_at IS NULL AND e.deleted_at IS NULL
        ORDER BY e.position
        """,
    )
    suspend fun historyLifts(): List<WorkoutExerciseRow>

    @Query(
        """
        SELECT s.* FROM workout_set AS s
        JOIN workout_exercise AS e ON e.id = s.workout_exercise_id
        JOIN workout AS w ON w.id = e.workout_id
        WHERE w.ended_at IS NOT NULL AND w.deleted_at IS NULL AND e.deleted_at IS NULL AND s.deleted_at IS NULL
        ORDER BY s.position
        """,
    )
    suspend fun historySets(): List<WorkoutSetRow>

    @Query("SELECT * FROM workout_exercise WHERE id = :id AND deleted_at IS NULL")
    suspend fun lift(id: String): WorkoutExerciseRow?

    @Query("SELECT * FROM workout_set WHERE id = :id")
    suspend fun setIncludingDeleted(id: String): WorkoutSetRow?

    @Query("SELECT COUNT(*) FROM workout_set WHERE workout_exercise_id = :liftId AND deleted_at IS NULL")
    suspend fun setCount(liftId: String): Int

    @Query("SELECT MAX(position) FROM workout_set WHERE workout_exercise_id = :liftId")
    suspend fun lastSetPosition(liftId: String): Int?

    @Query("SELECT MAX(position) FROM workout_exercise WHERE workout_id = :workoutId")
    suspend fun lastLiftPosition(workoutId: String): Int?

    @Query(
        """
        SELECT COUNT(*) FROM workout_set
        WHERE workout_exercise_id = :liftId AND type != :type AND deleted_at IS NULL
        """,
    )
    suspend fun setCountWithout(liftId: String, type: String): Int

    @Query(
        """
        SELECT EXISTS(SELECT 1 FROM workout WHERE id = :workoutId)
            OR EXISTS(SELECT 1 FROM workout_exercise WHERE id IN (:liftIds))
            OR EXISTS(SELECT 1 FROM workout_set WHERE id IN (:setIds))
        """,
    )
    suspend fun isAnyIdUsed(workoutId: String, liftIds: List<String>, setIds: List<String>): Boolean

    @Upsert
    suspend fun upsertWorkout(workout: WorkoutRow)

    @Upsert
    suspend fun upsertLifts(lifts: List<WorkoutExerciseRow>)

    @Upsert
    suspend fun upsertLift(lift: WorkoutExerciseRow)

    @Upsert
    suspend fun upsertSet(set: WorkoutSetRow)

    @Query("UPDATE workout_set SET deleted_at = :now, updated_at = :now WHERE id = :id AND deleted_at IS NULL")
    suspend fun deleteSet(id: String, now: Long)

    @Query("UPDATE workout_exercise SET note = :note, updated_at = :now WHERE id = :id AND deleted_at IS NULL")
    suspend fun setLiftNote(id: String, note: String, now: Long)

    @Query(
        """
        UPDATE workout SET ended_at = :now, note = :note, condition = :condition, updated_at = :now
        WHERE id = :id AND ended_at IS NULL AND deleted_at IS NULL
        """,
    )
    suspend fun finish(id: String, note: String, condition: String?, now: Long)

    @Query(
        """
        UPDATE workout_set SET deleted_at = :now, updated_at = :now
        WHERE deleted_at IS NULL AND workout_exercise_id IN (
            SELECT e.id FROM workout_exercise AS e
            JOIN workout AS w ON w.id = e.workout_id
            WHERE w.id = :workoutId AND w.ended_at IS NULL
        )
        """,
    )
    suspend fun discardSets(workoutId: String, now: Long)

    @Query(
        """
        UPDATE workout_exercise SET deleted_at = :now, updated_at = :now
        WHERE deleted_at IS NULL AND workout_id IN (
            SELECT id FROM workout WHERE id = :workoutId AND ended_at IS NULL
        )
        """,
    )
    suspend fun discardLifts(workoutId: String, now: Long)

    @Query(
        """
        UPDATE workout SET deleted_at = :now, updated_at = :now
        WHERE id = :workoutId AND ended_at IS NULL AND deleted_at IS NULL
        """,
    )
    suspend fun discardWorkout(workoutId: String, now: Long)

    @Query(
        """
        UPDATE workout_set SET deleted_at = :now, updated_at = :now
        WHERE deleted_at IS NULL AND workout_exercise_id IN (
            SELECT e.id FROM workout_exercise AS e
            JOIN workout AS w ON w.id = e.workout_id
            WHERE w.id = :workoutId AND w.ended_at IS NOT NULL
        )
        """,
    )
    suspend fun deleteFinishedSets(workoutId: String, now: Long)

    @Query(
        """
        UPDATE workout_exercise SET deleted_at = :now, updated_at = :now
        WHERE deleted_at IS NULL AND workout_id IN (
            SELECT id FROM workout WHERE id = :workoutId AND ended_at IS NOT NULL
        )
        """,
    )
    suspend fun deleteFinishedLifts(workoutId: String, now: Long)

    @Query(
        """
        UPDATE workout SET deleted_at = :now, updated_at = :now
        WHERE id = :workoutId AND ended_at IS NOT NULL AND deleted_at IS NULL
        """,
    )
    suspend fun deleteFinishedWorkout(workoutId: String, now: Long)
}

@Dao
interface LiveSessionDao {
    @Query("SELECT * FROM live_session")
    suspend fun session(): LiveSessionRow?

    @Upsert
    suspend fun upsert(session: LiveSessionRow)

    @Query("DELETE FROM live_session")
    suspend fun clear()
}

@Dao
interface BodyMeasureDao {
    @Query("SELECT * FROM body_measure WHERE type = :type AND deleted_at IS NULL ORDER BY measured_at")
    suspend fun entries(type: String): List<BodyMeasureRow>

    @Query("SELECT * FROM body_measure WHERE type = :type AND deleted_at IS NULL ORDER BY measured_at DESC LIMIT 1")
    suspend fun latest(type: String): BodyMeasureRow?

    @Upsert
    suspend fun upsert(measure: BodyMeasureRow)

    @Query("UPDATE body_measure SET deleted_at = :now, updated_at = :now WHERE id = :id AND deleted_at IS NULL")
    suspend fun delete(id: String, now: Long)
}

@Dao
interface FoodDao {
    @Query(
        """
        SELECT * FROM meal_entry WHERE date BETWEEN :from AND :to AND deleted_at IS NULL
        ORDER BY date, logged_at, rowid
        """,
    )
    suspend fun entries(from: String, to: String): List<MealEntryRow>

    @Query(
        """
        SELECT * FROM meal_entry WHERE date = :date AND meal = :meal AND deleted_at IS NULL
        ORDER BY logged_at, rowid
        """,
    )
    suspend fun entriesOf(date: String, meal: String): List<MealEntryRow>

    @Query("SELECT * FROM meal_entry WHERE id = :id AND deleted_at IS NULL")
    suspend fun entry(id: String): MealEntryRow?

    // With a single MAX, SQLite takes the other columns of a group from the row that holds it.
    @Query(
        """
        SELECT * FROM meal_entry WHERE id IN (
            SELECT id FROM (
                SELECT id, MAX(logged_at) FROM meal_entry WHERE deleted_at IS NULL GROUP BY source, food_id
            )
        )
        ORDER BY logged_at DESC, rowid DESC LIMIT :limit
        """,
    )
    suspend fun recent(limit: Int): List<MealEntryRow>

    @Upsert
    suspend fun upsertEntries(entries: List<MealEntryRow>)

    @Query("UPDATE meal_entry SET deleted_at = :now, updated_at = :now WHERE id = :id AND deleted_at IS NULL")
    suspend fun deleteEntry(id: String, now: Long)

    @Query("SELECT * FROM food_custom WHERE deleted_at IS NULL ORDER BY name, id")
    suspend fun ownFoods(): List<FoodCustomRow>

    @Upsert
    suspend fun upsertOwnFood(food: FoodCustomRow)

    @Query("UPDATE food_custom SET deleted_at = :now, updated_at = :now WHERE id = :id AND deleted_at IS NULL")
    suspend fun deleteOwnFood(id: String, now: Long)

    @Query("SELECT * FROM food_target WHERE deleted_at IS NULL ORDER BY valid_from")
    suspend fun targets(): List<FoodTargetRow>

    @Query("SELECT * FROM food_target WHERE valid_from = :validFrom")
    suspend fun targetFrom(validFrom: String): FoodTargetRow?

    @Upsert
    suspend fun upsertTarget(target: FoodTargetRow)

    @Query("SELECT date FROM food_day WHERE deleted_at IS NULL")
    suspend fun completeDays(): List<String>

    @Upsert
    suspend fun upsertDay(day: FoodDayRow)
}
