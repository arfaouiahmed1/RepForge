package com.repforge.feature.food

import org.junit.Assert.assertEquals
import org.junit.Test

class PortionTest {
    @Test
    fun `one step more adds ten grams`() {
        assertEquals(110, oneStepMore(100))
    }

    @Test
    fun `one step more stops at the largest weight the field can hold`() {
        assertEquals(9_990, oneStepMore(9_980))
        assertEquals(9_999, oneStepMore(9_990))
        assertEquals(9_999, oneStepMore(9_999))
    }
}
