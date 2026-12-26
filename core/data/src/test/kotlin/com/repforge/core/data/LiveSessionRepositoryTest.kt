package com.repforge.core.data

import com.repforge.core.database.UserDatabase
import com.repforge.core.database.createUserDatabase
import com.repforge.core.model.LiveSession
import com.repforge.core.model.Rest
import com.repforge.core.model.SessionPhase
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import java.time.Duration
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class LiveSessionRepositoryTest {
    private val clock = TestClock()
    private lateinit var database: UserDatabase

    @Before
    fun open() {
        database = createUserDatabase(RuntimeEnvironment.getApplication(), SeedCallback(clock), "test.db")
    }

    @After
    fun close() {
        database.close()
    }

    /** A new process knows only what is on the disk. */
    private suspend fun afterProcessDeath(): LiveSession? {
        close()
        open()
        return OfflineLiveSessionRepository(database).also { it.load() }.session.value
    }

    @Test
    fun everythingAboutTheSessionSurvivesTheProcess() = runTest {
        val session = LiveSession(
            workoutId = "workout",
            phase = SessionPhase.Resting,
            liftId = "lift",
            setType = SetType.Drop,
            weight = Weight(62_500),
            reps = 5,
            plates = listOf(Weight.kg(20.0), Weight.kg(1.25)),
            setStartedAt = clock.instant(),
            rest = Rest(clock.instant().plusSeconds(90), Duration.ofSeconds(105), hasRung = true),
        )

        OfflineLiveSessionRepository(database).update { session }

        assertEquals(session, afterProcessDeath())
    }

    @Test
    fun anEmptyBarIsNotTheSameAsNoChoice() = runTest {
        OfflineLiveSessionRepository(database).update { LiveSession("workout", plates = emptyList()) }

        assertEquals(LiveSession("workout", plates = emptyList()), afterProcessDeath())
    }

    @Test
    fun theLatestUpdateWinsAndNullForgets() = runTest {
        val sessions = OfflineLiveSessionRepository(database)
        sessions.update { LiveSession("first") }
        sessions.update { it?.copy(phase = SessionPhase.Lifting) }
        assertEquals(LiveSession("first", SessionPhase.Lifting), afterProcessDeath())

        OfflineLiveSessionRepository(database).update { null }

        assertNull(afterProcessDeath())
    }

    @Test
    fun loadingAgainDoesNotUndoAnUpdate() = runTest {
        val sessions = OfflineLiveSessionRepository(database)
        sessions.load()
        sessions.update { LiveSession("workout") }

        sessions.load()

        assertEquals("workout", sessions.session.value?.workoutId)
    }
}
