package com.repforge.core.model

import java.time.DayOfWeek

data class PlanDay(
    val id: String,
    val name: String,
    val weekday: DayOfWeek?,
    val exercises: List<PlannedExercise>,
)

data class PlannedExercise(
    val id: String,
    val exercise: Exercise,
    val sets: Int,
    val reps: IntRange,
    val restSeconds: Int,
    /** Reps still possible at the end of each set. */
    val targetRepsLeft: Int,
)
