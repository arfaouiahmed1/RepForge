package com.repforge.feature.library

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibrarySearchTest {
    private val texts = listOf("Bench press", "Chest", "Barbell")

    @Test
    fun `every word has to appear somewhere`() {
        assertTrue(matches("bench barbell", texts))
        assertFalse(matches("bench cable", texts))
    }

    @Test
    fun `case and extra spaces do not matter`() {
        assertTrue(matches("  CHEST  ", texts))
        assertTrue(matches("", texts))
    }
}
