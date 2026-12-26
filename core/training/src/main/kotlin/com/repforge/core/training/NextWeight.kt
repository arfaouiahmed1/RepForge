package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Gym
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet

private const val DROP_TO_PERCENT = 90

enum class SuggestionReason {
    NoHistory,

    /** Every set got to the top of the range with enough reps left. */
    ReachedTop,

    /** Not at the top yet, but with so many reps left that every set could have been. */
    TooEasy,
    InsideRange,

    /** At the top, but the lifter did not say how hard the last set was. */
    EffortUnknown,
    MissedTwice,
    MissedOnce,
    AtEquipmentLimit,
}

data class Suggestion(val weight: Weight?, val reps: Int, val reason: SuggestionReason)

/**
 * [sessions] holds the finished sets of this exercise, newest session first.
 *
 * Only working and failure sets count, and a session without any is skipped. The suggestion starts from the
 * heaviest of them. A set below the range makes its session a miss, whatever weight the session before used.
 *
 * The weight goes up only on what the lifter said about the effort. The last set is the hardest, so its answer is
 * enough when the others have none.
 */
fun suggestNext(
    sessions: List<WorkoutLift>,
    reps: IntRange,
    targetRepsLeft: IntRange,
    plannedSets: Int,
    kind: EquipmentKind,
    gym: Gym,
): Suggestion {
    val history =
        sessions
            .map { session -> session.sets.filter { it.isWorkingSet() } }
            .filter { it.isNotEmpty() }
    val latest = history.firstOrNull() ?: return Suggestion(null, reps.first, SuggestionReason.NoHistory)
    val weight = latest.maxOf { it.weight }

    if (latest.missed(reps)) {
        val previous = history.getOrNull(1)
        if (previous == null || !previous.missed(reps)) {
            return Suggestion(weight, reps.first, SuggestionReason.MissedOnce)
        }
        val dropTo = (weight.grams.toLong() * DROP_TO_PERCENT / 100).toInt()
        val lighter =
            heaviestLoadable(dropTo + LOAD_TOLERANCE_GRAMS, kind, gym)
                ?: lightestLoadable(0, kind, gym)
        return if (lighter != null && lighter < weight) {
            Suggestion(lighter, reps.first, SuggestionReason.MissedTwice)
        } else {
            Suggestion(weight, reps.first, SuggestionReason.AtEquipmentLimit)
        }
    }

    val isAtTop = latest.all { it.reps >= reps.last }
    val spare = latest.map { it.spareAt(reps.last) }
    val stepUp = when {
        latest.size < plannedSets -> null
        spare.all { it != null && it >= targetRepsLeft.last } && !isAtTop -> SuggestionReason.TooEasy
        !isAtTop || spare.any { it != null && it < targetRepsLeft.first } -> null
        spare.last() == null -> return Suggestion(weight, reps.last, SuggestionReason.EffortUnknown)
        else -> SuggestionReason.ReachedTop
    }
    if (stepUp != null) {
        val heavier = nextLoadable(weight, kind, gym)
        return if (heavier != null) {
            Suggestion(heavier, reps.first, stepUp)
        } else {
            Suggestion(weight, reps.last, SuggestionReason.AtEquipmentLimit)
        }
    }

    val oneMore = (latest.minOf { it.reps } + 1).coerceAtMost(reps.last)
    return Suggestion(weight, oneMore, SuggestionReason.InsideRange)
}

/**
 * How many reps would have been left after [top] of them, or null when nobody knows. Reps done beyond [top] are
 * proof enough on their own, and a set to failure had none left.
 */
private fun WorkoutSet.spareAt(top: Int): Int? {
    val left = if (type == SetType.Failure) 0 else repsLeft
    return when {
        left != null -> reps + left - top
        reps > top -> reps - top
        else -> null
    }
}

private fun List<WorkoutSet>.missed(reps: IntRange): Boolean = any { it.reps < reps.first }
