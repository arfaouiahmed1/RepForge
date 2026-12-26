package com.repforge.core.training

import com.repforge.core.model.Weight
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val today = LocalDate.parse("2026-03-30")

/** One value a week, the last one today. */
private fun weekly(vararg kilos: Double): List<Pair<LocalDate, Weight>> =
    kilos.mapIndexed { index, value -> today.minusWeeks(kilos.lastIndex - index.toLong()) to kg(value) }

private fun strength(vararg kilos: Double) = weekly(*kilos).map { (date, max) -> StrengthPoint(date, max) }

class ForecastTest {
    @Test
    fun continuesASteadyRiseButSlower() {
        val result = checkNotNull(forecast(weekly(90.0, 91.0, 92.0, 93.0, 94.0, 95.0, 96.0), today, weeks = 4))

        assertEquals(1_000.0, result.perWeek.toDouble(), 1.0)
        assertEquals(97_000.0, result.points.first().expected.grams.toDouble(), 5.0)
        val gains = result.points.map { it.expected.grams }.zipWithNext { a, b -> b - a }
        assertTrue("Each week adds less than the one before: $gains", gains.zipWithNext().all { (a, b) -> b < a })
    }

    @Test
    fun theBandGrowsWithDistanceAndScatter() {
        val calm = checkNotNull(forecast(weekly(90.0, 91.2, 91.8, 93.1, 93.9, 95.0), today, weeks = 4))
        val wild = checkNotNull(forecast(weekly(88.0, 94.0, 89.0, 96.0, 91.0, 97.0), today, weeks = 4))

        fun ForecastPoint.width() = high.grams - low.grams
        assertTrue(calm.points.last().width() > calm.points.first().width())
        assertTrue(wild.points.first().width() > calm.points.first().width())
        assertTrue(wild.points.all { it.low <= it.expected && it.expected <= it.high })
    }

    @Test
    fun theBandStartsWideAtTheLastMeasuredDay() {
        val history = weekly(88.0, 94.0, 89.0, 96.0, 91.0, 97.0)

        val start = checkNotNull(forecast(history, today, weeks = 4)).start

        assertEquals(history.last(), start.date to start.expected)
        assertTrue("Single days scatter by more than a kilogram", start.high.grams - start.low.grams > 2_000)
    }

    @Test
    fun recentWeeksCountMore() {
        val turned = weekly(90.0, 92.0, 94.0, 96.0, 98.0, 98.0, 98.0, 98.0, 98.0)
        val steady = weekly(90.0, 91.0, 92.0, 93.0, 94.0, 95.0, 96.0, 97.0, 98.0)

        assertTrue(forecast(turned, today, 1)!!.perWeek < forecast(steady, today, 1)!!.perWeek)
    }

    @Test
    fun saysNothingWithoutEnoughToGoOn() {
        assertNull("five days", forecast(weekly(90.0, 91.0, 92.0, 93.0, 94.0), today, 4))
        val oneWeek = List(6) { today.minusDays(5L - it) to kg(80.0 + it) }
        assertNull("six days in one week", forecast(oneWeek, today, 4))
        val old = weekly(90.0, 91.0, 92.0, 93.0, 94.0, 95.0)
        assertNull("nothing for a month", forecast(old, today.plusWeeks(4), 4))
    }

    @Test
    fun neverGoesBelowZero() {
        val falling = checkNotNull(forecast(weekly(12.0, 10.0, 8.0, 6.0, 4.0, 2.0), today, weeks = 4))

        assertEquals(Weight(0), falling.points.last().low)
        assertTrue(falling.perWeek < 0)
    }

    @Test
    fun aPlateauNeedsTimeAndTries() {
        assertEquals(
            Plateau(weeks = 5, sessions = 5),
            plateau(strength(95.0, 100.0, 98.0, 99.0, 100.0, 97.0, 99.0), today),
        )
        assertNull("still rising", plateau(strength(95.0, 96.0, 97.0, 98.0, 99.0, 100.0), today))
        assertNull("too few tries", plateau(strength(100.0, 99.0, 98.0), today))
        assertNull(plateau(emptyList(), today))
        assertNotNull(plateau(strength(100.0, 99.0, 98.0, 99.0, 98.0), today))
        assertNull(
            "rising trend after one lucky day is not a plateau",
            plateau(strength(105.0, 95.0, 96.0, 97.0, 98.0, 99.0, 100.0), today),
        )
    }
}
