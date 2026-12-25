package com.repforge.core.health

import com.repforge.core.model.Workout

/** Shares finished workouts with Health Connect, only after the lifter turned it on. */
interface HealthLink {
    /** False when Health Connect is missing or too old on this phone. */
    val isAvailable: Boolean

    /** What to ask for with Health Connect's own permission screen. */
    val permissions: Set<String>

    suspend fun isAllowed(): Boolean

    /** Writes a finished workout. The same workout again replaces it. False if it could not be written. */
    suspend fun write(workout: Workout): Boolean

    suspend fun delete(workoutId: String): Boolean
}
