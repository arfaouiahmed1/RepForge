package com.repforge.feature.you

import com.repforge.core.model.Weight
import java.time.Duration
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeighInTest {
    private val last = weighIn("2026-03-01T08:00:00Z", 80.0)
    private val nextDay = last.measuredAt + Duration.ofDays(1)

    @Test
    fun `a heavy dinner is no jump but a wrong digit is`() {
        assertFalse(isBigJump(last, Weight.kg(82.5), nextDay))
        assertTrue(isBigJump(last, Weight.kg(90.0), nextDay))
        assertTrue(isBigJump(last, Weight.kg(8.0), nextDay))
    }

    @Test
    fun `time makes room for a larger change up to a limit`() {
        assertFalse(isBigJump(last, Weight.kg(70.0), last.measuredAt + Duration.ofDays(84)))
        assertTrue(isBigJump(last, Weight.kg(50.0), last.measuredAt + Duration.ofDays(3_650)))
    }
}
