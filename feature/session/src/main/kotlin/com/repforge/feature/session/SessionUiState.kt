package com.repforge.feature.session

import com.repforge.core.model.ChangedSet
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import com.repforge.core.training.SuggestionReason
import java.time.Duration
import java.time.Instant

sealed interface SessionUiState {
    /** The last change to a logged set, while it can be taken back. */
    val undo: ChangedSet? get() = null

    /** True when the last storage write failed, until dismissed. */
    val saveError: Boolean get() = false

    data object Loading : SessionUiState

    /** A workout without a plan, before its first lift. */
    data class Empty(
        val workoutName: String,
        val exercises: List<Exercise>,
        override val saveError: Boolean = false,
    ) : SessionUiState

    /** Setting up the next set. */
    data class Load(
        val lift: WorkoutLift,
        val type: SetType,
        val weight: Weight,
        val reps: Int,
        /** Plates on one side, inside out. Empty for anything but a barbell. */
        val perSide: List<Weight>,
        /** The nearest loadable weights, lightest first, without [weight] itself. */
        val lighter: List<Weight>,
        val heavier: List<Weight>,
        val lastTime: PastSet?,
        val reason: SuggestionReason?,
        /** What the exercise can be swapped for. Empty once a set is logged. */
        val swapOptions: List<Exercise>,
        val nextExercise: String?,
        val exercises: List<Exercise>,
        val gym: Gym,
        val unit: WeightUnit,
        val soundOn: Boolean,
        val keepScreenOn: Boolean,
        override val undo: ChangedSet?,
        override val saveError: Boolean = false,
    ) : SessionUiState {
        val exercise: Exercise get() = lift.exercise
    }

    /** The set is under way. */
    data class Lifting(
        val exerciseName: String,
        val kind: EquipmentKind,
        val type: SetType,
        val weight: Weight,
        val reps: Int,
        val setNumber: Int,
        val setsPlanned: Int,
        val unit: WeightUnit,
        val keepScreenOn: Boolean,
        val isOneDumbbell: Boolean = false,
        override val saveError: Boolean = false,
    ) : SessionUiState

    data class Resting(
        val endsAt: Instant,
        val total: Duration,
        /** From then on the next set may start, or null when only [endsAt] counts. */
        val readyAt: Instant?,
        val next: UpNext,
        /** The lift with the newest set, or null when that was taken out again. */
        val doneLift: WorkoutLift?,
        /** What the lifter said about the set just done, or null. */
        val repsLeft: Int?,
        val unit: WeightUnit,
        val keepScreenOn: Boolean,
        val showsNotification: Boolean,
        /** What a drop set would load, or null when one is not on offer. */
        val dropTo: Weight? = null,
        val vibrates: Boolean = false,
        override val undo: ChangedSet?,
        override val saveError: Boolean = false,
    ) : SessionUiState

    /** The plan is done. No rest follows its last set, so this asks what a rest would have asked. */
    data class LastSet(
        val exerciseName: String,
        val set: PastSet,
        val repsLeft: Int?,
        val unit: WeightUnit,
        override val saveError: Boolean = false,
    ) : SessionUiState

    data class NewBest(
        val exerciseName: String,
        val estimatedMax: Weight,
        val previousMax: Weight,
        val weight: Weight,
        val reps: Int,
        val unit: WeightUnit,
        override val saveError: Boolean = false,
    ) : SessionUiState

    data class Summary(
        val workoutName: String,
        val duration: Duration,
        val tonnage: Weight,
        val setCount: Int,
        /** Those with a logged set. */
        val lifts: List<WorkoutLift>,
        /** The plan still has sets left, so the lifter can go back to it. */
        val canContinue: Boolean,
        val exercises: List<Exercise>,
        val unit: WeightUnit,
        val note: String = "",
        val condition: WorkoutCondition? = null,
        override val undo: ChangedSet?,
        override val saveError: Boolean = false,
    ) : SessionUiState {
        /** Warm-up sets alone do not save a workout; show why Save is disabled. */
        val hasOnlyWarmUps: Boolean get() = setCount == 0 && lifts.isNotEmpty()
    }

    /** Saved, discarded, or there was nothing in progress. The screen can be left. */
    data object Closed : SessionUiState
}

data class PastSet(val weight: Weight, val reps: Int)

/** [exerciseName] is null when the next set is of the same exercise. */
data class UpNext(val exerciseName: String?, val weight: Weight, val reps: Int)

interface SessionActions {
    fun addPlate(plate: Weight)

    fun removePlate(index: Int)

    /** Moves to a weight from lighter or heavier. */
    fun setWeight(weight: Weight)

    /** Moves the pin of a stack; the add-on stays as it is. */
    fun movePin(plates: Weight)

    fun toggleAddOn()

    fun setReps(reps: Int)

    fun setType(type: SetType)

    /** Changes the rep range and the reps left of the lift on screen, for this workout. */
    fun setGoal(reps: IntRange, repsLeft: IntRange)

    fun toggleSound()

    fun saveNote(note: String)

    fun swapExercise(exercise: Exercise)

    fun startSet()

    /** Returns from the set to loading, without logging anything. */
    fun changeWeight()

    fun completeSet()

    fun setRepsLeft(repsLeft: Int)

    fun adjustRest(seconds: Int)

    /** The lifter skips the rest, or with [byClock] the countdown on screen has run out. */
    fun endRest(byClock: Boolean)

    fun dismissNewBest()

    fun nextExercise()

    /** One more set of this lift than planned. */
    fun addSet(liftId: String)

    /** Straight after a set: the same lift again, lighter and with no rest. */
    fun dropSet()

    /** Adds a lift to this workout only and moves to it. */
    fun addLift(exercise: Exercise)

    fun correctSet(liftId: String, set: WorkoutSet)

    fun removeSet(liftId: String, set: WorkoutSet)

    fun undoSetChange()

    fun forgetSetChange(change: ChangedSet)

    /** Goes to the summary, whatever is left of the plan. */
    fun reviewWorkout()

    /** Leaves the summary for the sets that are left. */
    fun continueWorkout()

    fun setSummaryNote(note: String)

    fun setSummaryCondition(condition: WorkoutCondition?)

    fun saveWorkout(note: String, condition: WorkoutCondition?)

    fun discardWorkout()

    fun dismissSaveError()
}
