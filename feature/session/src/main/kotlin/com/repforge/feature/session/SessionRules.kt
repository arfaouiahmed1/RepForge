package com.repforge.feature.session

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.LiveSession
import com.repforge.core.model.Rest
import com.repforge.core.model.SessionPhase
import com.repforge.core.model.SetType
import com.repforge.core.model.Settings
import com.repforge.core.model.SuggestedSet
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import com.repforge.core.sound.LiftSets
import com.repforge.core.sound.SetCard
import com.repforge.core.training.LoadResult
import com.repforge.core.training.Loadout
import com.repforge.core.training.MAX_RELIABLE_REPS
import com.repforge.core.training.SuggestionReason
import com.repforge.core.training.currentLift
import com.repforge.core.training.dropWeight
import com.repforge.core.training.estimatedMax
import com.repforge.core.training.hasSetsLeft
import com.repforge.core.training.isNewBest
import com.repforge.core.training.loadBar
import com.repforge.core.training.newestSet
import com.repforge.core.training.setsDone
import com.repforge.core.training.startingWeight
import com.repforge.core.training.suggestNext
import java.time.Duration
import java.time.Instant

/** The next set as it stands on screen. [perSide] is empty for anything but a barbell. */
internal data class Draft(
    val weight: Weight,
    val reps: Int,
    val perSide: List<Weight>,
    /** What the history asks for, whether or not the lifter went with it. */
    val suggested: SuggestedSet?,
    /** Why, as long as the lifter goes with it. */
    val reason: SuggestionReason?,
)

internal data class Best(val lift: WorkoutLift, val set: WorkoutSet, val max: Weight, val previous: Weight)

internal fun Workout.liftAfter(lift: WorkoutLift): WorkoutLift? =
    lifts.dropWhile { it.id != lift.id }.drop(1).firstOrNull { it.hasSetsLeft }

/** This exercise in finished workouts, newest first. */
internal fun List<Workout>.sessionsOf(exerciseId: String): List<WorkoutLift> =
    flatMap { workout -> workout.lifts.filter { it.exercise.id == exerciseId } }

internal val WorkoutSet.isWorking: Boolean get() = type == SetType.Working || type == SetType.Failure

internal fun lastTime(sessions: List<WorkoutLift>): PastSet? = sessions.firstNotNullOfOrNull { session ->
    session.sets
        .filter { it.isWorking }
        .maxWithOrNull(compareBy<WorkoutSet> { it.weight }.thenBy { it.reps })
        ?.let { PastSet(it.weight, it.reps) }
}

/** The plates for [target], or for the nearest load below it, or above it when nothing is below. */
private fun nearestLoad(target: Weight, gym: Gym): Loadout = when (val result = loadBar(target, gym)) {
    is LoadResult.Exact -> result.loadout
    is LoadResult.Between -> result.below ?: result.above ?: Loadout(gym.bar, emptyList())
}

/** What the lifter chose in [session], and for the rest what the log and the history say. */
internal fun draftFor(
    lift: WorkoutLift,
    session: LiveSession,
    history: List<Workout>,
    gym: Gym,
    settings: Settings,
): Draft {
    val kind = lift.exercise.kind
    val sessions = history.sessionsOf(lift.exercise.id)
    val isWarmUp = session.setType == SetType.WarmUp
    val worked = lift.sets.lastOrNull { it.isWorking }
    val logged = lift.sets.lastOrNull { it.type == session.setType } ?: worked.takeIf { !isWarmUp }
    val suggestion = if (settings.suggestWeights && !isWarmUp && worked == null) {
        suggestNext(sessions, lift.reps, lift.targetRepsLeft, lift.plannedSets, kind, gym)
    } else {
        null
    }
    val suggested = suggestion?.weight?.let {
        SuggestedSet(if (kind == EquipmentKind.Barbell) nearestLoad(it, gym).total else it, suggestion.reps)
    }
    // A first warm-up starts light, whatever the lifter usually works with.
    val lastUsed = if (isWarmUp) null else sessions.firstNotNullOfOrNull { it.sets.lastOrNull(WorkoutSet::isWorking) }
    val wantedWeight = session.weight ?: logged?.weight ?: suggested?.weight ?: lastUsed?.weight
        ?: startingWeight(kind, gym)
    val wantedReps = session.reps ?: logged?.reps ?: suggested?.reps
        ?: lastUsed?.reps?.takeIf { !settings.suggestWeights } ?: lift.reps.first
    val perSide = if (kind == EquipmentKind.Barbell) {
        session.plates ?: nearestLoad(wantedWeight, gym).perSide
    } else {
        emptyList()
    }
    val weight = if (kind == EquipmentKind.Barbell) Loadout(gym.bar, perSide).total else wantedWeight
    val isAsSuggested = suggested == SuggestedSet(weight, wantedReps)
    return Draft(weight, wantedReps, perSide, suggested, suggestion?.reason?.takeIf { isAsSuggested })
}

internal fun LiveSession.withoutDraft() = copy(weight = null, reps = null, plates = null)

/** The rest is over, and the next set is up unless another screen is still in front of it. */
internal fun LiveSession.withoutRest() = copy(
    phase = if (phase == SessionPhase.Resting) SessionPhase.Load else phase,
    rest = null,
)

internal fun restAfter(set: WorkoutSet, lift: WorkoutLift) = Rest(
    endsAt = set.completedAt.plusSeconds(lift.restSeconds.toLong()),
    total = Duration.ofSeconds(lift.restSeconds.toLong()),
)

/** What a drop set after [set] would load. A warm-up has nothing to drop from. */
internal fun dropFrom(set: WorkoutSet, lift: WorkoutLift, gym: Gym): Weight? =
    if (set.type == SetType.WarmUp) null else dropWeight(set.weight, lift.exercise.kind, gym)

/** When the least rest after [set] has passed, or null for a lift that has only one length of rest. */
internal fun readyAfter(set: WorkoutSet, lift: WorkoutLift): Instant? =
    lift.minRestSeconds?.takeIf { it < lift.restSeconds }?.let { set.completedAt.plusSeconds(it.toLong()) }

/** Picks up a workout with nothing remembered about it: mid-rest if the rest is still running. */
internal fun resumed(workout: Workout, now: Instant): LiveSession {
    val start = LiveSession(workout.id)
    val (lift, set) = workout.newestSet() ?: return start
    val next = workout.currentLift(lift.id) ?: return start
    val rest = restAfter(set, lift)
    return if (rest.endsAt > now) start.copy(phase = SessionPhase.Resting, liftId = next.id, rest = rest) else start
}

/** The next set as the notification shows it, or null once the plan is done. */
internal fun setCard(
    workout: Workout,
    session: LiveSession,
    history: List<Workout>,
    gym: Gym,
    settings: Settings,
): SetCard? {
    val lift = workout.currentLift(session.liftId) ?: return null
    val draft = draftFor(lift, session, history, gym, settings)
    return SetCard(
        exercise = lift.exercise.name,
        weight = draft.weight,
        unit = settings.unit,
        reps = draft.reps,
        setsDone = lift.setsDone,
        sets = lift.plannedSets,
        lifts = workout.lifts.map { LiftSets(done = it.setsDone, planned = it.plannedSets) },
    )
}

/**
 * The newest set, if it beat every earlier one of its exercise. Without a finished workout to compare
 * against there is nothing to beat. A set above ten reps gives only a rough max, which must not outshine a sharp one.
 */
internal fun newBest(workout: Workout, history: List<Workout>): Best? {
    val (lift, set) = workout.newestSet() ?: return null
    val exercise: Exercise = lift.exercise
    val max = set.estimatedMax(exercise.kind, workout.bodyWeight) ?: return null
    if (set.reps > MAX_RELIABLE_REPS && history.sessionsOf(exercise.id).any { it.hasSharpMax() }) return null
    val finished = history.flatMap { past ->
        past.lifts
            .filter { it.exercise.id == exercise.id }
            .flatMap { it.sets }
            .mapNotNull { it.estimatedMax(exercise.kind, past.bodyWeight) }
    }
    if (finished.isEmpty()) return null
    val today = workout.lifts
        .filter { it.exercise.id == exercise.id }
        .flatMap { it.sets }
        .filter { it.id != set.id }
        .mapNotNull { it.estimatedMax(exercise.kind, workout.bodyWeight) }
    val earlier = finished + today
    return if (isNewBest(max, earlier)) Best(lift, set, max, earlier.max()) else null
}

private fun WorkoutLift.hasSharpMax() = sets.any { it.isWorking && it.reps <= MAX_RELIABLE_REPS }

/** Same main muscle first, then whatever shares a helper muscle, leaving out what the workout already has. */
internal fun swapOptions(lift: WorkoutLift, workout: Workout, exercises: List<Exercise>): List<Exercise> {
    if (lift.sets.isNotEmpty()) return emptyList()
    val used = workout.lifts.map { it.exercise.id }.toSet()
    val (sameMuscle, others) = exercises.filter { it.id !in used }.partition { it.muscle == lift.exercise.muscle }
    return sameMuscle + others.filter { other -> other.helpers.any { it in lift.exercise.helpers } }
}

/** Whether the lifter may be doing a set. The notification does not know about the button that starts one. */
internal val LiveSession.isSetUp: Boolean
    get() = when (phase) {
        SessionPhase.Load, SessionPhase.Lifting -> true
        SessionPhase.Resting, SessionPhase.NewBest -> rest?.hasRung == true
        SessionPhase.LastSet, SessionPhase.Summary -> false
    }
