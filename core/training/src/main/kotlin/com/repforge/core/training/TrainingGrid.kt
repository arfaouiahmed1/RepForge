package com.repforge.core.training

import com.repforge.core.model.Workout
import java.time.LocalDate
import java.time.ZoneId

/** The strongest [TrainingDay.level]. */
const val TOP_TRAINING_LEVEL = 3

/** One square of the grid. [level] is 0 without a workout, then 1 to 3 by how much was lifted. */
data class TrainingDay(val date: LocalDate, val level: Int, val isBest: Boolean)

/**
 * Every day from the Monday [weeks] weeks back up to [today]. Levels compare the lifter with themselves: the
 * days shown are split into thirds by weight moved. A best is a day on which any lift passed its own record.
 */
fun trainingGrid(workouts: List<Workout>, zone: ZoneId, today: LocalDate, weeks: Int): List<TrainingDay> {
    val byDay = workouts.finished().groupBy { it.day(zone) }
    val start = today.weekStart().minusWeeks(weeks - 1L)
    val lifted = byDay.filterKeys { it in start..today }
        .mapValues { (_, sameDay) -> sameDay.sumOf { it.tonnage().grams.toLong() } }
    val ranked = lifted.values.sorted()
    val bests = daysWithBest(byDay)
    return generateSequence(start) { it.plusDays(1) }
        .takeWhile { it <= today }
        .map { date ->
            val amount = lifted[date]
            // Rounded up, so the only workout so far is a bright one.
            val level = when (amount) {
                null -> 0
                else -> (ranked.count { it <= amount } * TOP_TRAINING_LEVEL + ranked.lastIndex) / ranked.size
            }
            TrainingDay(date, level, date in bests)
        }
        .toList()
}

private fun daysWithBest(byDay: Map<LocalDate, List<Workout>>): Set<LocalDate> {
    val records = mutableMapOf<String, Int>()
    return byDay.toSortedMap().filter { (_, sameDay) ->
        val exercises = sameDay.flatMap { it.lifts }.map { it.exercise.id }.distinct()
        val beaten = exercises.filter { id ->
            val maxes = sameDay.flatMap { it.estimatedMaxes(id) }
            val max = maxes.maxOfOrNull { (_, max) -> max.grams } ?: return@filter false
            val record = records[id]
            records[id] = maxOf(max, record ?: 0)
            // The first session sets the baseline and beats nothing.
            record != null && max > record
        }
        beaten.isNotEmpty()
    }.keys
}

/** Weeks in a row with every planned workout done. The running week counts once it is complete. */
fun weeksOnPlan(workouts: List<Workout>, plannedPerWeek: Int, zone: ZoneId, today: LocalDate): Int {
    if (plannedPerWeek < 1) return 0
    val perWeek = workouts.finished().groupingBy { it.day(zone).weekStart() }.eachCount()
    fun isComplete(week: LocalDate) = (perWeek[week] ?: 0) >= plannedPerWeek
    val current = today.weekStart()
    val before = generateSequence(current.minusWeeks(1)) { it.minusWeeks(1) }.takeWhile(::isComplete).count()
    return before + if (isComplete(current)) 1 else 0
}
