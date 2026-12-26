package com.repforge.core.model

import java.time.Duration
import java.time.Instant

enum class SessionPhase { Load, Lifting, NewBest, Resting, LastSet, Summary }

/** Where the lifter is in the running workout. The logged sets themselves are in the [Workout]. */
data class LiveSession(
    val workoutId: String,
    val phase: SessionPhase = SessionPhase.Load,
    /** The lift the lifter moved to, or null for the first one with sets left. */
    val liftId: String? = null,
    val setType: SetType = SetType.Working,
    /** This and the next two are what the lifter chose for the coming set; null is worked out from the log. */
    val weight: Weight? = null,
    val reps: Int? = null,
    /** Plates on one side of the bar. */
    val plates: List<Weight>? = null,
    /** When the set under way began. */
    val setStartedAt: Instant? = null,
    /** Set while a rest runs, also behind the screen for a new best. */
    val rest: Rest? = null,
    /** The lifter swiped the notification of this workout away, so it stays away. */
    val isNoticeDismissed: Boolean = false,
)

data class Rest(
    val endsAt: Instant,
    val total: Duration,
    /** The lifter has been told that it is over, which must happen only once. */
    val hasRung: Boolean = false,
)
