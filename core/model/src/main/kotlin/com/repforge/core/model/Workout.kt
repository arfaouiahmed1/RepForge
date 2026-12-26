package com.repforge.core.model

import java.time.Duration
import java.time.Instant

enum class SetType { WarmUp, Working, Drop, Failure }

data class WorkoutSet(
    val id: String,
    val type: SetType,
    /** One dumbbell for dumbbell lifts; only the added weight for body-weight lifts. */
    val weight: Weight,
    val reps: Int,
    /** Null until the lifter says. Four means four or more. */
    val repsLeft: Int?,
    val completedAt: Instant,
    /** Null for sets from before this was kept, and for sets logged on the watch. */
    val startedAt: Instant? = null,
    /** What RepForge proposed for this set, or null if it proposed nothing. */
    val suggested: SuggestedSet? = null,
)

data class SuggestedSet(val weight: Weight, val reps: Int)

/** A logged set as it was before the lifter changed or removed it, to put it back. */
data class ChangedSet(val liftId: String, val before: WorkoutSet, val isRemoved: Boolean)

/** One exercise inside a workout, with its plan copied in so later plan edits change nothing here. */
data class WorkoutLift(
    val id: String,
    val exercise: Exercise,
    val plannedSets: Int,
    val reps: IntRange,
    val targetRepsLeft: IntRange,
    val restSeconds: Int,
    val note: String,
    val sets: List<WorkoutSet>,
    /** See [PlannedExercise.minRestSeconds]. */
    val minRestSeconds: Int? = null,
)

/** Why a workout was lighter than the plan, so that it is not mistaken for a loss of strength. */
enum class WorkoutCondition { Deload, Illness }

data class Workout(
    val id: String,
    val name: String,
    val planDayId: String?,
    val startedAt: Instant,
    /** Null while the workout is running. */
    val endedAt: Instant?,
    val bodyWeight: Weight?,
    val note: String,
    val lifts: List<WorkoutLift>,
    /** Null for an ordinary workout. */
    val condition: WorkoutCondition? = null,
) {
    val duration: Duration? get() = endedAt?.let { Duration.between(startedAt, it) }
}

data class BodyWeightEntry(val id: String, val measuredAt: Instant, val weight: Weight)
