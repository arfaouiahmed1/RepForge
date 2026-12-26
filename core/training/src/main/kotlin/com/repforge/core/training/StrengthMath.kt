package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.LoadType
import com.repforge.core.model.Muscle
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutSet
import kotlin.math.roundToInt

/** The estimate drifts above this many reps, so say so next to it. */
const val MAX_RELIABLE_REPS = 10

/** Above this it is a guess about endurance, not strength. */
private const val MAX_ESTIMATED_REPS = 15

private const val EPLEY_DIVISOR = 30
private const val HELPER_SHARE = 0.5

/**
 * Epley (1985): load * (1 + reps / 30). A single rep returns the load itself. Up to ten reps it agrees with the other
 * common formulas; above that it is the careful one, since Brzycki's grows without end.
 */
fun estimatedMax(load: Weight, reps: Int): Weight {
    require(reps >= 1) { "reps must be at least 1, got $reps" }
    require(load > Weight.Zero) { "load must be positive, got ${load.grams} g" }
    if (reps == 1) return load
    return Weight((load.grams * (1 + reps.toDouble() / EPLEY_DIVISOR)).roundToInt())
}

/**
 * Estimates a one-rep max accounting for [repsLeft] (RIR) using Epley on effective reps to failure.
 * Keeps effort shifts from looking like strength swings.
 */
fun effortAdjustedMax(load: Weight, reps: Int, repsLeft: Int): Weight {
    require(repsLeft >= 0) { "repsLeft cannot be negative, got $repsLeft" }
    return estimatedMax(load, reps + repsLeft)
}

/** Expected weight for common rep counts derived from [oneRepMax] via inverse Epley. */
fun repMaxTable(oneRepMax: Weight, repCounts: List<Int> = listOf(1, 3, 5, 8, 10, 12)): List<Pair<Int, Weight>> {
    require(oneRepMax > Weight.Zero) { "oneRepMax must be positive, got ${oneRepMax.grams} g" }
    return repCounts.map { reps ->
        require(reps >= 1) { "reps must be at least 1, got $reps" }
        val weight = if (reps == 1) {
            oneRepMax
        } else {
            Weight((oneRepMax.grams / (1 + reps.toDouble() / EPLEY_DIVISOR)).roundToInt())
        }
        reps to weight
    }
}

/** Null when the set says nothing useful about strength. */
fun WorkoutSet.estimatedMax(kind: EquipmentKind, bodyWeight: Weight?): Weight? {
    if (!isWorkingSet() || reps !in 1..MAX_ESTIMATED_REPS) return null
    val load =
        if (kind == EquipmentKind.BodyWeight) {
            if (bodyWeight == null) return null
            bodyWeight + weight
        } else {
            weight
        }
    return if (load > Weight.Zero) estimatedMax(load, reps) else null
}

/** Weight moved in the set using [exercise]'s [LoadType] (avoids doubling single-dumbbell lifts). */
fun WorkoutSet.tonnage(exercise: Exercise, bodyWeight: Weight?): Weight {
    if (type == SetType.WarmUp) return Weight.Zero
    val load =
        when (exercise.loadType) {
            LoadType.Pair -> Math.multiplyExact(weight.grams, 2)
            LoadType.Added -> Math.addExact(weight.grams, bodyWeight?.grams ?: 0)
            LoadType.Assisted -> (bodyWeight?.grams ?: 0).minus(weight.grams).coerceAtLeast(0)
            LoadType.Band, LoadType.None -> 0
            LoadType.PerSide, LoadType.Single, LoadType.Stack -> weight.grams
        }
    return Weight(Math.multiplyExact(load, reps))
}

/** Weight moved in the set. An unknown body weight leaves only the added weight. */
fun WorkoutSet.tonnage(kind: EquipmentKind, bodyWeight: Weight?): Weight {
    if (type == SetType.WarmUp) return Weight.Zero
    val load =
        when (kind) {
            EquipmentKind.Dumbbell -> Math.multiplyExact(weight.grams, 2)
            EquipmentKind.BodyWeight -> Math.addExact(weight.grams, bodyWeight?.grams ?: 0)
            EquipmentKind.Barbell, EquipmentKind.Stack -> weight.grams
        }
    return Weight(Math.multiplyExact(load, reps))
}

fun Workout.tonnage(): Weight {
    var grams = 0
    for (lift in lifts) {
        for (set in lift.sets) {
            grams = Math.addExact(grams, set.tonnage(lift.exercise.kind, bodyWeight).grams)
        }
    }
    return Weight(grams)
}

/** The first session only sets the baseline, so it is never a new best. */
fun isNewBest(candidate: Weight, earlier: List<Weight>): Boolean =
    earlier.isNotEmpty() && earlier.all { candidate > it }

fun setsPerMuscle(workouts: List<Workout>): Map<Muscle, Double> {
    val totals = mutableMapOf<Muscle, Double>()
    for (lift in workouts.flatMap { it.lifts }) {
        val sets = lift.sets.count { it.type != SetType.WarmUp }
        if (sets == 0) continue
        val main = lift.exercise.muscle
        totals[main] = (totals[main] ?: 0.0) + sets
        for (helper in lift.exercise.helpers - main) {
            totals[helper] = (totals[helper] ?: 0.0) + sets * HELPER_SHARE
        }
    }
    return totals
}

/** Sets done in earnest: warm-ups and drop sets say little about what to lift next. */
internal fun WorkoutSet.isWorkingSet(): Boolean = type == SetType.Working || type == SetType.Failure
