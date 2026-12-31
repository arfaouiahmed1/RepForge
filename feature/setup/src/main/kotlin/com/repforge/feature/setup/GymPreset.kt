package com.repforge.feature.setup

import com.repforge.core.model.Gym
import com.repforge.core.model.PlatePair
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit

/** Common equipment setups a lifter can start from before fine-tuning. */
enum class GymProfile { Commercial, HomeBarbell, DumbbellsOnly }

/** What a gym usually has, per unit. The plates and bars someone can choose from. */
internal enum class GymPreset(
    val unit: WeightUnit,
    private val bars: List<Double>,
    private val plates: List<Double>,
    private val dumbbellStep: Double,
    private val dumbbellMax: Double,
    private val stackStep: Double,
    private val stackMax: Double,
    private val stackAddOn: Double,
) {
    Kilograms(
        unit = WeightUnit.Kilograms,
        bars = listOf(20.0, 15.0, 10.0),
        plates = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25),
        dumbbellStep = 2.0,
        dumbbellMax = 50.0,
        stackStep = 5.0,
        stackMax = 100.0,
        stackAddOn = 2.5,
    ),
    Pounds(
        unit = WeightUnit.Pounds,
        bars = listOf(45.0, 35.0, 15.0),
        plates = listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5),
        dumbbellStep = 5.0,
        dumbbellMax = 100.0,
        stackStep = 10.0,
        stackMax = 200.0,
        stackAddOn = 5.0,
    ),
    ;

    val barWeights: List<Weight> get() = bars.map(::weight)
    val plateWeights: List<Weight> get() = plates.map(::weight)
    val addOn: Weight get() = weight(stackAddOn)
    val dumbbellSpacing: Weight get() = weight(dumbbellStep)
    val stackSpacing: Weight get() = weight(stackStep)

    fun dumbbellsUpTo(max: Weight): List<Weight> {
        val count = ((max.value(unit) + ROUNDING) / dumbbellStep).toInt().coerceAtLeast(1)
        return (1..count).map { weight(it * dumbbellStep) }
    }

    fun gym(): Gym = Gym(
        bar = weight(bars.first()),
        plates = plateWeights.mapIndexed { index, plate -> PlatePair(plate, if (index < 2) 2 else 1) },
        dumbbells = dumbbellsUpTo(weight(dumbbellMax)),
        stackStep = weight(stackStep),
        stackMax = weight(stackMax),
        stackAddOn = addOn,
    )

    fun gym(profile: GymProfile): Gym = when (profile) {
        GymProfile.Commercial -> gym()

        GymProfile.HomeBarbell -> gym().copy(
            dumbbells = emptyList(),
            stackMax = Weight.Zero,
            stackAddOn = null,
        )

        GymProfile.DumbbellsOnly -> gym().copy(
            bar = Weight.Zero,
            plates = emptyList(),
            stackMax = Weight.Zero,
            stackAddOn = null,
        )
    }

    private fun weight(value: Double) = Weight.of(value, unit)

    companion object {
        private const val ROUNDING = 0.01

        fun of(unit: WeightUnit): GymPreset = entries.first { it.unit == unit }

        fun inferProfile(gym: Gym): GymProfile = when {
            gym.plates.none { it.pairs > 0 } && gym.stackMax <= Weight.Zero -> GymProfile.DumbbellsOnly
            gym.dumbbells.isEmpty() && gym.stackMax <= Weight.Zero -> GymProfile.HomeBarbell
            else -> GymProfile.Commercial
        }
    }
}
