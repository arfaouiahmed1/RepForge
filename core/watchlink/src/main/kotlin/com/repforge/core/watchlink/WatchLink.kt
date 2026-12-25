package com.repforge.core.watchlink

import com.repforge.core.model.Gym
import com.repforge.core.model.PlanDay
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** Everything the watch needs to run a workout alone. */
data class WatchPlan(
    val days: List<PlanDay>,
    /** When each day was last trained, by day id. The watch works out from it which day is next. */
    val trained: Map<String, LocalDate>,
    /** What to start each exercise with, by exercise id. Missing when it was never done. */
    val starts: Map<String, SetStart>,
    val gym: Gym,
    val unit: WeightUnit,
)

data class SetStart(val weight: Weight, val reps: Int)

/** The phone's end. Every call is harmless without a watch or without Play services. */
interface WatchPublisher {
    /** Replaces the plan on the watch. It arrives when the two are next in reach. */
    suspend fun publish(plan: WatchPlan)
}

/** The watch's end. */
interface PhoneLink {
    /** The last plan the phone sent, or null before the first. Available without the phone. */
    val plan: Flow<WatchPlan?>

    /** Hands a finished workout to the phone. Kept until the phone has saved it, however long that takes. */
    suspend fun send(workout: Workout)
}
