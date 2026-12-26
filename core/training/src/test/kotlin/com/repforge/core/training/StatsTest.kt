package com.repforge.core.training

import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.Muscle
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutSet
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val paris = ZoneId.of("Europe/Paris")
private val newYork = ZoneId.of("America/New_York")

private fun date(text: String) = LocalDate.parse(text)

private fun session(start: String, vararg sets: WorkoutSet, finished: Boolean = true): Workout {
    val startedAt = Instant.parse(start)
    return workout(lift(*sets)).copy(
        id = start,
        startedAt = startedAt,
        endedAt = if (finished) startedAt.plusSeconds(3_600) else null,
    )
}

private fun reading(at: String, weight: Double) = BodyWeightEntry(at, Instant.parse(at), kg(weight))

class StatsTest {
    @Test
    fun keepsTheBestMaxOfEachDayOldestFirst() {
        val workouts =
            listOf(
                session("2026-03-12T10:00:00Z", set(100.0, 6)),
                session("2026-03-10T08:00:00Z", set(100.0, 5)),
                session("2026-03-10T18:00:00Z", set(105.0, 3)),
                session("2026-03-11T10:00:00Z", set(100.0, 16)),
                session("2026-03-13T10:00:00Z", set(200.0, 1), finished = false),
            )

        val history = strengthHistory(workouts, "bench", ZoneOffset.UTC)

        assertEquals(
            listOf(
                StrengthPoint(date("2026-03-10"), Weight(116_667)),
                StrengthPoint(date("2026-03-12"), kg(120.0)),
            ),
            history,
        )
    }

    @Test
    fun datesAWorkoutByItsLocalStart() {
        val lateEvening = listOf(session("2026-03-11T03:30:00Z", set(100.0, 1)))

        assertEquals(date("2026-03-10"), strengthHistory(lateEvening, "bench", newYork).single().date)
        assertEquals(date("2026-03-11"), strengthHistory(lateEvening, "bench", ZoneOffset.UTC).single().date)
    }

    @Test
    fun picksTheEarliestOfEquallyGoodSets() {
        val first = set(100.0, 5).copy(id = "first", completedAt = Instant.parse("2026-03-01T10:00:00Z"))
        val again = first.copy(id = "again", completedAt = Instant.parse("2026-03-08T10:00:00Z"))
        val workouts =
            listOf(
                session("2026-03-08T09:00:00Z", again, set(60.0, 5)),
                session("2026-03-01T09:00:00Z", first),
                session("2026-03-09T09:00:00Z", set(200.0, 1), finished = false),
            )

        assertEquals(first, bestSet(workouts, "bench"))
        assertNull(bestSet(workouts, "squat"))
        assertNull(bestSet(emptyList(), "bench"))
    }

    @Test
    fun averagesTheLastReadingOfSevenDays() {
        val entries =
            listOf(
                reading("2026-03-08T07:00:00Z", 84.0),
                reading("2026-03-01T20:00:00Z", 80.0),
                reading("2026-03-01T07:00:00Z", 90.0),
                reading("2026-03-07T07:00:00Z", 82.0),
            )

        assertEquals(
            listOf(
                BodyWeightPoint(date("2026-03-01"), kg(80.0), kg(80.0)),
                BodyWeightPoint(date("2026-03-07"), kg(82.0), kg(81.0)),
                BodyWeightPoint(date("2026-03-08"), kg(84.0), kg(83.0)),
            ),
            bodyWeightTrend(entries, ZoneOffset.UTC),
        )
        assertEquals(emptyList<BodyWeightPoint>(), bodyWeightTrend(emptyList(), ZoneOffset.UTC))
    }

    @Test
    fun countsWeeksFromTheFirstFinishedWorkoutAndKeepsGaps() {
        val workouts =
            listOf(
                session("2026-03-03T10:00:00Z", set(100.0, 5), finished = false),
                session("2026-03-10T10:00:00Z", set(100.0, 5)),
                session("2026-03-24T10:00:00Z", set(100.0, 4)),
            )
        val today = date("2026-03-25")

        assertEquals(
            listOf(
                WeekCount(date("2026-03-09"), 1, 3),
                WeekCount(date("2026-03-16"), 0, 3),
                WeekCount(date("2026-03-23"), 1, 3),
            ),
            weeklyConsistency(workouts, 3, ZoneOffset.UTC, today, 4),
        )
        assertEquals(
            listOf(date("2026-03-16") to Weight.Zero, date("2026-03-23") to kg(400.0)),
            tonnagePerWeek(workouts, ZoneOffset.UTC, today, 2),
        )
    }

    @Test
    fun hasNoWeeksBeforeAnyFinishedWorkout() {
        val running = listOf(session("2026-03-24T10:00:00Z", set(100.0, 5), finished = false))
        val today = date("2026-03-25")

        assertEquals(emptyList<WeekCount>(), weeklyConsistency(running, 3, ZoneOffset.UTC, today, 4))
        assertEquals(emptyList<Pair<LocalDate, Weight>>(), tonnagePerWeek(emptyList(), ZoneOffset.UTC, today, 4))
    }

    @Test
    fun splitsWeeksAtLocalMidnightAcrossTheClockChange() {
        val sunday = session("2026-03-29T21:30:00Z", set(100.0, 5))
        val monday = session("2026-03-29T22:30:00Z", set(100.0, 5))
        val running = session("2026-03-24T10:00:00Z", set(100.0, 5), finished = false)
        val workouts = listOf(monday, running, sunday)

        assertEquals(listOf(sunday), workoutsInWeek(workouts, paris, date("2026-03-23")))
        assertEquals(listOf(monday), workoutsInWeek(workouts, paris, date("2026-04-05")))
        assertEquals(listOf(sunday, monday), workoutsInWeek(workouts, ZoneOffset.UTC, date("2026-03-29")))
    }

    @Test
    fun usualSetsAreTheMiddleOfFinishedWeeks() {
        val today = date("2026-03-25")
        fun week(monday: String, count: Int) =
            session("${monday}T10:00:00Z", *List(count) { set(100.0, 5) }.toTypedArray())
        // Nothing in the week of 16 February, and the present week is not over.
        val workouts = listOf(
            week("2026-02-09", 12),
            week("2026-02-23", 9),
            week("2026-03-02", 10),
            week("2026-03-09", 11),
            week("2026-03-16", 10),
            week("2026-03-23", 2),
        )

        val usual = usualSets(workouts, ZoneOffset.UTC, today)

        assertEquals(9.0..11.0, usual[Muscle.Chest])
        assertEquals(4.5..5.5, usual[Muscle.Triceps])
        assertEquals("Two finished weeks", emptyMap<Any, Any>(), usualSets(workouts.takeLast(3), ZoneOffset.UTC, today))
    }
}
