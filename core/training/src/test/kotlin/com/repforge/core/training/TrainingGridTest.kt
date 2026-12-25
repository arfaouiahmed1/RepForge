package com.repforge.core.training

import com.repforge.core.model.Workout
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A Wednesday. */
private val today = LocalDate.parse("2026-03-18")

private fun trained(date: String, weight: Double, reps: Int = 5): Workout {
    val start = Instant.parse("${date}T10:00:00Z")
    return workout(lift(set(weight, reps))).copy(id = date, startedAt = start, endedAt = start.plusSeconds(3_600))
}

class TrainingGridTest {
    private fun grid(vararg workouts: Workout, weeks: Int = 2) =
        trainingGrid(workouts.toList(), ZoneOffset.UTC, today, weeks).associateBy { it.date.toString() }

    @Test
    fun startsOnAMondayAndEndsToday() {
        val days = trainingGrid(emptyList(), ZoneOffset.UTC, today, weeks = 2)

        assertEquals(LocalDate.parse("2026-03-09"), days.first().date)
        assertEquals(today, days.last().date)
        assertEquals(10, days.size)
        assertTrue(days.all { it.level == 0 && !it.isBest })
    }

    @Test
    fun brighterMeansMoreLifted() {
        val days = grid(trained("2026-03-09", 50.0), trained("2026-03-11", 60.0), trained("2026-03-13", 70.0))

        assertEquals(listOf(1, 2, 3), listOf("2026-03-09", "2026-03-11", "2026-03-13").map { days.getValue(it).level })
        assertEquals(0, days.getValue("2026-03-10").level)
    }

    @Test
    fun theOnlyWorkoutIsBright() {
        assertEquals(TOP_TRAINING_LEVEL, grid(trained("2026-03-11", 60.0)).getValue("2026-03-11").level)
    }

    @Test
    fun aBestBeatsAnEarlierRecordEvenOneOutsideTheGrid() {
        val days = grid(trained("2026-01-05", 100.0), trained("2026-03-09", 90.0), trained("2026-03-16", 102.5))

        assertEquals(listOf("2026-03-16"), days.filterValues { it.isBest }.keys.toList())
    }

    @Test
    fun theFirstSessionIsNoBest() {
        assertTrue(grid(trained("2026-03-16", 100.0)).values.none { it.isBest })
    }

    @Test
    fun countsCompleteWeeksInARow() {
        val history = listOf("2026-02-23", "2026-03-02", "2026-03-04", "2026-03-09", "2026-03-11").map {
            trained(it, 60.0)
        }

        assertEquals(2, weeksOnPlan(history, plannedPerWeek = 2, ZoneOffset.UTC, today))
        assertEquals(3, weeksOnPlan(history, plannedPerWeek = 1, ZoneOffset.UTC, today))
        val thisWeek = history + trained("2026-03-16", 60.0) + trained("2026-03-17", 60.0)
        assertEquals(3, weeksOnPlan(thisWeek, plannedPerWeek = 2, ZoneOffset.UTC, today))
        assertEquals(0, weeksOnPlan(history, plannedPerWeek = 0, ZoneOffset.UTC, today))
    }
}
