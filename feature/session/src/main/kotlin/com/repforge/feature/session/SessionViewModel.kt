package com.repforge.feature.session

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.ExerciseRepository
import com.repforge.core.data.GymRepository
import com.repforge.core.data.Repositories
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.SetType
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import com.repforge.core.sound.GymFeedback
import com.repforge.core.sound.GymSound
import com.repforge.core.sound.SetCard
import com.repforge.core.sound.SetNotice
import com.repforge.core.training.currentLift
import com.repforge.core.training.newestSet
import com.repforge.core.training.nextLoadable
import com.repforge.core.training.previousLoadable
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

/** Later than this, the sound for the end of a rest would only confuse. */
private const val LATE_MILLIS = 2_000L

private const val SETTLE_MILLIS = 400L

private const val PHASE = "phase"
private const val LIFT = "lift"
private const val GRAMS = "grams"
private const val REPS = "reps"
private const val PLATES = "plates"
private const val REST_END = "restEnd"
private const val REST_TOTAL = "restTotal"

private enum class Phase { Load, Lifting, NewBest, Resting, Summary }

/** Where the lifter is. The sets themselves are only ever read from the database. */
private data class Cursor(
    val phase: Phase?,
    val liftId: String?,
    val grams: Int?,
    val reps: Int?,
    val plates: List<Int>?,
    val restEnd: Long?,
    val restTotal: Long?,
) {
    fun withoutDraft() = copy(grams = null, reps = null, plates = null)

    fun resting(since: Instant, seconds: Int) = copy(
        restEnd = since.plusSeconds(seconds.toLong()).toEpochMilli(),
        restTotal = Duration.ofSeconds(seconds.toLong()).toMillis(),
    )
}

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
    private val settings: SettingsRepository,
    private val feedback: GymFeedback,
    private val setNotice: SetNotice,
    private val savedState: SavedStateHandle,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel(),
    SessionActions {
    private val data = MutableStateFlow<Data?>(null)
    private val cursor = MutableStateFlow(restoreCursor())
    private val writes = Mutex()

    /** A write is under way that decides what the screen shows next, so input has to wait for it. */
    private var busy = false

    val state: StateFlow<SessionUiState> = combine(data, cursor, ::render)
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionUiState.Loading)

    init {
        viewModelScope.launch {
            combine(workouts.active, workouts.history, gym.gym, settings.settings, exercises.exercises, ::Data)
                .collect {
                    if (cursor.value.phase == null) it.workout?.let(::resume)
                    data.value = it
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
        move { copy(grams = weight.grams, plates = null) }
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
        if (isIn(Phase.Load) || isIn(Phase.Lifting)) move { copy(reps = reps.coerceIn(1, MOST_REPS)) }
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
        if (!isIn(Phase.Load) || lift.sets.isNotEmpty()) return
        hold {
            workouts.swapExercise(lift.id, exercise)
            move { withoutDraft() }
        }
    }

    override fun startSet() {
        val lift = currentLift() ?: return
        if (!isIn(Phase.Load)) return
        move { copy(phase = Phase.Lifting, liftId = lift.id) }
        play(soundOf(lift.exercise.kind))
    }

    override fun changeWeight() {
        if (isIn(Phase.Lifting)) move { copy(phase = Phase.Load) }
    }

    override fun completeSet() {
        val data = data.value ?: return
        val lift = currentLift() ?: return
        if (!isIn(Phase.Lifting)) return
        val draft = draft(data, lift, cursor.value)
        val set = WorkoutSet(
            id = UUID.randomUUID().toString(),
            type = SetType.Working,
            weight = draft.weight,
            reps = draft.reps,
            repsLeft = null,
            completedAt = clock.instant(),
        )
        play(soundOf(lift.exercise.kind))
        hold {
            workouts.saveSet(lift.id, set)
            afterSet(lift, set, draft)
        }
    }

    override fun setRepsLeft(repsLeft: Int) {
        val done = data.value?.workout?.newestSet() ?: return
        if (!isIn(Phase.Resting)) return
        write { workouts.saveSet(done.first.id, done.second.copy(repsLeft = repsLeft)) }
    }

    override fun adjustRest(seconds: Int) {
        val end = cursor.value.restEnd ?: return
        if (!isIn(Phase.Resting)) return
        val now = clock.millis()
        val moved = maxOf(now, end + Duration.ofSeconds(seconds.toLong()).toMillis())
        move { copy(restEnd = moved, restTotal = maxOf(restTotal ?: 0L, moved - now)) }
    }

    override fun endRest(byClock: Boolean) {
        if (!isIn(Phase.Resting)) return
        val lateBy = clock.millis() - (cursor.value.restEnd ?: 0)
        move { copy(phase = Phase.Load) }
        // After a rest that ended while the app was away, the notification has already told.
        if (byClock && lateBy < LATE_MILLIS) play(GymSound.RestOver)
    }

    override fun dismissNewBest() {
        if (!isIn(Phase.NewBest)) return
        val left = currentLift() != null
        move { copy(phase = if (left) Phase.Resting else Phase.Summary) }
    }

    override fun nextExercise() {
        val workout = data.value?.workout ?: return
        val lift = currentLift() ?: return
        if (!isIn(Phase.Load)) return
        val next = workout.liftAfter(lift)
        if (next == null) {
            reviewWorkout()
        } else {
            move { withoutDraft().copy(liftId = next.id) }
        }
    }

    override fun reviewWorkout() {
        if (!busy && data.value?.workout != null) move { copy(phase = Phase.Summary) }
    }

    override fun continueWorkout() {
        if (isIn(Phase.Summary) && currentLift() != null) move { copy(phase = Phase.Load) }
    }

    override fun saveWorkout(note: String) {
        val workout = data.value?.workout ?: return
        write { workouts.finish(workout.id, note) }
    }

    override fun discardWorkout() {
        val workout = data.value?.workout ?: return
        write { workouts.discard(workout.id) }
    }

    /** Not cleared when this screen closes, because the workout goes on without it. */
    private suspend fun showOutside() {
        var isResting = false
        combine(data.filterNotNull(), cursor, ::notice).distinctUntilChanged().collectLatest { notice ->
            when (notice) {
                null -> setNotice.clear()

                is Notice.Rest -> setNotice.showRest(notice.endsAt, notice.next)

                is Notice.Lift -> {
                    if (isResting) setNotice.clear()
                    // Loading a bar takes many quick taps, and only the last one is worth showing.
                    delay(SETTLE_MILLIS)
                    setNotice.showSet(notice.set)
                }
            }
            isResting = notice is Notice.Rest
        }
    }

    private fun notice(data: Data, cursor: Cursor): Notice? {
        val lift = data.workout?.currentLift(cursor.liftId)
        if (lift == null || !data.settings.restNotification) return null
        val draft = draft(data, lift, cursor)
        val card = SetCard(
            exercise = lift.exercise.name,
            weight = draft.weight,
            unit = data.settings.unit,
            reps = draft.reps,
            setsDone = lift.sets.size,
            sets = lift.plannedSets,
        )
        return when (cursor.phase) {
            Phase.Resting -> cursor.restEnd?.let { Notice.Rest(Instant.ofEpochMilli(it), card) }
            Phase.Load, Phase.Lifting -> Notice.Lift(card)
            else -> null
        }
    }

    private sealed interface Notice {
        data class Lift(val set: SetCard) : Notice

        data class Rest(val endsAt: Instant, val next: SetCard) : Notice
    }

    private suspend fun afterSet(lift: WorkoutLift, set: WorkoutSet, draft: Draft) {
        // The repository may publish the saved set after saveSet has returned.
        val saved = data.first { seen ->
            seen != null && seen.workout?.lifts?.none { one -> one.sets.any { it.id == set.id } } != true
        } ?: return
        val workout = saved.workout ?: return
        val next = workout.currentLift(lift.id)
        val best = newBest(workout, saved.history)
        move {
            val kept = if (next?.id == lift.id) {
                copy(grams = draft.weight.grams, reps = draft.reps)
            } else {
                withoutDraft()
            }
            val phase = when {
                best != null -> Phase.NewBest
                next != null -> Phase.Resting
                else -> Phase.Summary
            }
            kept.copy(phase = phase, liftId = next?.id).resting(set.completedAt, lift.restSeconds)
        }
    }

    /** Picks up after the app was closed with nothing remembered: mid-rest if the rest is still running. */
    private fun resume(workout: Workout) {
        val newest = workout.newestSet()
        val rest = newest?.let { (lift, set) -> set.completedAt.plusSeconds(lift.restSeconds.toLong()) }
        if (newest != null && rest != null && rest > clock.instant() && workout.currentLift(null) != null) {
            val (lift, set) = newest
            move {
                copy(phase = Phase.Resting, liftId = workout.currentLift(lift.id)?.id)
                    .resting(set.completedAt, lift.restSeconds)
            }
        } else {
            move { copy(phase = Phase.Load) }
        }
    }

    private fun render(data: Data?, cursor: Cursor): SessionUiState {
        if (data == null) return SessionUiState.Loading
        val workout = data.workout ?: return SessionUiState.Closed
        val phase = cursor.phase ?: return SessionUiState.Loading
        if (phase == Phase.NewBest) newBest(workout, data.history)?.let { return celebration(data, it) }
        val lift = workout.currentLift(cursor.liftId)
        if (lift == null || phase == Phase.Summary) return summary(data, workout, canContinue = lift != null)
        val draft = draft(data, lift, cursor)
        return when (phase) {
            Phase.Load -> load(data, workout, lift, draft)

            Phase.Lifting -> SessionUiState.Lifting(
                exerciseName = lift.exercise.name,
                kind = lift.exercise.kind,
                weight = draft.weight,
                reps = draft.reps,
                setNumber = lift.sets.size + 1,
                setsPlanned = lift.plannedSets,
                unit = data.settings.unit,
                keepScreenOn = data.settings.keepScreenOn,
            )

            else -> resting(data, workout, lift, draft, cursor)
        }
    }

    private fun load(data: Data, workout: Workout, lift: WorkoutLift, draft: Draft): SessionUiState.Load {
        val kind = lift.exercise.kind
        val stepped = kind == EquipmentKind.Dumbbell || kind == EquipmentKind.BodyWeight
        val lighter = generateSequence(draft.weight) { previousLoadable(it, kind, data.gym) }
        val heavier = generateSequence(draft.weight) { nextLoadable(it, kind, data.gym) }
        return SessionUiState.Load(
            exercise = lift.exercise,
            weight = draft.weight,
            reps = draft.reps,
            perSide = draft.perSide,
            lighter = if (stepped) lighter.drop(1).take(NEAREST_WEIGHTS).toList().reversed() else emptyList(),
            heavier = if (stepped) heavier.drop(1).take(NEAREST_WEIGHTS).toList() else emptyList(),
            setsDone = lift.sets.size,
            setsPlanned = lift.plannedSets,
            lastTime = lastTime(data.history.sessionsOf(lift.exercise.id)),
            reason = draft.reason,
            note = lift.note,
            swapOptions = swapOptions(lift, workout, data.exercises),
            nextExercise = workout.liftAfter(lift)?.exercise?.name,
            gym = data.gym,
            unit = data.settings.unit,
            soundOn = data.settings.metalSounds,
            keepScreenOn = data.settings.keepScreenOn,
        )
    }

    private fun resting(
        data: Data,
        workout: Workout,
        lift: WorkoutLift,
        draft: Draft,
        cursor: Cursor,
    ): SessionUiState.Resting {
        val done = workout.newestSet()
        val name = lift.exercise.name.takeIf { done?.first?.id != lift.id }
        return SessionUiState.Resting(
            endsAt = Instant.ofEpochMilli(cursor.restEnd ?: clock.millis()),
            total = Duration.ofMillis(cursor.restTotal ?: 0),
            next = UpNext(name, draft.weight, draft.reps),
            repsLeft = done?.second?.repsLeft,
            unit = data.settings.unit,
            keepScreenOn = data.settings.keepScreenOn,
            showsNotification = data.settings.restNotification,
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

    private fun summary(data: Data, workout: Workout, canContinue: Boolean) = SessionUiState.Summary(
        workoutName = workout.name,
        duration = Duration.between(workout.startedAt, clock.instant()),
        tonnage = workout.tonnage(),
        setCount = workout.lifts.sumOf { lift -> lift.sets.count { it.type != SetType.WarmUp } },
        lifts = workout.lifts.filter { it.sets.isNotEmpty() }.map { lift ->
            SummaryLift(lift.id, lift.exercise.name, lift.sets.map { PastSet(it.weight, it.reps) })
        },
        canContinue = canContinue,
        unit = data.settings.unit,
    )

    private fun draft(data: Data, lift: WorkoutLift, cursor: Cursor): Draft = draftFor(
        lift = lift,
        sessions = data.history.sessionsOf(lift.exercise.id),
        gym = data.gym,
        suggest = data.settings.suggestWeights,
        weight = cursor.grams?.let { Weight(it) },
        reps = cursor.reps,
        plates = cursor.plates?.map { Weight(it) },
    )

    private fun currentLift(): WorkoutLift? = data.value?.workout?.currentLift(cursor.value.liftId)

    private fun isIn(phase: Phase): Boolean = !busy && data.value?.workout != null && cursor.value.phase == phase

    private fun changeLoad(change: (Data, WorkoutLift, Draft) -> Unit) {
        val data = data.value ?: return
        val lift = currentLift() ?: return
        if (isIn(Phase.Load)) change(data, lift, draft(data, lift, cursor.value))
    }

    private fun setPlates(gym: Gym, plates: List<Weight>) {
        val sorted = plates.sortedDescending()
        val total = gym.bar + Weight(sorted.sumOf { it.grams }) * 2
        move { copy(grams = total.grams, plates = sorted.map { it.grams }) }
    }

    private fun hasAddOn(weight: Weight, gym: Gym): Boolean = weight.grams % gym.stackStep.grams != 0

    private fun setPin(from: Weight, to: Weight) {
        if (from == to) return
        move { copy(grams = to.grams) }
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

    private fun move(change: Cursor.() -> Cursor) {
        val next = cursor.value.change()
        savedState[PHASE] = next.phase?.name
        savedState[LIFT] = next.liftId
        savedState[GRAMS] = next.grams
        savedState[REPS] = next.reps
        savedState[PLATES] = next.plates?.toIntArray()
        savedState[REST_END] = next.restEnd
        savedState[REST_TOTAL] = next.restTotal
        cursor.value = next
    }

    private fun restoreCursor() = Cursor(
        phase = savedState.get<String>(PHASE)?.let { Phase.valueOf(it) },
        liftId = savedState[LIFT],
        grams = savedState[GRAMS],
        reps = savedState[REPS],
        plates = savedState.get<IntArray>(PLATES)?.toList(),
        restEnd = savedState[REST_END],
        restTotal = savedState[REST_TOTAL],
    )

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
                    settings = repositories.settings,
                    feedback = feedback,
                    setNotice = setNotice,
                    savedState = createSavedStateHandle(),
                )
            }
        }
    }
}
