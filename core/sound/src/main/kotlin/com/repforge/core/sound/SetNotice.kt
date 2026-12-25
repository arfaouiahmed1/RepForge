package com.repforge.core.sound

import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import java.time.Instant

/** The set a notification is about: the one being done, or the one after a rest. */
data class SetCard(
    val exercise: String,
    val weight: Weight,
    val unit: WeightUnit,
    val reps: Int,
    val setsDone: Int,
    val sets: Int,
)

/** Keeps the workout in view outside the app, one notification at a time. */
interface SetNotice {
    /** The set to do now. Ends a rest that was showing. */
    fun showSet(set: SetCard)

    /** Counts down, and rings when it is over if the app is not on screen then. Calling it again moves the end. */
    fun showRest(endsAt: Instant, next: SetCard)

    fun clear()
}
