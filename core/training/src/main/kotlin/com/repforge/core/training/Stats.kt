package com.repforge.core.training

import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.Muscle
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutSet
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

private const val TREND_DAYS = 7L
private const val USUAL_WEEKS = 8
private const val FEWEST_USUAL_WEEKS = 3

/**
 * Hard sets a week that suit most people who train for size, from Schoenfeld and others (2017) and Baz-Valle and
 * others (2022). A guide, not a rule: strength needs fewer.
 */
val SETS_GUIDE = 10..20

/** The best estimated max of one training day. */
data class StrengthPoint(val date: LocalDate, val max: Weight)

/** A weigh-in day: the day's last reading and the mean of the readings in the seven days up to it. */
data class BodyWeightPoint(val date: LocalDate, val weight: Weight, val average: Weight)

/** Workouts done in the week starting on Monday [week], against the days the plan has. */
data class WeekCount(val week: LocalDate, val done: Int, val planned: Int)

fun strengthHistory(workouts: List<Workout>, exerciseId: String, zone: ZoneId): List<StrengthPoint> {
    val days = workouts.finished().groupBy { it.day(zone) }.toSortedMap()
    return days.mapNotNull { (date, sameDay) ->
        val best = sameDay.flatMap { it.estimatedMaxes(exerciseId) }.maxOfOrNull { (_, max) -> max }
        best?.let { StrengthPoint(date, it) }
    }
}

/** The set of a finished workout with the highest estimated max; the earliest one on a tie. */
fun bestSet(workouts: List<Workout>, exerciseId: String): WorkoutSet? {
    val estimates = workouts.finished().flatMap { it.estimatedMaxes(exerciseId) }
    return estimates.sortedBy { (set, _) -> set.completedAt }.maxByOrNull { (_, max) -> max }?.first
}

fun bodyWeightTrend(entries: List<BodyWeightEntry>, zone: ZoneId): List<BodyWeightPoint> {
    val lastOfDay =
        entries.sortedBy { it.measuredAt }.associate { it.measuredAt.atZone(zone).toLocalDate() to it.weight }
    return lastOfDay.map { (date, weight) ->
        val window = (0L until TREND_DAYS).mapNotNull { lastOfDay[date.minusDays(it)] }
        val average = window.sumOf { it.grams.toLong() }.toDouble() / window.size
        BodyWeightPoint(date, weight, Weight(average.roundToInt()))
    }
}

/** The last [weeks] weeks up to the one of [today], none of them older than the first finished workout. */
fun weeklyConsistency(
    workouts: List<Workout>,
    plannedPerWeek: Int,
    zone: ZoneId,
    today: LocalDate,
    weeks: Int,
): List<WeekCount> {
    val byWeek = workouts.finished().groupBy { it.day(zone).weekStart() }
    return recentWeeks(byWeek.keys, today, weeks).map { week ->
        WeekCount(week, byWeek[week].orEmpty().size, plannedPerWeek)
    }
}

/** The same weeks as [weeklyConsistency]. */
fun tonnagePerWeek(workouts: List<Workout>, zone: ZoneId, today: LocalDate, weeks: Int): List<Pair<LocalDate, Weight>> {
    val byWeek = workouts.finished().groupBy { it.day(zone).weekStart() }
    return recentWeeks(byWeek.keys, today, weeks).map { week ->
        val grams = byWeek[week].orEmpty().fold(0) { sum, workout -> Math.addExact(sum, workout.tonnage().grams) }
        week to Weight(grams)
    }
}

/** Oldest first. */
fun workoutsInWeek(workouts: List<Workout>, zone: ZoneId, day: LocalDate): List<Workout> {
    val week = day.weekStart()
    return workouts.finished().filter { it.day(zone).weekStart() == week }.sortedBy { it.startedAt }
}

/**
 * How many sets a week each muscle usually gets: the middle half of the last finished weeks before the one of
 * [today]. A week without the muscle counts as none. Empty until there are three such weeks.
 */
fun usualSets(workouts: List<Workout>, zone: ZoneId, today: LocalDate): Map<Muscle, ClosedFloatingPointRange<Double>> {
    val byWeek = workouts.finished().groupBy { it.day(zone).weekStart() }
    val weeks = recentWeeks(byWeek.keys, today, USUAL_WEEKS + 1).dropLast(1)
    if (weeks.size < FEWEST_USUAL_WEEKS) return emptyMap()
    val perWeek = weeks.map { setsPerMuscle(byWeek[it].orEmpty()) }
    return perWeek.flatMap { it.keys }.distinct().associateWith { muscle ->
        val sets = perWeek.map { it[muscle] ?: 0.0 }.sorted()
        val cut = sets.size / 4
        sets[cut]..sets[sets.lastIndex - cut]
    }
}

internal fun List<Workout>.finished(): List<Workout> = filter { it.endedAt != null }

internal fun Workout.day(zone: ZoneId): LocalDate = startedAt.atZone(zone).toLocalDate()

internal fun LocalDate.weekStart(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

internal fun Workout.estimatedMaxes(exerciseId: String): List<Pair<WorkoutSet, Weight>> =
    lifts.filter { it.exercise.id == exerciseId }.flatMap { lift ->
        lift.sets.mapNotNull { set -> set.estimatedMax(lift.exercise.kind, bodyWeight)?.let { set to it } }
    }

private fun recentWeeks(trained: Set<LocalDate>, today: LocalDate, weeks: Int): List<LocalDate> {
    val first = trained.minOrNull() ?: return emptyList()
    val current = today.weekStart()
    return (weeks - 1 downTo 0).map { current.minusWeeks(it.toLong()) }.filter { it >= first }
}
