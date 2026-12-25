package com.repforge.core.training

import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet

val WorkoutLift.hasSetsLeft: Boolean get() = sets.size < plannedSets

/** [pinnedId] is where the lifter moved to; it holds only while that lift has sets left. */
fun Workout.currentLift(pinnedId: String?): WorkoutLift? =
    lifts.firstOrNull { it.id == pinnedId && it.hasSetsLeft } ?: lifts.firstOrNull { it.hasSetsLeft }

fun Workout.newestSet(): Pair<WorkoutLift, WorkoutSet>? =
    lifts.flatMap { lift -> lift.sets.map { lift to it } }.maxByOrNull { it.second.completedAt }
