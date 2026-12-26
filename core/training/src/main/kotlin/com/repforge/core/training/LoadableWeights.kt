package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Gym
import com.repforge.core.model.Weight
import kotlin.math.abs

/** The smallest loadable weight strictly heavier than [from], or null at the top of the equipment. */
fun nextLoadable(from: Weight, kind: EquipmentKind, gym: Gym): Weight? =
    lightestLoadable(from.grams + LOAD_TOLERANCE_GRAMS + 1, kind, gym)

/** The heaviest loadable weight strictly lighter than [from], or null at the bottom of the equipment. */
fun previousLoadable(from: Weight, kind: EquipmentKind, gym: Gym): Weight? =
    heaviestLoadable(from.grams - LOAD_TOLERANCE_GRAMS - 1, kind, gym)

/** What to load the first time, before there is anything to go by. */
fun startingWeight(kind: EquipmentKind, gym: Gym): Weight = when (kind) {
    EquipmentKind.Barbell -> gym.bar
    EquipmentKind.Dumbbell -> gym.dumbbells.minOrNull() ?: Weight.Zero
    EquipmentKind.Stack -> gym.stackStep
    EquipmentKind.BodyWeight -> Weight.Zero
}

internal fun lightestLoadable(atLeast: Int, kind: EquipmentKind, gym: Gym): Weight? =
    loadableWeights(kind, gym, searchUpTo = atLeast + gym.largestPlateGrams() * 2)
        .filter { it.grams >= atLeast }
        .minOrNull()

internal fun heaviestLoadable(atMost: Int, kind: EquipmentKind, gym: Gym): Weight? =
    loadableWeights(kind, gym, searchUpTo = atMost)
        .filter { it.grams <= atMost }
        .maxOrNull()

/** Loads of this kind. Plate combinations are only searched up to [searchUpTo] grams. */
private fun loadableWeights(kind: EquipmentKind, gym: Gym, searchUpTo: Int): List<Weight> = when (kind) {
    EquipmentKind.Barbell -> {
        val perSide = maxOf(0, (searchUpTo - gym.bar.grams) / 2)
        plateSums(gym.plates, copiesPerPair = 1, limit = perSide).keys.map { gym.bar + Weight(it) * 2 }
    }

    EquipmentKind.Dumbbell -> gym.dumbbells

    EquipmentKind.Stack -> stackWeights(gym)

    // A belt has no sides, so both plates of a pair can hang from it.
    EquipmentKind.BodyWeight ->
        plateSums(gym.plates, copiesPerPair = 2, limit = maxOf(0, searchUpTo)).keys.map { Weight(it) }
}

private fun stackWeights(gym: Gym): List<Weight> {
    if (gym.stackStep <= Weight.Zero) return emptyList()
    // Rounded pound steps can add up to a few grams more than the rounded maximum.
    val steps = (gym.stackMax.grams + LOAD_TOLERANCE_GRAMS) / gym.stackStep.grams
    val pinned = (1..steps).map { gym.stackStep * it }
    val addOn = gym.stackAddOn ?: return pinned
    return pinned + pinned.map { it + addOn }
}

/** A drop set takes about a fifth off. Null when nothing lighter than [from] can be loaded. */
fun dropWeight(from: Weight, kind: EquipmentKind, gym: Gym): Weight? {
    val wanted = from.grams * DROP_KEEPS_OF_FIVE / FIFTHS
    return listOfNotNull(heaviestLoadable(wanted, kind, gym), lightestLoadable(wanted, kind, gym))
        .filter { it < from }
        .minByOrNull { abs(it.grams - wanted) }
}

private const val FIFTHS = 5
private const val DROP_KEEPS_OF_FIVE = 4
