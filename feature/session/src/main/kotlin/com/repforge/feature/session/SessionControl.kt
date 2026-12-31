package com.repforge.feature.session

import com.repforge.core.data.ExerciseRepository
import com.repforge.core.data.GymRepository
import com.repforge.core.data.LiveSessionRepository
import com.repforge.core.data.Repositories
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.LiveSession
import com.repforge.core.model.Rest
import com.repforge.core.model.SessionPhase
import com.repforge.core.model.SetType
import com.repforge.core.model.Settings
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import com.repforge.core.sound.NoticeAction
import com.repforge.core.sound.REST_STEP_SECONDS
import com.repforge.core.sound.SetCard
import com.repforge.core.sound.SetNotice
import com.repforge.core.training.currentLift
import com.repforge.core.training.newestSet
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val SETTLE_MILLIS = 400L

/** What a session is worked out from, next to the stored [LiveSession]. */
internal data class SessionData(
    val workout: Workout?,
    val history: List<Workout>,
    val gym: Gym,
    val settings: Settings,
    val exercises: List<Exercise>,
)

/**
 * The part of a workout that goes on without its screen: logging a set, the rest after it and the notification.
 * It lives as long as the process and starts with the first screen or the first tap on the notification.
 */
class SessionControl(
    private val exercises: ExerciseRepository,
    private val gym: GymRepository,
    private val workouts: WorkoutRepository,
    private val liveSession: LiveSessionRepository,
    private val settings: SettingsRepository,
    private val setNotice: SetNotice,
    private val scope: CoroutineScope,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    constructor(repositories: Repositories, setNotice: SetNotice, scope: CoroutineScope) : this(
        exercises = repositories.exercises,
        gym = repositories.gym,
        workouts = repositories.workouts,
        liveSession = repositories.liveSession,
        settings = repositories.settings,
        setNotice = setNotice,
        scope = scope,
    )

    private val current = MutableStateFlow<SessionData?>(null)
    private val isFollowing = AtomicBoolean()
    private val logging = Mutex()

    /** Null until everything has been read. */
    internal val data: StateFlow<SessionData?> = current.asStateFlow()

    internal fun follow() {
        if (!isFollowing.compareAndSet(false, true)) return
        scope.launch {
            liveSession.load()
            combine(
                workouts.active,
                workouts.history,
                gym.gym,
                settings.settings,
                exercises.exercises,
                ::SessionData,
            ).collect { new ->
                new.workout?.let { pickUp(it) }
                current.value = new
            }
        }
        scope.launch { showNotice() }
    }

    suspend fun onNoticeAction(action: NoticeAction) {
        follow()
        data.filterNotNull().first()
        try {
            when (action) {
                NoticeAction.SetDone -> completeSet()
                NoticeAction.MoreRest -> adjustRest(REST_STEP_SECONDS)
                NoticeAction.SkipRest -> liveSession.update { it?.withoutRest() }
                NoticeAction.Dismiss -> liveSession.update { it?.copy(isNoticeDismissed = true) }
            }
        } catch (_: IOException) {
            // A notification has no room for an error. A set that was not saved stays up in it, ready to try again.
        }
        // Android may stop the process right after this, so the change cannot wait for its turn.
        data.value?.let { show(notice(it, liveSession.session.value)) }
    }

    /** Logs the set that is up. A second call finds the rest running and does nothing. */
    internal suspend fun completeSet() = withContext(NonCancellable) {
        logging.withLock {
            val data = data.value ?: return@withLock
            val session = liveSession.session.value?.takeIf { it.isSetUp } ?: return@withLock
            val lift = data.workout?.takeIf { it.id == session.workoutId }?.currentLift(session.liftId)
                ?: return@withLock
            val draft = draftFor(lift, session, data.history, data.gym, data.settings)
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
            workouts.saveSet(lift.id, set)
            afterSet(lift, set, draft)
        }
    }

    internal suspend fun adjustRest(seconds: Int) {
        val now = clock.instant()
        liveSession.update { session ->
            val running = session?.rest?.takeIf { !it.hasRung } ?: return@update session
            val end = maxOf(now, running.endsAt.plusSeconds(seconds.toLong()))
            session.copy(rest = Rest(end, total = maxOf(running.total, Duration.between(now, end))))
        }
    }

    /** A repository may publish a change after its write has returned. */
    internal suspend fun awaitWorkout(isThere: (Workout) -> Boolean): SessionData =
        data.filterNotNull().first { it.workout?.let(isThere) != false }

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

    /** The stored session may be of another workout, or one step behind when the app died right after a set. */
    private suspend fun pickUp(workout: Workout) {
        val session = liveSession.session.value
        val isBehind = data.value == null &&
            session?.phase == SessionPhase.Lifting &&
            session.setStartedAt != null &&
            session.setStartedAt == workout.newestSet()?.second?.startedAt
        if (session?.workoutId != workout.id || isBehind) {
            liveSession.tryUpdate { resumed(workout, clock.instant()) }
        }
    }

    private suspend fun showNotice() {
        var isResting = false
        combine(data.filterNotNull(), liveSession.session, ::notice).distinctUntilChanged().collectLatest { notice ->
            // Loading a bar takes many quick taps, and only the last one is worth showing.
            if (notice is Notice.Lift && !isResting) delay(SETTLE_MILLIS)
            show(notice)
            isResting = notice is Notice.Rest
        }
    }

    private fun show(notice: Notice?) = when (notice) {
        null -> setNotice.clear()

        is Notice.Lift -> setNotice.showSet(notice.set)

        is Notice.Rest ->
            if (notice.isQuiet) {
                setNotice.setAlarm(notice.endsAt, notice.next)
            } else {
                setNotice.showRest(notice.endsAt, notice.next)
            }

        // The rest bell has put this one up.
        Notice.Over -> Unit
    }

    private fun notice(data: SessionData, session: LiveSession?): Notice? {
        val workout = data.workout?.takeIf { it.id == session?.workoutId }
        if (workout == null || session == null || !data.settings.restNotification) return null
        val card = setCard(workout, session, data.history, data.gym, data.settings)
        val rest = session.rest
        return when {
            card == null || session.phase == SessionPhase.Summary -> null
            rest == null -> Notice.Lift(card).takeIf { !session.isNoticeDismissed }
            rest.hasRung -> Notice.Over
            else -> Notice.Rest(rest.endsAt, card, isQuiet = session.isNoticeDismissed)
        }
    }

    private sealed interface Notice {
        data class Lift(val set: SetCard) : Notice

        data class Rest(val endsAt: Instant, val next: SetCard, val isQuiet: Boolean) : Notice

        data object Over : Notice
    }
}
