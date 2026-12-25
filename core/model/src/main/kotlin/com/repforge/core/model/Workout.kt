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
)

/** One exercise inside a workout, with its plan copied in so later plan edits change nothing here. */
data class WorkoutLift(
    val id: String,
    val exercise: Exercise,
    val plannedSets: Int,
    val reps: IntRange,
    val targetRepsLeft: Int,
    val restSeconds: Int,
    val note: String,
    val sets: List<WorkoutSet>,
)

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
) {
    val duration: Duration? get() = endedAt?.let { Duration.between(startedAt, it) }
}

data class BodyWeightEntry(val id: String, val measuredAt: Instant, val weight: Weight)
