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
    /** Every lift of the workout in order, for the bar that shows how far through it is. */
    val lifts: List<LiftSets> = emptyList(),
)

/** One lift of the workout, counted in sets. */
data class LiftSets(val done: Int, val planned: Int)

/** Keeps the workout in view outside the app, one notification at a time. */
interface SetNotice {
    /** The set to do now. Ends a rest that was showing. */
    fun showSet(set: SetCard)

    /** Counts down and sets the alarm for the end. Calling it again moves the end. */
    fun showRest(endsAt: Instant, next: SetCard)

    /** The end of a rest without the countdown, for a lifter who swiped that away. */
    fun setAlarm(endsAt: Instant, next: SetCard)

    /** Rings: the rest is over and [next] is up. */
    fun showOver(next: SetCard)

    fun clear()
}
