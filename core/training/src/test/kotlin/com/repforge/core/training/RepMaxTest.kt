package com.repforge.core.training

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RepMaxTest {
    @Test
    fun effortAdjustedMaxCountsRepsLeft() {
        val raw = estimatedMax(kg(100.0), reps = 5)
        val adjusted = effortAdjustedMax(kg(100.0), reps = 5, repsLeft = 3)

        assertEquals(estimatedMax(kg(100.0), reps = 8), adjusted)
        assertTrue(adjusted > raw)
        assertEquals(raw, effortAdjustedMax(kg(100.0), reps = 5, repsLeft = 0))
    }

    @Test
    fun repMaxTableDecreasesWithReps() {
        val table = repMaxTable(kg(100.0))

        assertEquals(listOf(1, 3, 5, 8, 10, 12), table.map { it.first })
        assertEquals(kg(100.0), table.first().second)
        val weights = table.map { it.second.grams }
        assertTrue(weights.zipWithNext().all { (a, b) -> b < a })
    }
}
