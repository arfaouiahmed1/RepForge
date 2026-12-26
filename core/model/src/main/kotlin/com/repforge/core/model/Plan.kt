package com.repforge.core.model

import java.time.DayOfWeek

data class PlanDay(val id: String, val name: String, val weekday: DayOfWeek?, val exercises: List<PlannedExercise>)

data class PlannedExercise(
    val id: String,
    val exercise: Exercise,
    val sets: Int,
    val reps: IntRange,
    /** The usual rest. */
    val restSeconds: Int,
    /** Reps still possible at the end of each set. */
    val targetRepsLeft: IntRange,
    /** The least rest that is worth starting a set after, or null when only the usual one counts. */
    val minRestSeconds: Int? = null,
)

/** Where a lift starts that nobody has planned yet. */
fun Exercise.toPlanned(id: String) = PlannedExercise(
    id = id,
    exercise = this,
    sets = 3,
    reps = 8..12,
    restSeconds = restSeconds,
    targetRepsLeft = 1..2,
)
