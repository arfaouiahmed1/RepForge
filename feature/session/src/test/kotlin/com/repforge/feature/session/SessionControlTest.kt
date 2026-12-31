package com.repforge.feature.session

import com.repforge.core.model.LiveSession
import com.repforge.core.model.Rest
import com.repforge.core.model.SessionPhase
import com.repforge.core.model.Weight
import com.repforge.core.sound.NoticeAction
import java.io.IOException
import java.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Each control starts like a new process: nothing in memory, only what was stored. */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionControlTest {
    private val workouts = FakeWorkouts().apply { active.value = workout(lift(BENCH)) }
    private val setNotice = FakeSetNotice()
    private val clock = TestClock()
    private val loading = LiveSession("today", weight = Weight.kg(60.0), reps = 5)
    private val resting = LiveSession(
        workoutId = "today",
        phase = SessionPhase.Resting,
        rest = Rest(START.plusSeconds(90), Duration.ofSeconds(90)),
    )

    private val loggedSets get() = workouts.active.value!!.lifts.single().sets

    private fun TestScope.control(liveSession: FakeLiveSession) = SessionControl(
        FakeExercises(),
        FakeGym(),
        workouts,
        liveSession,
        FakeSettings(),
        setNotice,
        backgroundScope,
        clock,
    )

    @Test
    fun `done logs the set that is up and starts the rest`() = runTest {
        val liveSession = FakeLiveSession(loading)

        control(liveSession).onNoticeAction(NoticeAction.SetDone)

        assertEquals(listOf(Weight.kg(60.0) to 5), loggedSets.map { it.weight to it.reps })
        assertEquals(SessionPhase.Resting, liveSession.session.value?.phase)
        assertEquals(clock.now.plusSeconds(90), setNotice.rest?.first)
        assertEquals(1, setNotice.rest?.second?.setsDone)
    }

    @Test
    fun `done keeps the set up when it could not be saved`() = runTest {
        val liveSession = FakeLiveSession(loading)
        val control = control(liveSession)
        workouts.writeError = IOException("disk full")

        control.onNoticeAction(NoticeAction.SetDone)
        assertEquals(loading.phase, liveSession.session.value?.phase)

        workouts.writeError = null
        control.onNoticeAction(NoticeAction.SetDone)
        assertEquals(1, loggedSets.size)
    }

    @Test
    fun `done twice logs one set`() = runTest {
        val control = control(FakeLiveSession(loading))

        control.onNoticeAction(NoticeAction.SetDone)
        control.onNoticeAction(NoticeAction.SetDone)

        assertEquals(1, loggedSets.size)
    }

    @Test
    fun `done logs the next set after a rest that ended off screen`() = runTest {
        val rung = resting.copy(rest = resting.rest?.copy(hasRung = true))

        control(FakeLiveSession(rung)).onNoticeAction(NoticeAction.SetDone)

        assertEquals(1, loggedSets.size)
    }

    @Test
    fun `a rest can be made longer and skipped`() = runTest {
        val liveSession = FakeLiveSession(resting)
        val control = control(liveSession)

        control.onNoticeAction(NoticeAction.MoreRest)
        assertEquals(START.plusSeconds(105), setNotice.rest?.first)

        control.onNoticeAction(NoticeAction.SkipRest)
        assertNull(liveSession.session.value?.rest)
        assertNull(setNotice.rest)
        assertEquals(0, setNotice.set?.setsDone)
    }

    @Test
    fun `a notification that was swiped away stays away, but the rest still rings`() = runTest {
        val liveSession = FakeLiveSession(loading)
        control(liveSession).onNoticeAction(NoticeAction.Dismiss)
        assertNull(setNotice.set)

        val control = control(liveSession.afterProcessDeath())
        control.follow()
        runCurrent()
        control.completeSet()
        runCurrent()

        assertNull(setNotice.rest)
        assertEquals(clock.now.plusSeconds(90), setNotice.alarm)
    }

    @Test
    fun `a tap after the workout has ended takes the notification away`() = runTest {
        val control = control(FakeLiveSession(loading))
        control.onNoticeAction(NoticeAction.SetDone)
        workouts.discard("today")
        runCurrent()

        control.onNoticeAction(NoticeAction.SetDone)

        assertNull(setNotice.rest)
        assertNull(setNotice.set)
    }
}
