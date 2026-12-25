package com.repforge.core.sound

import com.repforge.core.model.Weight
import kotlin.random.Random

internal enum class PlateBand(val from: Weight, val to: Weight) {
    Light(Weight.Zero, Weight.kg(5.0)),
    Medium(Weight.kg(5.0), Weight.kg(15.0)),
    Heavy(Weight.kg(15.0), Weight.kg(25.0)),
    ;

    companion object {
        fun of(weight: Weight) = when {
            weight >= Heavy.from -> Heavy
            weight >= Medium.from -> Medium
            else -> Light
        }
    }
}

private const val RATE_SPREAD = 0.05f

/**
 * Playback rate that sets apart plates sharing a band: above 1 at the light end of it, below 1 at the heavy
 * end, so the heavier plate always rings lower than its neighbour.
 */
internal fun plateRate(weight: Weight): Float {
    val band = PlateBand.of(weight)
    val position = (weight - band.from).grams.toFloat() / (band.to - band.from).grams
    return 1f + RATE_SPREAD * (1f - 2f * position.coerceIn(0f, 1f))
}

private val HEAVIEST = PlateBand.Heavy.to

/** A plate coming off has one set of takes, so its whole range is told apart by rate alone. */
internal fun plateOffRate(weight: Weight): Float {
    val position = weight.grams.toFloat() / HEAVIEST.grams
    return 1.15f - 0.25f * position.coerceIn(0f, 1f)
}

/** Picks which take to play, never the one that was heard last for the same sound. */
internal class TakePicker(private val random: Random = Random.Default) {
    private val last = mutableMapOf<Any, Int>()

    fun next(key: Any, count: Int): Int {
        val previous = last[key]
        val take =
            when {
                count == 1 -> 0
                previous == null -> random.nextInt(count)
                else -> random.nextInt(count - 1).let { if (it >= previous) it + 1 else it }
            }
        last[key] = take
        return take
    }
}
