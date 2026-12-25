package com.repforge.core.model

/** Plates of one size; [pairs] is how many can go on, one per side. */
data class PlatePair(val weight: Weight, val pairs: Int)

/** The equipment someone can actually load. */
data class Gym(
    val bar: Weight,
    val plates: List<PlatePair>,
    val dumbbells: List<Weight>,
    val stackStep: Weight,
    val stackMax: Weight,
    /** The small weight that sits on top of a stack for half steps, or null without one. */
    val stackAddOn: Weight?,
)
