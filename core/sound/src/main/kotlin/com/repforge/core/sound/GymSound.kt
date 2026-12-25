package com.repforge.core.sound

import com.repforge.core.model.Weight

/** Something that happens to a piece of equipment, or to the rest timer. */
sealed interface GymSound {
    data class PlateOn(val weight: Weight) : GymSound

    data class PlateOff(val weight: Weight) : GymSound

    data object Dumbbell : GymSound

    data object Pin : GymSound

    data object Chain : GymSound

    data object Rack : GymSound

    data object RestOver : GymSound
}
