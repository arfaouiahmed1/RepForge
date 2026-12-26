package com.repforge.core.training

import com.repforge.core.model.SetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutProgressTest {
    private val warmUp = set(20.0, 8, type = SetType.WarmUp)

    @Test
    fun warmUpsUseUpNoneOfThePlan() {
        val lift = lift(warmUp, warmUp, warmUp, set(60.0, 8))

        assertEquals(1, lift.setsDone)
        assertTrue(lift.hasSetsLeft)
    }

    @Test
    fun everyOtherTypeCounts() {
        val lift = lift(set(60.0, 8), set(60.0, 5, type = SetType.Failure), set(40.0, 9, type = SetType.Drop))

        assertEquals(3, lift.setsDone)
        assertFalse(lift.hasSetsLeft)
    }

    @Test
    fun aPinnedLiftHoldsOnlyWhileItHasSetsLeft() {
        val bench = lift(set(60.0, 8)).copy(id = "bench")
        val curl = lift().copy(id = "curl")

        assertEquals("curl", workout(bench, curl).currentLift("curl")?.id)
        assertEquals("bench", workout(bench, curl.copy(plannedSets = 0)).currentLift("curl")?.id)
        assertNull(workout(curl.copy(plannedSets = 0)).currentLift("curl"))
    }
}
