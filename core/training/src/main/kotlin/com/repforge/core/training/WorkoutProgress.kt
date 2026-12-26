package com.repforge.core.training

import com.repforge.core.model.SetType
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet

/** The sets that count towards the plan. Warm-ups come on top of it. */
val WorkoutLift.setsDone: Int get() = sets.count { it.type != SetType.WarmUp }

val WorkoutLift.hasSetsLeft: Boolean get() = setsDone < plannedSets

/** [pinnedId] is where the lifter moved to; it holds only while that lift has sets left. */
fun Workout.currentLift(pinnedId: String?): WorkoutLift? =
    lifts.firstOrNull { it.id == pinnedId && it.hasSetsLeft } ?: lifts.firstOrNull { it.hasSetsLeft }

fun Workout.newestSet(): Pair<WorkoutLift, WorkoutSet>? =
    lifts.flatMap { lift -> lift.sets.map { lift to it } }.maxByOrNull { it.second.completedAt }
