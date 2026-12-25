package com.repforge.core.training

import com.repforge.core.model.Gym
import com.repforge.core.model.PlatePair
import com.repforge.core.model.Weight
import kotlin.math.abs

/**
 * How far apart two totals may be and still be the same load. Pound weights are stored as rounded grams, so a
 * typed total and the sum of its plates differ by up to half a gram per part: 25 g covers more than twenty
 * plates a side. Real neighbouring loads are at least a pair of the smallest plates apart, hundreds of grams.
 */
internal const val LOAD_TOLERANCE_GRAMS = 25

/** Plates on one side of the bar, heaviest first. */
data class Loadout(val bar: Weight, val perSide: List<Weight>) {
    val total: Weight get() = bar + Weight(perSide.sumOf { it.grams }) * 2
}

sealed interface LoadResult {
    data class Exact(val loadout: Loadout) : LoadResult

    /** Nearest loadable below and above; null when there is none on that side. */
    data class Between(val below: Loadout?, val above: Loadout?) : LoadResult
}

fun loadBar(target: Weight, gym: Gym): LoadResult {
    val onBar = target.grams - gym.bar.grams
    // The lightest load above the target overshoots it by less than one plate.
    val limit = onBar / 2 + gym.largestPlateGrams() + LOAD_TOLERANCE_GRAMS
    val sides = plateSums(gym.plates, copiesPerPair = 1, limit = maxOf(0, limit))

    val exact =
        sides
            .filterKeys { abs(it * 2 - onBar) <= LOAD_TOLERANCE_GRAMS }
            .values
            .minWithOrNull(fewestThenHeaviest)
    if (exact != null) return LoadResult.Exact(Loadout(gym.bar, exact))

    val below = sides.keys.filter { it * 2 < onBar }.maxOrNull()
    val above = sides.keys.filter { it * 2 > onBar }.minOrNull()
    return LoadResult.Between(
        below = below?.let { Loadout(gym.bar, sides.getValue(it)) },
        above = above?.let { Loadout(gym.bar, sides.getValue(it)) },
    )
}

internal fun Gym.largestPlateGrams(): Int = plates.maxOfOrNull { it.weight.grams } ?: 0

private val fewestThenHeaviest =
    Comparator<List<Weight>> { first, second ->
        if (first.size != second.size) {
            first.size.compareTo(second.size)
        } else {
            val differing = first.indices.firstOrNull { first[it] != second[it] }
            if (differing == null) 0 else second[differing].compareTo(first[differing])
        }
    }

/**
 * Every sum of plates up to [limit] grams, each with the best way to make it, plates heaviest first. Taking the
 * heaviest plate that fits is not enough: with one 20 and two 15s, a side of 30 needs the 15s.
 */
internal fun plateSums(plates: List<PlatePair>, copiesPerPair: Int, limit: Int): Map<Int, List<Weight>> {
    var sums: Map<Int, List<Weight>> = mapOf(0 to emptyList())
    for (plate in plates.filter { it.weight > Weight.Zero }.sortedByDescending { it.weight }) {
        val extended = HashMap(sums)
        for ((sum, used) in sums) {
            val fitting = minOf(plate.pairs * copiesPerPair, (limit - sum) / plate.weight.grams)
            var total = sum
            var loaded = used
            repeat(fitting) {
                total += plate.weight.grams
                loaded = loaded + plate.weight
                val current = extended[total]
                if (current == null || fewestThenHeaviest.compare(loaded, current) < 0) extended[total] = loaded
            }
        }
        sums = extended
    }
    return sums
}
