package com.repforge.wear

import com.repforge.core.model.PlanDay
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.training.currentLift
import com.repforge.core.training.newestSet
import com.repforge.core.training.nextDay
import com.repforge.core.training.nextLoadable
import com.repforge.core.training.previousLoadable
import com.repforge.core.training.startingWeight
import com.repforge.core.watchlink.WatchLog
import com.repforge.core.watchlink.WatchPlan
import java.time.LocalDate
import java.time.ZoneId

/** The set about to be done. [lighter] and [heavier] are the next loads this gym has, or null at the end. */
internal data class NextSet(
    val lift: WorkoutLift,
    val number: Int,
    val weight: Weight,
    val reps: Int,
    val lighter: Weight?,
    val heavier: Weight?,
)

/** What the lifter changed for one coming set. It no longer counts once that set is logged. */
internal data class Choice(val liftId: String, val setsDone: Int, val weight: Weight? = null, val reps: Int? = null)

/** The lift to go on with: the one picked by hand, else the one of the last set, while it has sets left. */
internal fun Workout.upNext(pickedId: String?): WorkoutLift? = currentLift(pickedId ?: newestSet()?.first?.id)

internal fun nextSet(workout: Workout, plan: WatchPlan, pickedId: String?, choice: Choice?): NextSet? {
    val lift = workout.upNext(pickedId) ?: return null
    val chosen = choice?.takeIf { it.liftId == lift.id && it.setsDone == lift.sets.size }
    val last = lift.sets.lastOrNull()
    val start = plan.starts[lift.exercise.id]
    val kind = lift.exercise.kind
    val weight = chosen?.weight ?: last?.weight ?: start?.weight ?: startingWeight(kind, plan.gym)
    return NextSet(
        lift = lift,
        number = lift.sets.size + 1,
        weight = weight,
        reps = chosen?.reps ?: last?.reps ?: start?.reps ?: lift.reps.first,
        lighter = previousLoadable(weight, kind, plan.gym),
        heavier = nextLoadable(weight, kind, plan.gym),
    )
}

/** Null without a plan or when no day has a lift. Counts what was trained on the phone and on the watch. */
internal fun WatchLog.nextDay(today: LocalDate, zone: ZoneId): PlanDay? {
    val plan = plan ?: return null
    val here = lastFinished?.takeIf { it.startedAt.atZone(zone).toLocalDate() == today }?.planDayId
    val done = plan.trained.filterValues { it == today }.keys + setOfNotNull(here)
    return nextDay(plan.days, today, done)
}
