package com.repforge.feature.session

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import com.repforge.core.training.LoadResult
import com.repforge.core.training.Loadout
import com.repforge.core.training.SuggestionReason
import com.repforge.core.training.estimatedMax
import com.repforge.core.training.isNewBest
import com.repforge.core.training.loadBar
import com.repforge.core.training.suggestNext

/** The next set as it stands on screen. [perSide] is empty for anything but a barbell. */
internal data class Draft(val weight: Weight, val reps: Int, val perSide: List<Weight>, val reason: SuggestionReason?)

internal data class Best(val lift: WorkoutLift, val set: WorkoutSet, val max: Weight, val previous: Weight)

internal val WorkoutLift.hasSetsLeft: Boolean get() = sets.size < plannedSets

/** [pinnedId] is where the lifter moved to; it holds only while that lift has sets left. */
internal fun Workout.currentLift(pinnedId: String?): WorkoutLift? =
    lifts.firstOrNull { it.id == pinnedId && it.hasSetsLeft } ?: lifts.firstOrNull { it.hasSetsLeft }

internal fun Workout.liftAfter(lift: WorkoutLift): WorkoutLift? =
    lifts.dropWhile { it.id != lift.id }.drop(1).firstOrNull { it.hasSetsLeft }

internal fun Workout.newestSet(): Pair<WorkoutLift, WorkoutSet>? =
    lifts.flatMap { lift -> lift.sets.map { lift to it } }.maxByOrNull { it.second.completedAt }

/** This exercise in finished workouts, newest first. */
internal fun List<Workout>.sessionsOf(exerciseId: String): List<WorkoutLift> =
    flatMap { workout -> workout.lifts.filter { it.exercise.id == exerciseId } }

private val WorkoutSet.isWorking: Boolean get() = type == SetType.Working || type == SetType.Failure

internal fun lastTime(sessions: List<WorkoutLift>): PastSet? = sessions.firstNotNullOfOrNull { session ->
    session.sets
        .filter { it.isWorking }
        .maxWithOrNull(compareBy<WorkoutSet> { it.weight }.thenBy { it.reps })
        ?.let { PastSet(it.weight, it.reps) }
}

/** The plates for [target], or for the nearest load below it, or above it when nothing is below. */
private fun nearestLoad(target: Weight, gym: Gym): Loadout = when (val result = loadBar(target, gym)) {
    is LoadResult.Exact -> result.loadout
    is LoadResult.Between -> result.below ?: result.above ?: Loadout(gym.bar, emptyList())
}

private fun startingWeight(kind: EquipmentKind, gym: Gym): Weight = when (kind) {
    EquipmentKind.Barbell -> gym.bar
    EquipmentKind.Dumbbell -> gym.dumbbells.minOrNull() ?: Weight.Zero
    EquipmentKind.Stack -> gym.stackStep
    EquipmentKind.BodyWeight -> Weight.Zero
}

/** [weight], [reps] and [plates] are what the lifter chose; anything null is worked out from the history. */
internal fun draftFor(
    lift: WorkoutLift,
    sessions: List<WorkoutLift>,
    gym: Gym,
    suggest: Boolean,
    weight: Weight?,
    reps: Int?,
    plates: List<Weight>?,
): Draft {
    val kind = lift.exercise.kind
    val logged = lift.sets.lastOrNull()
    val suggestion = if (suggest && logged == null) {
        suggestNext(sessions, lift.reps, lift.targetRepsLeft, lift.plannedSets, kind, gym)
    } else {
        null
    }
    val suggested = suggestion?.weight
    val lastUsed = sessions.firstNotNullOfOrNull { session -> session.sets.lastOrNull { it.isWorking } }
    val wantedWeight = weight ?: logged?.weight ?: suggested ?: lastUsed?.weight ?: startingWeight(kind, gym)
    val wantedReps = reps ?: logged?.reps ?: suggestion?.takeIf { suggested != null }?.reps
        ?: lastUsed?.reps?.takeIf { !suggest } ?: lift.reps.first
    val perSide = if (kind == EquipmentKind.Barbell) plates ?: nearestLoad(wantedWeight, gym).perSide else emptyList()
    val shownWeight = if (kind == EquipmentKind.Barbell) Loadout(gym.bar, perSide).total else wantedWeight
    val asSuggested = suggestion != null &&
        suggested != null &&
        suggestion.reps == wantedReps &&
        shownWeight == if (kind == EquipmentKind.Barbell) nearestLoad(suggested, gym).total else suggested
    return Draft(shownWeight, wantedReps, perSide, suggestion?.reason?.takeIf { asSuggested })
}

/**
 * The newest set, if it beat every earlier one of its exercise. Without a finished workout to compare
 * against there is nothing to beat.
 */
internal fun newBest(workout: Workout, history: List<Workout>): Best? {
    val (lift, set) = workout.newestSet() ?: return null
    val exercise: Exercise = lift.exercise
    val max = set.estimatedMax(exercise.kind, workout.bodyWeight) ?: return null
    val finished = history.flatMap { past ->
        past.lifts
            .filter { it.exercise.id == exercise.id }
            .flatMap { it.sets }
            .mapNotNull { it.estimatedMax(exercise.kind, past.bodyWeight) }
    }
    if (finished.isEmpty()) return null
    val today = workout.lifts
        .filter { it.exercise.id == exercise.id }
        .flatMap { it.sets }
        .filter { it.id != set.id }
        .mapNotNull { it.estimatedMax(exercise.kind, workout.bodyWeight) }
    val earlier = finished + today
    return if (isNewBest(max, earlier)) Best(lift, set, max, earlier.max()) else null
}

/** Same main muscle first, then whatever shares a helper muscle, leaving out what the workout already has. */
internal fun swapOptions(lift: WorkoutLift, workout: Workout, exercises: List<Exercise>): List<Exercise> {
    if (lift.sets.isNotEmpty()) return emptyList()
    val used = workout.lifts.map { it.exercise.id }.toSet()
    val (sameMuscle, others) = exercises.filter { it.id !in used }.partition { it.muscle == lift.exercise.muscle }
    return sameMuscle + others.filter { other -> other.helpers.any { it in lift.exercise.helpers } }
}
