package com.repforge.feature.session

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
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
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import com.repforge.core.model.toPlanned
import com.repforge.core.sound.GymFeedback
import com.repforge.core.sound.GymSound
import com.repforge.core.training.currentLift
import com.repforge.core.training.newestSet
import com.repforge.core.training.nextLoadable
import com.repforge.core.training.previousLoadable
import com.repforge.core.training.setsDone
import com.repforge.core.training.tonnage
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val MOST_REPS = 99
private const val NEAREST_WEIGHTS = 2

class SessionViewModel(
    private val control: SessionControl,
    private val workouts: WorkoutRepository,
    private val liveSession: LiveSessionRepository,
    private val settings: SettingsRepository,
    private val feedback: GymFeedback,
    private val savedState: SavedStateHandle,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel(),
    SessionActions {
    private val data = control.data
    private val changedSet = MutableStateFlow<ChangedSet?>(null)
    private val saveError = MutableStateFlow(false)
    private val summaryDraft = MutableStateFlow(savedState.summaryDraft())
    private val writes = Mutex()

    /** A write is under way that decides what the screen shows next, so input has to wait for it. */
    private var busy = false

    /** The control may still be a step behind when a workout has only just begun. */
    private val upToDate = flow {
        val id = workouts.active.first()?.id
        emitAll(data.filterNotNull().dropWhile { it.workout?.id != id })
    }

    val state: StateFlow<SessionUiState> =
        combine(upToDate, liveSession.session, changedSet, summaryDraft, saveError, ::render)
            .stateIn(viewModelScope, SharingStarted.Eagerly, SessionUiState.Loading)

    init {
        control.follow()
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
        val lift = currentLift() ?: return
        if (!isIn(SessionPhase.Lifting)) return
        play(soundOf(lift.exercise.kind))
        hold { control.completeSet() }
    }

    override fun setRepsLeft(repsLeft: Int) {
        val done = data.value?.workout?.newestSet() ?: return
        if (!isIn(SessionPhase.Resting) && !isIn(SessionPhase.LastSet)) return
        write { workouts.saveSet(done.first.id, done.second.copy(repsLeft = repsLeft)) }
    }

    override fun adjustRest(seconds: Int) {
        if (isIn(SessionPhase.Resting)) viewModelScope.launch { guardWrite { control.adjustRest(seconds) } }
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
                control.awaitWorkout { workout -> workout.lifts.any { it.id == liftId && it.plannedSets > planned } }
                goTo(liftId)
            }
        }
    }

    override fun dropSet() {
        val data = data.value ?: return
        if (!isIn(SessionPhase.Resting)) return
        val (lift, done) = data.workout?.newestSet() ?: return
        val lighter = dropFrom(done, lift, data.gym) ?: return
        hold {
            workouts.addPlannedSet(lift.id)
            control.awaitWorkout { workout ->
                workout.lifts.any { it.id == lift.id && it.plannedSets > lift.plannedSets }
            }
            liveSession.update {
                it?.withoutRest()
                    ?.withoutDraft()
                    ?.copy(liftId = lift.id, setType = SetType.Drop, weight = lighter, reps = done.reps)
            }
        }
    }

    override fun addLift(exercise: Exercise) {
        val workout = data.value?.workout ?: return
        if (!busy) {
            hold {
                val goal = settings.settings.first().goal
                val planned = exercise.toPlanned(id = UUID.randomUUID().toString(), goal = goal)
                val id = workouts.addLift(workout.id, planned)
                control.awaitWorkout { changed -> changed.lifts.any { it.id == id } }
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
        write {
            try {
                workouts.saveSet(change.liftId, change.before)
            } catch (error: IOException) {
                // Undo was used up by the tap, so it has to be offered again.
                changedSet.compareAndSet(null, change)
                throw error
            }
        }
    }

    override fun forgetSetChange(change: ChangedSet) {
        changedSet.compareAndSet(change, null)
    }

    override fun reviewWorkout() {
        if (!busy && data.value?.workout != null) move { copy(phase = SessionPhase.Summary) }
    }

    override fun continueWorkout() {
        if (isIn(SessionPhase.Summary) && currentLift() != null) {
            move { withoutRest().copy(phase = SessionPhase.Load) }
        }
    }

    override fun setSummaryNote(note: String) {
        changeSummary { it.copy(note = note) }
    }

    override fun setSummaryCondition(condition: WorkoutCondition?) {
        changeSummary { it.copy(condition = condition) }
    }

    override fun saveWorkout(note: String, condition: WorkoutCondition?) = end {
        workouts.finish(it.id, note, condition)
    }

    override fun discardWorkout() = end { workouts.discard(it.id) }

    override fun dismissSaveError() {
        saveError.value = false
    }

    private fun changeSummary(change: (SummaryDraft) -> SummaryDraft) {
        val workoutId = data.value?.workout?.id ?: return
        val current = summaryDraft.value?.takeIf { it.workoutId == workoutId } ?: SummaryDraft(workoutId)
        val changed = change(current)
        summaryDraft.value = changed
        savedState[DRAFT_WORKOUT] = changed.workoutId
        savedState[DRAFT_NOTE] = changed.note
        savedState[DRAFT_CONDITION] = changed.condition?.name
    }

    /** A rest running on the rest screen goes on, with this lift after it; leaving summary clears stale rest. */
    private suspend fun goTo(liftId: String) = liveSession.update { session ->
        val isResting = session?.phase == SessionPhase.Resting && session.rest != null
        val base = if (isResting) session else session?.withoutRest()
        base?.withoutDraft()?.copy(
            phase = if (isResting) SessionPhase.Resting else SessionPhase.Load,
            liftId = liftId,
            setType = SetType.Working,
        )
    }

    private fun end(how: suspend (Workout) -> Unit) {
        val workout = data.value?.workout ?: return
        write {
            how(workout)
            data.first { it?.workout?.id != workout.id }
            summaryDraft.value = null
            liveSession.update { null }
        }
    }

    private fun render(
        data: SessionData,
        session: LiveSession?,
        undo: ChangedSet?,
        typed: SummaryDraft?,
        hasSaveError: Boolean,
    ): SessionUiState {
        val workout = data.workout ?: return SessionUiState.Closed
        if (session?.workoutId != workout.id) return SessionUiState.Loading
        if (workout.lifts.isEmpty()) return SessionUiState.Empty(workout.name, data.exercises, hasSaveError)
        if (session.phase == SessionPhase.NewBest) {
            newBest(workout, data.history)?.let { return celebration(data, it, hasSaveError) }
        }
        if (session.phase == SessionPhase.LastSet) workout.newestSet()?.let { return lastSet(data, it, hasSaveError) }
        val lift = workout.currentLift(session.liftId)
        if (lift == null || session.phase == SessionPhase.Summary) {
            return summary(data, workout, canContinue = lift != null, undo, typed, hasSaveError)
        }
        val draft = draft(data, lift, session)
        return when (session.phase) {
            SessionPhase.Load -> load(data, workout, lift, session.setType, draft, undo, hasSaveError)

            SessionPhase.Lifting -> SessionUiState.Lifting(
                exerciseName = lift.exercise.name,
                kind = lift.exercise.kind,
                isOneDumbbell = lift.exercise.isOneDumbbell,
                type = session.setType,
                weight = draft.weight,
                reps = draft.reps,
                setNumber = lift.setsDone + 1,
                setsPlanned = lift.plannedSets,
                unit = data.settings.unit,
                keepScreenOn = data.settings.keepScreenOn,
                saveError = hasSaveError,
            )

            else -> resting(data, workout, lift, draft, session.rest, undo, hasSaveError)
        }
    }

    private fun load(
        data: SessionData,
        workout: Workout,
        lift: WorkoutLift,
        type: SetType,
        draft: Draft,
        undo: ChangedSet?,
        hasSaveError: Boolean,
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
            saveError = hasSaveError,
        )
    }

    private fun resting(
        data: SessionData,
        workout: Workout,
        lift: WorkoutLift,
        draft: Draft,
        rest: Rest?,
        undo: ChangedSet?,
        hasSaveError: Boolean,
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
            dropTo = done?.let { (lift, set) -> dropFrom(set, lift, data.gym) },
            vibrates = data.settings.vibration,
            saveError = hasSaveError,
        )
    }

    private fun lastSet(
        data: SessionData,
        newest: Pair<WorkoutLift, WorkoutSet>,
        hasSaveError: Boolean,
    ): SessionUiState.LastSet {
        val (lift, set) = newest
        return SessionUiState.LastSet(
            exerciseName = lift.exercise.name,
            set = PastSet(set.weight, set.reps),
            repsLeft = set.repsLeft,
            unit = data.settings.unit,
            saveError = hasSaveError,
        )
    }

    private fun celebration(data: SessionData, best: Best, hasSaveError: Boolean) = SessionUiState.NewBest(
        exerciseName = best.lift.exercise.name,
        estimatedMax = best.max,
        previousMax = best.previous,
        weight = best.set.weight,
        reps = best.set.reps,
        unit = data.settings.unit,
        saveError = hasSaveError,
    )

    private fun summary(
        data: SessionData,
        workout: Workout,
        canContinue: Boolean,
        undo: ChangedSet?,
        typed: SummaryDraft?,
        hasSaveError: Boolean,
    ): SessionUiState.Summary {
        val current = typed?.takeIf { it.workoutId == workout.id }
        return SessionUiState.Summary(
            workoutName = workout.name,
            duration = Duration.between(workout.startedAt, clock.instant()),
            tonnage = workout.tonnage(),
            setCount = workout.lifts.sumOf { it.setsDone },
            lifts = workout.lifts.filter { it.sets.isNotEmpty() },
            canContinue = canContinue,
            exercises = data.exercises,
            unit = data.settings.unit,
            note = current?.note.orEmpty(),
            condition = current?.condition,
            undo = undo,
            saveError = hasSaveError,
        )
    }

    private fun draft(data: SessionData, lift: WorkoutLift, session: LiveSession): Draft =
        draftFor(lift, session, data.history, data.gym, data.settings)

    private fun currentLift(): WorkoutLift? = data.value?.workout?.currentLift(liveSession.session.value?.liftId)

    private fun loggedSet(id: String): WorkoutSet? =
        data.value?.workout?.lifts?.firstNotNullOfOrNull { lift -> lift.sets.find { it.id == id } }

    private fun isIn(phase: SessionPhase): Boolean {
        val session = liveSession.session.value ?: return false
        return !busy && session.phase == phase && data.value?.workout?.id == session.workoutId
    }

    private fun changeLoad(change: (SessionData, WorkoutLift, Draft) -> Unit) {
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
        viewModelScope.launch { writes.withLock { guardWrite(block) } }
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
        viewModelScope.launch { guardWrite { liveSession.update { it?.change() } } }
    }

    private suspend fun guardWrite(block: suspend () -> Unit) {
        try {
            block()
        } catch (_: IOException) {
            saveError.value = true
        }
    }

    private data class SummaryDraft(
        val workoutId: String,
        val note: String = "",
        val condition: WorkoutCondition? = null,
    )

    companion object {
        private const val DRAFT_WORKOUT = "summary_workout"
        private const val DRAFT_NOTE = "summary_note"
        private const val DRAFT_CONDITION = "summary_condition"

        private fun SavedStateHandle.summaryDraft(): SummaryDraft? = get<String>(DRAFT_WORKOUT)?.let { workoutId ->
            SummaryDraft(
                workoutId = workoutId,
                note = get<String>(DRAFT_NOTE).orEmpty(),
                condition = get<String>(DRAFT_CONDITION)?.let(WorkoutCondition::valueOf),
            )
        }

        fun factory(
            repositories: Repositories,
            control: SessionControl,
            feedback: GymFeedback,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SessionViewModel(
                    control = control,
                    workouts = repositories.workouts,
                    liveSession = repositories.liveSession,
                    settings = repositories.settings,
                    feedback = feedback,
                    savedState = createSavedStateHandle(),
                )
            }
        }
    }
}
