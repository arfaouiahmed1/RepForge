package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Muscle
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextDayTest {
    private val thursday = LocalDate.of(2026, 12, 24)
    private val squat =
        Exercise("squat", "Back squat", EquipmentKind.Barbell, Muscle.Quads, emptySet(), 180, emptyList())
    private val lifts = listOf(PlannedExercise("planned", squat, 3, 4..6, 180, 1..2))

    @Test
    fun `today's workout comes first`() {
        val days = listOf(day("Legs", DayOfWeek.MONDAY), day("Push", DayOfWeek.THURSDAY))

        assertEquals("Push", nextDay(days, thursday)?.name)
        assertEquals(0, daysUntil(DayOfWeek.THURSDAY, thursday))
    }

    @Test
    fun `the search wraps into next week`() {
        val days = listOf(day("Pull", DayOfWeek.WEDNESDAY), day("Legs", DayOfWeek.MONDAY))

        assertEquals("Legs", nextDay(days, thursday)?.name)
        assertEquals(6, daysUntil(DayOfWeek.WEDNESDAY, thursday))
    }

    @Test
    fun `a workout already done today makes way for the next one`() {
        val days = listOf(day("Push", DayOfWeek.THURSDAY), day("Legs", DayOfWeek.MONDAY))

        assertEquals("Legs", nextDay(days, thursday, done = setOf("Push"))?.name)
        assertEquals("Push", nextDay(days.take(1), thursday, done = setOf("Push"))?.name)
    }

    @Test
    fun `days without lifts are skipped and days without a weekday come last`() {
        val empty = PlanDay("Rest", "Rest", DayOfWeek.THURSDAY, emptyList())

        val days = listOf(empty, day("Extra", null), day("Pull", DayOfWeek.WEDNESDAY))

        assertEquals("Pull", nextDay(days, thursday)?.name)
        assertNull(nextDay(listOf(empty), thursday))
    }

    @Test
    fun `a day trained off-schedule rotates forward instead of repeating`() {
        val monday = LocalDate.of(2026, 12, 28)
        val days = listOf(day("Legs", DayOfWeek.MONDAY), day("Push", DayOfWeek.WEDNESDAY))
        val trained = mapOf("Legs" to monday.minusDays(2))

        assertEquals("Push", nextDay(days, monday, lastTrained = trained)?.name)
    }

    private fun day(name: String, weekday: DayOfWeek?) = PlanDay(name, name, weekday, lifts)
}
