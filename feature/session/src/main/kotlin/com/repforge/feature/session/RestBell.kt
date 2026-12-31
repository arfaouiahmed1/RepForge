package com.repforge.feature.session

import com.repforge.core.data.GymRepository
import com.repforge.core.data.LiveSessionRepository
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.LiveSession
import com.repforge.core.sound.GymFeedback
import com.repforge.core.sound.GymSound
import com.repforge.core.sound.SetNotice
import java.io.IOException
import java.time.Clock
import java.time.Duration
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Later than this, the sound for the end of a rest would only confuse. */
internal const val LATE_MILLIS = 2_000L

/** Alarms and timers may be this much ahead of the clock. */
private const val EARLY_MILLIS = 1_000L

/**
 * Tells the lifter that a rest is over, once, whatever screen the app shows. It lives as long as the process.
 * When Android has stopped that, the alarm starts it again and calls [onAlarm].
 */
class RestBell(
    private val liveSession: LiveSessionRepository,
    private val workouts: WorkoutRepository,
    private val gym: GymRepository,
    private val settings: SettingsRepository,
    private val feedback: GymFeedback,
    private val setNotice: SetNotice,
    private val isOnScreen: () -> Boolean,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val ringing = Mutex()

    suspend fun run() {
        liveSession.load()
        liveSession.session.map { it?.rest }.distinctUntilChanged().collectLatest { rest ->
            if (rest == null || rest.hasRung) return@collectLatest
            delay(Duration.between(clock.instant(), rest.endsAt).toMillis())
            // Ringing changes the rest, which must not cut the ringing short.
            withContext(NonCancellable) { ring(byAlarm = false) }
        }
    }

    suspend fun onAlarm() {
        liveSession.load()
        ring(byAlarm = true)
    }

    private suspend fun ring(byAlarm: Boolean) = ringing.withLock {
        val session = liveSession.session.value ?: return@withLock
        val rest = session.rest ?: return@withLock
        val lateBy = Duration.between(rest.endsAt, clock.instant()).toMillis()
        // An alarm can be on its way while the lifter adds to the rest.
        if (rest.hasRung || lateBy < -EARLY_MILLIS) return@withLock
        val workout = workouts.active.first()?.takeIf { it.id == session.workoutId } ?: return@withLock
        val settings = settings.settings.first()
        val next = setCard(workout, session, workouts.history.first(), gym.gym.first(), settings)
            ?.takeIf { settings.restNotification }
        if (isOnScreen()) {
            liveSession.tryUpdate { it?.withoutRest() }
            if (lateBy < LATE_MILLIS) {
                feedback.play(GymSound.RestOver, audible = settings.metalSounds, vibrate = settings.vibration)
            }
            if (!session.isNoticeDismissed) next?.let(setNotice::showSet)
        } else if (byAlarm || lateBy < LATE_MILLIS) {
            // The rest stays, so that the session keeps the notification until the lifter is back.
            liveSession.tryUpdate { it?.copy(rest = it.rest?.copy(hasRung = true)) }
            next?.let(setNotice::showOver)
        }
    }
}

/**
 * For changes nobody asked for by hand. Memory has them even when the disk refuses, and the next change
 * stores the whole session again, so a workout goes on.
 */
internal suspend fun LiveSessionRepository.tryUpdate(change: (LiveSession?) -> LiveSession?) = try {
    update(change)
} catch (_: IOException) {
    Unit
}
