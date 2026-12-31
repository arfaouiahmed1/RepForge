package com.repforge.feature.session

import com.repforge.core.model.LiveSession
import com.repforge.core.model.Rest
import com.repforge.core.model.SessionPhase
import com.repforge.core.sound.GymSound
import java.io.IOException
import java.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val REST_SECONDS = 90L

@OptIn(ExperimentalCoroutinesApi::class)
class RestBellTest {
    private val resting = LiveSession(
        workoutId = "today",
        phase = SessionPhase.Resting,
        rest = Rest(START.plusSeconds(REST_SECONDS), Duration.ofSeconds(REST_SECONDS)),
    )
    private val workouts = FakeWorkouts().apply {
        active.value = workout(lift(BENCH, sets = listOf(set("a", 20.0, 5))))
    }
    private val settings = FakeSettings()
    private val feedback = FakeFeedback()
    private val setNotice = FakeSetNotice()
    private val clock = TestClock()
    private var isOnScreen = true

    private fun bell(liveSession: FakeLiveSession) =
        RestBell(liveSession, workouts, FakeGym(), settings, feedback, setNotice, { isOnScreen }, clock)

    private fun TestScope.start(bell: RestBell) {
        backgroundScope.launch { bell.run() }
        runCurrent()
    }

    private fun TestScope.pass(seconds: Long) {
        clock.advance(seconds)
        advanceTimeBy(Duration.ofSeconds(seconds).toMillis() + 1)
    }

    private val rings get() = feedback.played.filter { it.sound == GymSound.RestOver }

    @Test
    fun `it rings once on any screen and moves on to the next set`() = runTest {
        val liveSession = FakeLiveSession(resting)
        val bell = bell(liveSession)
        start(bell)
        settings.update { it.copy(metalSounds = false) }

        pass(REST_SECONDS - 1)
        assertTrue(rings.isEmpty())
        pass(1)
        bell.onAlarm()

        assertEquals(listOf(Played(GymSound.RestOver, audible = false, vibrate = true)), rings)
        assertEquals(SessionPhase.Load, liveSession.session.value?.phase)
        assertNull(liveSession.session.value?.rest)
        assertEquals(1, setNotice.set?.setsDone)
        assertTrue(setNotice.over.isEmpty())
    }

    @Test
    fun `off screen it notifies once and leaves the rest for the lifter to come back to`() = runTest {
        isOnScreen = false
        val liveSession = FakeLiveSession(resting)
        val bell = bell(liveSession)
        start(bell)

        pass(REST_SECONDS)
        bell.onAlarm()

        assertEquals(1, setNotice.over.size)
        assertTrue(rings.isEmpty())
        assertEquals(SessionPhase.Resting, liveSession.session.value?.phase)
        assertEquals(true, liveSession.session.value?.rest?.hasRung)
    }

    @Test
    fun `it still rings when the disk is full`() = runTest {
        val liveSession = FakeLiveSession(resting)
        start(bell(liveSession))
        liveSession.writeError = IOException("disk full")

        pass(REST_SECONDS)

        assertEquals(1, rings.size)
        assertNull(liveSession.session.value?.rest)
    }

    @Test
    fun `the alarm rings after process death, even when it is late`() = runTest {
        isOnScreen = false
        clock.advance(REST_SECONDS + 30)

        bell(FakeLiveSession(resting)).onAlarm()

        assertEquals(BENCH.name, setNotice.over.single().exercise)
    }

    @Test
    fun `an alarm from before the lifter added time is ignored`() = runTest {
        isOnScreen = false
        clock.advance(REST_SECONDS - 15)
        val liveSession = FakeLiveSession(resting)

        bell(liveSession).onAlarm()

        assertTrue(setNotice.over.isEmpty())
        assertEquals(false, liveSession.session.value?.rest?.hasRung)
    }

    @Test
    fun `added time moves the bell, and skipping the rest stops it`() = runTest {
        val liveSession = FakeLiveSession(resting)
        start(bell(liveSession))
        liveSession.update { it?.copy(rest = Rest(START.plusSeconds(105), Duration.ofSeconds(105))) }

        pass(REST_SECONDS)
        assertTrue(rings.isEmpty())
        liveSession.update { it?.withoutRest() }
        pass(60)

        assertTrue(rings.isEmpty())
    }

    @Test
    fun `a new best stays on screen when the rest behind it ends`() = runTest {
        val liveSession = FakeLiveSession(resting.copy(phase = SessionPhase.NewBest))
        start(bell(liveSession))

        pass(REST_SECONDS)

        assertEquals(1, rings.size)
        assertEquals(SessionPhase.NewBest, liveSession.session.value?.phase)
    }

    @Test
    fun `without notifications it still sounds on screen`() = runTest {
        settings.update { it.copy(restNotification = false) }
        start(bell(FakeLiveSession(resting)))

        pass(REST_SECONDS)

        assertEquals(1, rings.size)
        assertNull(setNotice.set)
    }

    @Test
    fun `a notification that was swiped away stays away while the app is on screen`() = runTest {
        start(bell(FakeLiveSession(resting.copy(isNoticeDismissed = true))))

        pass(REST_SECONDS)

        assertEquals(1, rings.size)
        assertNull(setNotice.set)
    }

    @Test
    fun `a finished workout stays silent`() = runTest {
        val bell = bell(FakeLiveSession(resting))
        workouts.active.value = null
        clock.advance(REST_SECONDS)

        bell.onAlarm()

        assertTrue(rings.isEmpty())
        assertTrue(setNotice.over.isEmpty())
    }
}
