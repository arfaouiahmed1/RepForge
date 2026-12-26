package com.repforge.core.health

import com.repforge.core.model.Workout

/** Feature-scoped Health Connect permission sets so adding reads never breaks workout sharing. */
enum class HealthScope { WriteWorkouts, }

/** Shares finished workouts with Health Connect, only after the lifter turned it on. */
interface HealthLink {
    /** False when Health Connect is missing or too old on this phone. */
    val isAvailable: Boolean

    /** Permissions required to write finished workouts. Kept separate from future read scopes. */
    val writeWorkoutPermissions: Set<String>
        get() = permissions

    /** What to ask for with Health Connect's own permission screen for workout sharing. */
    val permissions: Set<String>

    suspend fun isAllowed(): Boolean

    suspend fun isAllowed(scope: HealthScope): Boolean = isAllowed()

    /** Writes a finished workout. The same workout again replaces it. False if it could not be written. */
    suspend fun write(workout: Workout): Boolean

    suspend fun delete(workoutId: String): Boolean
}
