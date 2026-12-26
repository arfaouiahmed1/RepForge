package com.repforge.core.training

import com.repforge.core.model.PlanDay
import com.repforge.core.model.Workout
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

private const val REPEAT_COOLDOWN_DAYS = 2L

/**
 * The plan day that comes up first from [today] on; the ones already [done] today wait a week. Days
 * without a weekday come after those with one. When [lastTrained] is supplied, a day trained within the
 * last two days is pushed back so training off-schedule rotates forward instead of repeating it.
 */
fun nextDay(
    days: List<PlanDay>,
    today: LocalDate,
    done: Set<String> = emptySet(),
    lastTrained: Map<String, LocalDate> = emptyMap(),
): PlanDay? = days
    .filter { it.exercises.isNotEmpty() }
    .minByOrNull { day ->
        val base = day.daysAway(today, done) ?: (2 * DayOfWeek.entries.size)
        val last = lastTrained[day.id]
        val recentlyTrained = last != null && ChronoUnit.DAYS.between(last, today) in 0..REPEAT_COOLDOWN_DAYS
        if (recentlyTrained) base + DayOfWeek.entries.size else base
    }

/** Null for a day without a weekday. */
fun PlanDay.daysAway(today: LocalDate, done: Set<String>): Int? {
    val days = weekday?.let { daysUntil(it, today) } ?: return null
    return if (days == 0 && id in done) DayOfWeek.entries.size else days
}

/** The ids of the plan days trained on [date]. */
fun List<Workout>.daysDoneOn(date: LocalDate, zone: ZoneId): Set<String> =
    filter { it.startedAt.atZone(zone).toLocalDate() == date }.mapNotNull { it.planDayId }.toSet()

/** When each plan day was last trained, by day id. */
fun List<Workout>.lastTrained(zone: ZoneId): Map<String, LocalDate> = filter { it.planDayId != null }
    .groupBy({ it.planDayId.orEmpty() }, { it.startedAt.atZone(zone).toLocalDate() })
    .mapValues { (_, dates) -> dates.max() }

internal fun daysUntil(weekday: DayOfWeek, today: LocalDate): Int =
    ChronoUnit.DAYS.between(today, today.with(TemporalAdjusters.nextOrSame(weekday))).toInt()
