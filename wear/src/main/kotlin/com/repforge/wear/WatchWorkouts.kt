package com.repforge.wear

import com.google.android.gms.common.api.ApiException
import com.repforge.core.model.PlanDay
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import com.repforge.core.training.newestSet
import com.repforge.core.watchlink.PhoneLink
import com.repforge.core.watchlink.WatchLog
import com.repforge.core.watchlink.WatchLogFile
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** A rest that ended longer ago than this, while the app was closed, passes in silence. */
private val StillWorthRinging = Duration.ofSeconds(2)

/** The watch's own log. Every change is on disk before anyone sees it, so nothing depends on the phone. */
internal class WatchWorkouts(
    private val file: WatchLogFile,
    private val phone: PhoneLink,
    private val signal: RestSignal,
    private val clock: Clock,
    private val io: CoroutineDispatcher,
) {
    private val mutex = Mutex()
    private val state = MutableStateFlow<WatchLog?>(null)

    val log: Flow<WatchLog> = state.filterNotNull()

    /** Call once, when the process starts. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            // Reads the file even if the phone never answers.
            change { it }
            sendWaiting()
        }
        scope.launch { phone.plan.filterNotNull().collect { plan -> change { it.copy(plan = plan) } } }
        scope.launch { countRests() }
    }

    suspend fun current(): WatchLog = log.first()

    suspend fun begin(day: PlanDay) {
        change { log ->
            if (log.running != null) return@change log
            val workout = Workout(
                id = newId(),
                name = day.name,
                planDayId = day.id,
                startedAt = now(),
                endedAt = null,
                bodyWeight = null,
                note = "",
                lifts = day.exercises.map { planned ->
                    WorkoutLift(
                        id = newId(),
                        exercise = planned.exercise,
                        plannedSets = planned.sets,
                        reps = planned.reps,
                        targetRepsLeft = planned.targetRepsLeft,
                        restSeconds = planned.restSeconds,
                        note = "",
                        sets = emptyList(),
                        minRestSeconds = planned.minRestSeconds,
                    )
                },
            )
            log.copy(running = workout, restEndsAt = null)
        }
    }

    suspend fun logSet(liftId: String, weight: Weight, reps: Int) {
        change { log ->
            val workout = log.running ?: return@change log
            val lift = workout.lifts.firstOrNull { it.id == liftId } ?: return@change log
            val time = now()
            val set = WorkoutSet(newId(), SetType.Working, weight, reps, repsLeft = null, completedAt = time)
            val changed = workout.withSets(liftId) { it + set }
            val rests = lift.restSeconds > 0 && changed.upNext(null) != null
            log.copy(running = changed, restEndsAt = if (rests) time.plusSeconds(lift.restSeconds.toLong()) else null)
        }
    }

    suspend fun changeLastReps(reps: Int) {
        change { log ->
            val (lift, set) = log.running?.newestSet() ?: return@change log
            val changed = log.running?.withSets(lift.id) { sets ->
                sets.map { if (it.id == set.id) it.copy(reps = reps) else it }
            }
            log.copy(running = changed)
        }
    }

    suspend fun undoLastSet() {
        change { log ->
            val (lift, set) = log.running?.newestSet() ?: return@change log
            val changed = log.running?.withSets(lift.id) { sets -> sets.filter { it.id != set.id } }
            log.copy(running = changed, restEndsAt = null)
        }
    }

    suspend fun moveRestEnd(by: Duration) {
        change { log ->
            val end = log.restEndsAt?.plus(by) ?: return@change log
            log.copy(restEndsAt = end.takeIf { it > now() })
        }
    }

    suspend fun skipRest() {
        change { it.copy(restEndsAt = null) }
    }

    /** A workout without a single set is dropped instead of saved. */
    suspend fun finish() {
        change { log ->
            val finished = log.running?.takeIf { it.newestSet() != null }?.copy(endedAt = now())
            log.copy(
                running = null,
                restEndsAt = null,
                lastFinished = finished ?: log.lastFinished,
                unsent = log.unsent + listOfNotNull(finished),
            )
        }
        sendWaiting()
    }

    /** What the link cannot take stays in the log for the next try. */
    suspend fun sendWaiting() {
        for (workout in current().unsent) {
            try {
                phone.send(workout)
            } catch (_: ApiException) {
                return
            }
            change { log -> log.copy(unsent = log.unsent.filter { it.id != workout.id }) }
        }
    }

    private suspend fun countRests() {
        var isCounting = false
        log.map { it.restEndsAt }.distinctUntilChanged().collectLatest { endsAt ->
            if (endsAt == null) {
                // After a rest that ran out, cancelling would take its alert away again.
                if (isCounting) signal.cancel()
                isCounting = false
                return@collectLatest
            }
            val left = Duration.between(now(), endsAt)
            if (left > Duration.ZERO) {
                val next = state.value?.running?.upNext(null)?.exercise?.name.orEmpty()
                signal.start(endsAt, next)
                isCounting = true
                delay(left.toMillis())
                isCounting = false
                signal.over(next)
            } else if (left.abs() <= StillWorthRinging) {
                signal.over(next = "")
            }
            change { if (it.restEndsAt == endsAt) it.copy(restEndsAt = null) else it }
        }
    }

    private suspend fun change(edit: (WatchLog) -> WatchLog) = mutex.withLock {
        val old = state.value
        val base = old ?: withContext(io) { file.read() }
        val new = edit(base)
        if (new != base) withContext(io) { file.write(new) }
        state.value = new
    }

    private fun now(): Instant = clock.instant()

    private fun newId() = UUID.randomUUID().toString()
}

private fun Workout.withSets(liftId: String, edit: (List<WorkoutSet>) -> List<WorkoutSet>) =
    copy(lifts = lifts.map { if (it.id == liftId) it.copy(sets = edit(it.sets)) else it })
