package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Gym
import com.repforge.core.model.Weight
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet

private const val DROP_TO_PERCENT = 90

enum class SuggestionReason { NoHistory, ReachedTop, InsideRange, MissedTwice, MissedOnce, AtEquipmentLimit }

data class Suggestion(val weight: Weight?, val reps: Int, val reason: SuggestionReason)

/**
 * [sessions] holds the finished sets of this exercise, newest session first.
 *
 * Only working and failure sets count, and a session without any is skipped. The suggestion starts from the
 * heaviest of them. A set below the range makes its session a miss, whatever weight the session before used.
 */
fun suggestNext(
    sessions: List<WorkoutLift>,
    reps: IntRange,
    targetRepsLeft: Int,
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

    val reachedTop =
        latest.size >= plannedSets &&
            latest.all { it.reps >= reps.last && (it.repsLeft == null || it.repsLeft >= targetRepsLeft) }
    if (reachedTop) {
        val heavier = nextLoadable(weight, kind, gym)
        return if (heavier != null) {
            Suggestion(heavier, reps.first, SuggestionReason.ReachedTop)
        } else {
            Suggestion(weight, reps.last, SuggestionReason.AtEquipmentLimit)
        }
    }

    val oneMore = (latest.minOf { it.reps } + 1).coerceAtMost(reps.last)
    return Suggestion(weight, oneMore, SuggestionReason.InsideRange)
}

private fun List<WorkoutSet>.missed(reps: IntRange): Boolean = any { it.reps < reps.first }
