package com.repforge.core.database

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

// Every row is soft-deleted: undo and a later sync both need to see what was removed and when.
// Weights are whole grams and instants are epoch milliseconds.

@Entity(tableName = "exercise")
data class ExerciseRow(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int,
    /** One cue per line, in the order they are read. */
    val cues: String,
    val custom: Boolean,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

@Entity(
    tableName = "exercise_muscle",
    primaryKeys = ["exercise_id", "muscle"],
    foreignKeys = [
        ForeignKey(entity = ExerciseRow::class, parentColumns = ["id"], childColumns = ["exercise_id"]),
    ],
    indices = [Index("exercise_id")],
)
data class ExerciseMuscleRow(
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    val muscle: String,
    /** [MAIN] or [HELPER]. */
    val role: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
) {
    companion object {
        const val MAIN = "main"
        const val HELPER = "helper"
    }
}

@Entity(tableName = "gym")
data class GymRow(
    @PrimaryKey val id: String,
    val name: String,
    val active: Boolean,
    @ColumnInfo(name = "bar_grams") val barGrams: Int,
    @ColumnInfo(name = "stack_step_grams") val stackStepGrams: Int,
    @ColumnInfo(name = "stack_max_grams") val stackMaxGrams: Int,
    @ColumnInfo(name = "stack_add_on_grams") val stackAddOnGrams: Int?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

@Entity(
    tableName = "gym_plate",
    primaryKeys = ["gym_id", "grams"],
    foreignKeys = [ForeignKey(entity = GymRow::class, parentColumns = ["id"], childColumns = ["gym_id"])],
    indices = [Index("gym_id")],
)
data class GymPlateRow(
    @ColumnInfo(name = "gym_id") val gymId: String,
    val grams: Int,
    val pairs: Int,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

@Entity(
    tableName = "gym_dumbbell",
    primaryKeys = ["gym_id", "grams"],
    foreignKeys = [ForeignKey(entity = GymRow::class, parentColumns = ["id"], childColumns = ["gym_id"])],
    indices = [Index("gym_id")],
)
data class GymDumbbellRow(
    @ColumnInfo(name = "gym_id") val gymId: String,
    val grams: Int,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

@Entity(tableName = "plan_day")
data class PlanDayRow(
    @PrimaryKey val id: String,
    val name: String,
    /** ISO day number, Monday is 1. */
    val weekday: Int?,
    val position: Int,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

@Entity(
    tableName = "plan_exercise",
    foreignKeys = [
        ForeignKey(entity = PlanDayRow::class, parentColumns = ["id"], childColumns = ["day_id"]),
        ForeignKey(entity = ExerciseRow::class, parentColumns = ["id"], childColumns = ["exercise_id"]),
    ],
    indices = [Index("day_id"), Index("exercise_id")],
)
data class PlanExerciseRow(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "day_id") val dayId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    val position: Int,
    val sets: Int,
    @ColumnInfo(name = "rep_min") val repMin: Int,
    @ColumnInfo(name = "rep_max") val repMax: Int,
    @ColumnInfo(name = "target_reps_left") val targetRepsLeft: Int,
    /** Null for a single number, not a range. */
    @ColumnInfo(name = "target_reps_left_max") val targetRepsLeftMax: Int?,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int,
    @ColumnInfo(name = "rest_min_seconds") val restMinSeconds: Int?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

@Entity(
    tableName = "workout",
    foreignKeys = [ForeignKey(entity = PlanDayRow::class, parentColumns = ["id"], childColumns = ["plan_day_id"])],
    indices = [Index("plan_day_id"), Index("started_at")],
)
data class WorkoutRow(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "plan_day_id") val planDayId: String?,
    val name: String,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "ended_at") val endedAt: Long?,
    /** Offset at the start, so the local day survives a change of time zone. */
    @ColumnInfo(name = "utc_offset_seconds") val utcOffsetSeconds: Int,
    val note: String,
    @ColumnInfo(name = "body_weight_grams") val bodyWeightGrams: Int?,
    /** Deload or illness; null for an ordinary workout. */
    val condition: String?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

/** The plan's numbers are copied here so that editing the plan leaves logged workouts alone. */
@Entity(
    tableName = "workout_exercise",
    foreignKeys = [
        ForeignKey(entity = WorkoutRow::class, parentColumns = ["id"], childColumns = ["workout_id"]),
        ForeignKey(entity = ExerciseRow::class, parentColumns = ["id"], childColumns = ["exercise_id"]),
        ForeignKey(entity = ExerciseRow::class, parentColumns = ["id"], childColumns = ["swapped_from_id"]),
    ],
    indices = [Index("workout_id"), Index("exercise_id"), Index("swapped_from_id")],
)
data class WorkoutExerciseRow(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workout_id") val workoutId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    val position: Int,
    @ColumnInfo(name = "planned_sets") val plannedSets: Int,
    @ColumnInfo(name = "rep_min") val repMin: Int,
    @ColumnInfo(name = "rep_max") val repMax: Int,
    @ColumnInfo(name = "target_reps_left") val targetRepsLeft: Int,
    /** Null for a single number, not a range. */
    @ColumnInfo(name = "target_reps_left_max") val targetRepsLeftMax: Int?,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int,
    @ColumnInfo(name = "rest_min_seconds") val restMinSeconds: Int?,
    val note: String,
    @ColumnInfo(name = "swapped_from_id") val swappedFromId: String?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

@Entity(
    tableName = "workout_set",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseRow::class,
            parentColumns = ["id"],
            childColumns = ["workout_exercise_id"],
        ),
    ],
    indices = [Index("workout_exercise_id")],
)
data class WorkoutSetRow(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workout_exercise_id") val workoutExerciseId: String,
    val position: Int,
    val type: String,
    val grams: Int,
    val reps: Int,
    @ColumnInfo(name = "reps_left") val repsLeft: Int?,
    /** What was proposed for the set, next to what was logged. Both or neither are null. */
    @ColumnInfo(name = "suggested_grams") val suggestedGrams: Int?,
    @ColumnInfo(name = "suggested_reps") val suggestedReps: Int?,
    @ColumnInfo(name = "started_at") val startedAt: Long?,
    @ColumnInfo(name = "completed_at") val completedAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

@Entity(tableName = "body_measure", indices = [Index("type", "measured_at")])
data class BodyMeasureRow(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "measured_at") val measuredAt: Long,
    val type: String,
    /** Grams for [WEIGHT]. */
    val value: Int,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
) {
    companion object {
        const val WEIGHT = "weight"
    }
}

/** Nutrients are per 100 g; null means the source does not say. */
@Entity(tableName = "food_custom")
data class FoodCustomRow(
    @PrimaryKey val id: String,
    val name: String,
    val brand: String?,
    val kcal: Double?,
    val protein: Double?,
    val carbs: Double?,
    val fat: Double?,
    @ColumnInfo(name = "serving_grams") val servingGrams: Int?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

/** The food is copied here, per 100 g, so that correcting a food leaves logged days alone. */
@Entity(tableName = "meal_entry", indices = [Index("date"), Index("source", "food_id")])
data class MealEntryRow(
    @PrimaryKey val id: String,
    /** ISO local date. */
    val date: String,
    val meal: String,
    @ColumnInfo(name = "food_id") val foodId: String,
    val source: String,
    val name: String,
    val brand: String?,
    val grams: Int,
    @ColumnInfo(name = "kcal_per_100g") val kcalPer100g: Double?,
    @ColumnInfo(name = "protein_per_100g") val proteinPer100g: Double?,
    @ColumnInfo(name = "carbs_per_100g") val carbsPer100g: Double?,
    @ColumnInfo(name = "fat_per_100g") val fatPer100g: Double?,
    @ColumnInfo(name = "serving_grams") val servingGrams: Int?,
    @ColumnInfo(name = "logged_at") val loggedAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

/** A day the lifter marked as fully logged. Without its row, a low total may only mean a forgotten meal. */
@Entity(tableName = "food_day")
data class FoodDayRow(
    /** ISO local date. */
    @PrimaryKey val date: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

@Entity(tableName = "food_target", indices = [Index("valid_from", unique = true)])
data class FoodTargetRow(
    @PrimaryKey val id: String,
    /** ISO local date of the first day it applies to. */
    @ColumnInfo(name = "valid_from") val validFrom: String,
    val kcal: Int,
    val protein: Int,
    /** This and the next are null when the lifter does not track them. */
    val carbs: Int?,
    val fat: Int?,
    /** How far from [kcal] still counts as on target. */
    @ColumnInfo(name = "band_percent") val bandPercent: Int,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

/** Where the running workout stands. At most one row, and only while a workout runs. */
@Entity(tableName = "live_session")
data class LiveSessionRow(
    @PrimaryKey val id: Int = ONLY,
    @ColumnInfo(name = "workout_id") val workoutId: String,
    val phase: String,
    @ColumnInfo(name = "lift_id") val liftId: String?,
    @ColumnInfo(name = "set_type") val setType: String,
    val grams: Int?,
    val reps: Int?,
    /** Grams of each plate on one side, separated by commas. */
    val plates: String?,
    @ColumnInfo(name = "set_started_at") val setStartedAt: Long?,
    @ColumnInfo(name = "rest_ends_at") val restEndsAt: Long?,
    @ColumnInfo(name = "rest_total_millis") val restTotalMillis: Long?,
    @ColumnInfo(name = "rest_has_rung") val restHasRung: Boolean,
    @ColumnInfo(name = "notice_dismissed", defaultValue = "0") val noticeDismissed: Boolean = false,
) {
    companion object {
        const val ONLY = 1
    }
}
