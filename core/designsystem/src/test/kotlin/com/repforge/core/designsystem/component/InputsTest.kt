package com.repforge.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InputsTest {
    @Test
    fun `amounts take a comma and refuse nonsense`() {
        assertEquals(12.5, checkNotNull(parseAmount(" 12,5 ")), 0.0)
        assertNull(parseAmount("-1"))
        assertNull(parseAmount("NaN"))
        assertNull(parseAmount("."))
        assertNull(parseAmount(""))
    }

    @Test
    fun `typing keeps digits and one separator`() {
        assertEquals("82.45", numberTyped("82.4.5 kg", hasDecimals = true, longest = 7))
        assertEquals("8245", numberTyped("82,45", hasDecimals = false, longest = 7))
        assertEquals("123", numberTyped("12345", hasDecimals = false, longest = 3))
    }

    @Test
    fun `a step stops at the ends of the range`() {
        assertEquals(9_990, stepped(9_980, 10, 1..9_999))
        assertEquals(9_999, stepped(9_990, 10, 1..9_999))
        assertEquals(1, stepped(5, -10, 1..9_999))
    }

    @Test
    fun `one end of a range takes the other along`() {
        assertEquals(7..7, (6..6).withStartMoved(1, 1..50))
        assertEquals(5..6, (4..6).withStartMoved(1, 1..50))
        assertEquals(3..3, (4..4).withEndMoved(-1, 1..50))
        assertEquals(4..50, (4..50).withEndMoved(1, 1..50))
    }
}
