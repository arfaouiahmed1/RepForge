package com.repforge.feature.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.ExerciseRepository
import com.repforge.core.data.GymRepository
import com.repforge.core.data.LiveSessionRepository
import com.repforge.core.data.Repositories
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.ChangedSet
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.LiveSession
import com.repforge.core.model.Rest
import com.repforge.core.model.SessionPhase
import com.repforge.core.model.SetType
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import com.repforge.core.model.toPlanned
import com.repforge.core.sound.GymFeedback
import com.repforge.core.sound.GymSound
import com.repforge.core.sound.SetCard
import com.repforge.core.sound.SetNotice
import com.repforge.core.training.currentLift
import com.repforge.core.training.newestSet
import com.repforge.core.training.nextLoadable
import com.repforge.core.training.previousLoadable
import com.repforge.core.training.setsDone
import com.repforge.core.training.tonnage
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val MOST_REPS = 99
private const val NEAREST_WEIGHTS = 2

private const val SETTLE_MILLIS = 400L

private data class Data(
    val workout: Workout?,
    val history: List<Workout>,
    val gym: Gym,
    val settings: Settings,
    val exercises: List<Exercise>,
)

class SessionViewModel(
    exercises: ExerciseRepository,
    gym: GymRepository,
    private val workouts: WorkoutRepository,
    private val liveSession: LiveSessionRepository,
    private val settings: SettingsRepository,
    private val feedback: GymFeedback,
    private val setNotice: SetNotice,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel(),
    SessionActions {
    private val data = MutableStateFlow<Data?>(null)
    private val changedSet = MutableStateFlow<ChangedSet?>(null)
    private val writes = Mutex()

    /** A write is under way that decides what the screen shows next, so input has to wait for it. */
    private var busy = false

    val state: StateFlow<SessionUiState> = combine(data, liveSession.session, changedSet, ::render)
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionUiState.Loading)

    init {
        viewModelScope.launch {
            liveSession.load()
            combine(workouts.active, workouts.history, gym.gym, settings.settings, exercises.exercises, ::Data)
                .collect { new ->
                    new.workout?.let { pickUp(it) }
                    data.value = new
                }
        }
        viewModelScope.launch { showOutside() }
    }

    override fun addPlate(plate: Weight) = changeLoad { data, _, draft ->
        val pairs = data.gym.plates.firstOrNull { it.weight == plate }?.pairs ?: 0
        if (draft.perSide.count { it == plate } >= pairs) return@changeLoad
        setPlates(data.gym, draft.perSide + plate)
        play(GymSound.PlateOn(plate))
    }

    override fun removePlate(index: Int) = changeLoad { data, _, draft ->
        val plate = draft.perSide.getOrNull(index) ?: return@changeLoad
        setPlates(data.gym, draft.perSide.filterIndexed { position, _ -> position != index })
        play(GymSound.PlateOff(plate))
    }

    override fun setWeight(weight: Weight) = changeLoad { _, lift, _ ->
        move { copy(weight = weight, plates = null) }
        play(soundOf(lift.exercise.kind))
    }

    override fun movePin(plates: Weight) = changeLoad { data, _, draft ->
        val gym = data.gym
        if (gym.stackStep <= Weight.Zero) return@changeLoad
        val pinned = plates.coerceIn(gym.stackStep, maxOf(gym.stackStep, gym.stackMax))
        val addOn = gym.stackAddOn?.takeIf { hasAddOn(draft.weight, gym) } ?: Weight.Zero
        setPin(draft.weight, pinned + addOn)
    }

    override fun toggleAddOn() = changeLoad { data, _, draft ->
        val addOn = data.gym.stackAddOn
        if (addOn == null || data.gym.stackStep <= Weight.Zero) return@changeLoad
        val toggled = if (hasAddOn(draft.weight, data.gym)) draft.weight - addOn else draft.weight + addOn
        setPin(draft.weight, maxOf(data.gym.stackStep, toggled))
    }

    override fun setReps(reps: Int) {
        if (isIn(SessionPhase.Load) || isIn(SessionPhase.Lifting)) move { copy(reps = reps.coerceIn(1, MOST_REPS)) }
    }

    override fun setType(type: SetType) {
        if (isIn(SessionPhase.Load)) move { withoutDraft().copy(setType = type) }
    }

    override fun setGoal(reps: IntRange, repsLeft: IntRange) {
        val lift = currentLift() ?: return
        if (!isIn(SessionPhase.Load)) return
        hold {
            workouts.setGoal(lift.id, reps, repsLeft)
            liveSession.update { it?.copy(reps = it.reps?.coerceIn(reps)) }
        }
    }

    override fun toggleSound() {
        write { settings.update { it.copy(metalSounds = !it.metalSounds) } }
    }

    override fun saveNote(note: String) {
        val lift = currentLift() ?: return
        write { workouts.setLiftNote(lift.id, note) }
    }

    override fun swapExercise(exercise: Exercise) {
        val lift = currentLift() ?: return
        if (!isIn(SessionPhase.Load) || lift.sets.isNotEmpty()) return
        hold {
            workouts.swapExercise(lift.id, exercise)
            liveSession.update { it?.withoutDraft() }
        }
    }

    override fun startSet() {
        val lift = currentLift() ?: return
        if (!isIn(SessionPhase.Load)) return
        val now = clock.instant()
        changedSet.value = null
        move { copy(phase = SessionPhase.Lifting, liftId = lift.id, setStartedAt = now) }
        play(soundOf(lift.exercise.kind))
    }

    override fun changeWeight() {
        if (isIn(SessionPhase.Lifting)) move { copy(phase = SessionPhase.Load, setStartedAt = null) }
    }

    override fun completeSet() {
        val data = data.value ?: return
        val session = liveSession.session.value ?: return
        val lift = currentLift() ?: return
        if (!isIn(SessionPhase.Lifting)) return
        val draft = draft(data, lift, session)
        val set = WorkoutSet(
            id = UUID.randomUUID().toString(),
            type = session.setType,
            weight = draft.weight,
            reps = draft.reps,
            repsLeft = null,
            completedAt = clock.instant(),
            startedAt = session.setStartedAt,
            suggested = draft.suggested,
        )
        play(soundOf(lift.exercise.kind))
        hold {
            workouts.saveSet(lift.id, set)
            afterSet(lift, set, draft)
        }
    }

    override fun setRepsLeft(repsLeft: Int) {
        val done = data.value?.workout?.newestSet() ?: return
        if (!isIn(SessionPhase.Resting) && !isIn(SessionPhase.LastSet)) return
        write { workouts.saveSet(done.first.id, done.second.copy(repsLeft = repsLeft)) }
    }

    override fun adjustRest(seconds: Int) {
        if (!isIn(SessionPhase.Resting)) return
        val now = clock.instant()
        move {
            val running = rest ?: return@move this
            val end = maxOf(now, running.endsAt.plusSeconds(seconds.toLong()))
            copy(rest = Rest(end, total = maxOf(running.total, Duration.between(now, end))))
        }
    }

    override fun endRest(byClock: Boolean) {
        if (!isIn(SessionPhase.Resting)) return
        val rest = liveSession.session.value?.rest
        val isOnTime = rest != null && Duration.between(rest.endsAt, clock.instant()).toMillis() < LATE_MILLIS
        // The rest bell is about to ring for this one, and moves on then.
        if (byClock && isOnTime && rest?.hasRung == false) return
        move { withoutRest() }
    }

    override fun dismissNewBest() {
        if (!isIn(SessionPhase.NewBest)) return
        val hasSetsLeft = currentLift() != null
        move {
            copy(
                phase = when {
                    !hasSetsLeft -> SessionPhase.LastSet
                    rest != null -> SessionPhase.Resting
                    else -> SessionPhase.Load
                },
            )
        }
    }

    override fun nextExercise() {
        val workout = data.value?.workout ?: return
        val lift = currentLift() ?: return
        if (!isIn(SessionPhase.Load)) return
        val next = workout.liftAfter(lift)
        if (next == null) {
            reviewWorkout()
        } else {
            move { withoutDraft().copy(liftId = next.id, setType = SetType.Working) }
        }
    }

    override fun addSet(liftId: String) {
        val planned = data.value?.workout?.lifts?.find { it.id == liftId }?.plannedSets ?: return
        if (!busy) {
            hold {
                workouts.addPlannedSet(liftId)
                awaitWorkout { workout -> workout.lifts.any { it.id == liftId && it.plannedSets > planned } }
                goTo(liftId)
            }
        }
    }

    override fun addLift(exercise: Exercise) {
        val workout = data.value?.workout ?: return
        if (!busy) {
            hold {
                val id = workouts.addLift(workout.id, exercise.toPlanned(id = UUID.randomUUID().toString()))
                awaitWorkout { changed -> changed.lifts.any { it.id == id } }
                goTo(id)
            }
        }
    }

    override fun correctSet(liftId: String, set: WorkoutSet) {
        val before = loggedSet(set.id)?.takeIf { it != set } ?: return
        write {
            workouts.saveSet(liftId, set)
            changedSet.value = ChangedSet(liftId, before, isRemoved = false)
        }
    }

    override fun removeSet(liftId: String, set: WorkoutSet) {
        val before = loggedSet(set.id) ?: return
        write {
            workouts.removeSet(set.id)
            changedSet.value = ChangedSet(liftId, before, isRemoved = true)
        }
    }

    override fun undoSetChange() {
        val change = changedSet.value ?: return
        changedSet.value = null
        write { workouts.saveSet(change.liftId, change.before) }
    }

    override fun forgetSetChange(change: ChangedSet) {
        changedSet.compareAndSet(change, null)
    }

    override fun reviewWorkout() {
        if (!busy && data.value?.workout != null) move { copy(phase = SessionPhase.Summary) }
    }

    override fun continueWorkout() {
        if (isIn(SessionPhase.Summary) && currentLift() != null) move { copy(phase = SessionPhase.Load) }
    }

    override fun saveWorkout(note: String, condition: WorkoutCondition?) = end {
        workouts.finish(it.id, note, condition)
    }

    override fun discardWorkout() = end { workouts.discard(it.id) }

    /** Not cleared when this screen closes, because the workout goes on without it. */
    private suspend fun showOutside() {
        var isResting = false
        combine(data.filterNotNull(), liveSession.session, ::notice).distinctUntilChanged().collectLatest { notice ->
            when (notice) {
                null -> setNotice.clear()

                is Notice.Rest -> setNotice.showRest(notice.endsAt, notice.next)

                is Notice.Lift -> {
                    if (isResting) setNotice.clear()
                    // Loading a bar takes many quick taps, and only the last one is worth showing.
                    delay(SETTLE_MILLIS)
                    setNotice.showSet(notice.set)
                }

                // The rest bell has put this one up.
                Notice.Over -> Unit
            }
            isResting = notice is Notice.Rest
        }
    }

    private fun notice(data: Data, session: LiveSession?): Notice? {
        val workout = data.workout?.takeIf { it.id == session?.workoutId }
        if (workout == null || session == null || !data.settings.restNotification) return null
        val card = setCard(workout, session, data.history, data.gym, data.settings)
        val rest = session.rest
        return when {
            card == null || session.phase == SessionPhase.Summary -> null
            rest == null -> Notice.Lift(card)
            rest.hasRung -> Notice.Over
            else -> Notice.Rest(rest.endsAt, card)
        }
    }

    private sealed interface Notice {
        data class Lift(val set: SetCard) : Notice

        data class Rest(val endsAt: Instant, val next: SetCard) : Notice

        data object Over : Notice
    }

    private suspend fun afterSet(lift: WorkoutLift, set: WorkoutSet, draft: Draft) {
        val saved = awaitWorkout { workout -> workout.lifts.any { one -> one.sets.any { it.id == set.id } } }
        val workout = saved.workout ?: return
        val next = workout.currentLift(lift.id)
        val best = newBest(workout, saved.history)
        val isRepeated = next?.id == lift.id && set.isWorking
        liveSession.update { session ->
            val kept = session?.withoutDraft()?.let {
                if (isRepeated) it.copy(weight = draft.weight, reps = draft.reps, plates = session.plates) else it
            }
            kept?.copy(
                phase = when {
                    best != null -> SessionPhase.NewBest
                    next != null -> SessionPhase.Resting
                    else -> SessionPhase.LastSet
                },
                liftId = next?.id,
                setType = SetType.Working,
                setStartedAt = null,
                rest = next?.let { restAfter(set, lift) },
            )
        }
    }

    /** A repository may publish a change after its write has returned. */
    private suspend fun awaitWorkout(isThere: (Workout) -> Boolean): Data =
        data.filterNotNull().first { it.workout?.let(isThere) != false }

    /** A rest that is running goes on, with this lift after it. */
    private suspend fun goTo(liftId: String) = liveSession.update {
        val phase = if (it?.rest == null) SessionPhase.Load else it.phase
        it?.withoutDraft()?.copy(phase = phase, liftId = liftId, setType = SetType.Working)
    }

    private fun end(how: suspend (Workout) -> Unit) {
        val workout = data.value?.workout ?: return
        write {
            how(workout)
            data.first { it?.workout?.id != workout.id }
            liveSession.update { null }
        }
    }

    /** The stored session may be of another workout, or one step behind when the app died right after a set. */
    private suspend fun pickUp(workout: Workout) {
        val session = liveSession.session.value
        val isBehind = data.value == null &&
            session?.phase == SessionPhase.Lifting &&
            session.setStartedAt != null &&
            session.setStartedAt == workout.newestSet()?.second?.startedAt
        if (session?.workoutId != workout.id || isBehind) liveSession.update { resumed(workout, clock.instant()) }
    }

    private fun render(data: Data?, session: LiveSession?, undo: ChangedSet?): SessionUiState {
        if (data == null) return SessionUiState.Loading
        val workout = data.workout ?: return SessionUiState.Closed
        if (session?.workoutId != workout.id) return SessionUiState.Loading
        if (workout.lifts.isEmpty()) return SessionUiState.Empty(workout.name, data.exercises)
        if (session.phase == SessionPhase.NewBest) {
            newBest(workout, data.history)?.let { return celebration(data, it) }
        }
        if (session.phase == SessionPhase.LastSet) workout.newestSet()?.let { return lastSet(data, it) }
        val lift = workout.currentLift(session.liftId)
        if (lift == null || session.phase == SessionPhase.Summary) {
            return summary(data, workout, canContinue = lift != null, undo)
        }
        val draft = draft(data, lift, session)
        return when (session.phase) {
            SessionPhase.Load -> load(data, workout, lift, session.setType, draft, undo)

            SessionPhase.Lifting -> SessionUiState.Lifting(
                exerciseName = lift.exercise.name,
                kind = lift.exercise.kind,
                type = session.setType,
                weight = draft.weight,
                reps = draft.reps,
                setNumber = lift.setsDone + 1,
                setsPlanned = lift.plannedSets,
                unit = data.settings.unit,
                keepScreenOn = data.settings.keepScreenOn,
            )

            else -> resting(data, workout, lift, draft, session.rest, undo)
        }
    }

    private fun load(
        data: Data,
        workout: Workout,
        lift: WorkoutLift,
        type: SetType,
        draft: Draft,
        undo: ChangedSet?,
    ): SessionUiState.Load {
        val kind = lift.exercise.kind
        val stepped = kind == EquipmentKind.Dumbbell || kind == EquipmentKind.BodyWeight
        val lighter = generateSequence(draft.weight) { previousLoadable(it, kind, data.gym) }
        val heavier = generateSequence(draft.weight) { nextLoadable(it, kind, data.gym) }
        return SessionUiState.Load(
            lift = lift,
            type = type,
            weight = draft.weight,
            reps = draft.reps,
            perSide = draft.perSide,
            lighter = if (stepped) lighter.drop(1).take(NEAREST_WEIGHTS).toList().reversed() else emptyList(),
            heavier = if (stepped) heavier.drop(1).take(NEAREST_WEIGHTS).toList() else emptyList(),
            lastTime = lastTime(data.history.sessionsOf(lift.exercise.id)),
            reason = draft.reason,
            swapOptions = swapOptions(lift, workout, data.exercises),
            nextExercise = workout.liftAfter(lift)?.exercise?.name,
            exercises = data.exercises,
            gym = data.gym,
            unit = data.settings.unit,
            soundOn = data.settings.metalSounds,
            keepScreenOn = data.settings.keepScreenOn,
            undo = undo,
        )
    }

    private fun resting(
        data: Data,
        workout: Workout,
        lift: WorkoutLift,
        draft: Draft,
        rest: Rest?,
        undo: ChangedSet?,
    ): SessionUiState.Resting {
        val done = workout.newestSet()
        val name = lift.exercise.name.takeIf { done?.first?.id != lift.id }
        return SessionUiState.Resting(
            endsAt = rest?.endsAt ?: clock.instant(),
            total = rest?.total ?: Duration.ZERO,
            readyAt = done?.let { (lift, set) -> readyAfter(set, lift) },
            next = UpNext(name, draft.weight, draft.reps),
            doneLift = done?.first,
            repsLeft = done?.second?.repsLeft,
            unit = data.settings.unit,
            keepScreenOn = data.settings.keepScreenOn,
            showsNotification = data.settings.restNotification,
            undo = undo,
        )
    }

    private fun lastSet(data: Data, newest: Pair<WorkoutLift, WorkoutSet>): SessionUiState.LastSet {
        val (lift, set) = newest
        return SessionUiState.LastSet(
            exerciseName = lift.exercise.name,
            set = PastSet(set.weight, set.reps),
            repsLeft = set.repsLeft,
            unit = data.settings.unit,
        )
    }

    private fun celebration(data: Data, best: Best) = SessionUiState.NewBest(
        exerciseName = best.lift.exercise.name,
        estimatedMax = best.max,
        previousMax = best.previous,
        weight = best.set.weight,
        reps = best.set.reps,
        unit = data.settings.unit,
    )

    private fun summary(data: Data, workout: Workout, canContinue: Boolean, undo: ChangedSet?) = SessionUiState.Summary(
        workoutName = workout.name,
        duration = Duration.between(workout.startedAt, clock.instant()),
        tonnage = workout.tonnage(),
        setCount = workout.lifts.sumOf { it.setsDone },
        lifts = workout.lifts.filter { it.sets.isNotEmpty() },
        canContinue = canContinue,
        exercises = data.exercises,
        unit = data.settings.unit,
        undo = undo,
    )

    private fun draft(data: Data, lift: WorkoutLift, session: LiveSession): Draft =
        draftFor(lift, session, data.history, data.gym, data.settings)

    private fun currentLift(): WorkoutLift? = data.value?.workout?.currentLift(liveSession.session.value?.liftId)

    private fun loggedSet(id: String): WorkoutSet? =
        data.value?.workout?.lifts?.firstNotNullOfOrNull { lift -> lift.sets.find { it.id == id } }

    private fun isIn(phase: SessionPhase): Boolean {
        val session = liveSession.session.value ?: return false
        return !busy && session.phase == phase && data.value?.workout?.id == session.workoutId
    }

    private fun changeLoad(change: (Data, WorkoutLift, Draft) -> Unit) {
        val data = data.value ?: return
        val session = liveSession.session.value ?: return
        val lift = currentLift() ?: return
        if (isIn(SessionPhase.Load)) change(data, lift, draft(data, lift, session))
    }

    private fun setPlates(gym: Gym, plates: List<Weight>) {
        val sorted = plates.sortedDescending()
        val total = gym.bar + Weight(sorted.sumOf { it.grams }) * 2
        move { copy(weight = total, plates = sorted) }
    }

    private fun hasAddOn(weight: Weight, gym: Gym): Boolean = weight.grams % gym.stackStep.grams != 0

    private fun setPin(from: Weight, to: Weight) {
        if (from == to) return
        move { copy(weight = to) }
        play(GymSound.Pin)
    }

    private fun soundOf(kind: EquipmentKind): GymSound = when (kind) {
        EquipmentKind.Barbell -> GymSound.Rack
        EquipmentKind.Dumbbell -> GymSound.Dumbbell
        EquipmentKind.Stack -> GymSound.Pin
        EquipmentKind.BodyWeight -> GymSound.Chain
    }

    private fun play(sound: GymSound) {
        val current = data.value?.settings ?: return
        feedback.play(sound, audible = current.metalSounds, vibrate = current.vibration)
    }

    /** Repository writes run one at a time, in the order they were asked for. */
    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { writes.withLock { block() } }
    }

    private fun hold(block: suspend () -> Unit) {
        busy = true
        write {
            try {
                block()
            } finally {
                busy = false
            }
        }
    }

    /** For input. The main dispatcher runs it at once as far as memory goes, so the next tap sees the change. */
    private fun move(change: LiveSession.() -> LiveSession) {
        viewModelScope.launch { liveSession.update { it?.change() } }
    }

    companion object {
        fun factory(
            repositories: Repositories,
            feedback: GymFeedback,
            setNotice: SetNotice,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SessionViewModel(
                    exercises = repositories.exercises,
                    gym = repositories.gym,
                    workouts = repositories.workouts,
                    liveSession = repositories.liveSession,
                    settings = repositories.settings,
                    feedback = feedback,
                    setNotice = setNotice,
                )
            }
        }
    }
}
