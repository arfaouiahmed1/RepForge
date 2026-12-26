package com.repforge.core.training

import com.repforge.core.model.Weight
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Fewer measured days than this, or a shorter stretch, say nothing about where a number is heading. */
private const val MIN_DAYS = 6
private const val MIN_SPAN_DAYS = 21L

private const val WINDOW_DAYS = 120L
private const val STALE_DAYS = 21L
private const val DAYS_PER_WEEK = 7.0

/** A day four weeks back counts half as much as today. */
private const val HALF_LIFE_DAYS = 28.0

/** Progress slows down: each week ahead adds this share of the week before it. */
private const val WEEKLY_DAMPING = 0.92

/** Eight times out of ten the result should land inside the band. */
private const val NORMAL_QUANTILE = 1.2816

private const val PLATEAU_WEEKS = 4L
private const val PLATEAU_SESSIONS = 4

/** Less than 0.2% of the best per week counts as flat. */
private const val PLATEAU_MAX_WEEKLY_GAIN = 0.002

data class ForecastPoint(val date: LocalDate, val expected: Weight, val low: Weight, val high: Weight)

/**
 * Weekly [points] ahead. [perWeek] is the present pace in grams a week, negative when going down. [start] is the last
 * measured day, where single results already scatter.
 */
data class Forecast(val perWeek: Int, val points: List<ForecastPoint>, val start: ForecastPoint)

/** The best is [weeks] weeks old, and [sessions] sessions since then have not beaten it. */
data class Plateau(val weeks: Int, val sessions: Int)

/**
 * Continues a series of daily values, oldest first, for [weeks] weeks after [today]. It fits a line in which
 * recent days weigh more, and flattens that line the further it goes. Null when there is too little to go on,
 * or when the last value is older than three weeks.
 */
fun forecast(history: List<Pair<LocalDate, Weight>>, today: LocalDate, weeks: Int): Forecast? {
    val recent = history.filter { (date, _) -> date > today.minusDays(WINDOW_DAYS) && date <= today }
    if (recent.size < MIN_DAYS) return null
    val first = recent.first().first
    val last = recent.last().first
    if (ChronoUnit.DAYS.between(first, last) < MIN_SPAN_DAYS || last < today.minusDays(STALE_DAYS)) return null

    val line = fitLine(
        recent.map { (date, value) -> ChronoUnit.DAYS.between(today, date).toDouble() to value.grams.toDouble() },
    )
    val points = (1..weeks).map { week ->
        val days = week * DAYS_PER_WEEK
        val damped = DAYS_PER_WEEK * (1..week).sumOf { WEEKLY_DAMPING.pow(it - 1) }
        val expected = line.at(damped)
        val margin = line.margin(days)
        ForecastPoint(
            today.plusDays(days.toLong()),
            grams(expected),
            grams(expected - margin),
            grams(expected + margin),
        )
    }
    val lastDay = ChronoUnit.DAYS.between(today, last).toDouble()
    val margin = line.margin(lastDay)
    val measured = recent.last().second
    val start = ForecastPoint(last, measured, grams(measured.grams - margin), grams(measured.grams + margin))
    return Forecast((line.slope * DAYS_PER_WEEK).roundToInt(), points, start)
}

/**
 * Null while the best is recent, while too few sessions have tried to beat it, or while the recent trend
 * since that best is clearly rising (avoiding false alarms after one unusually good session).
 */
fun plateau(history: List<StrengthPoint>, today: LocalDate): Plateau? {
    val best = history.maxByOrNull { it.max } ?: return null
    val sessions = history.count { it.date > best.date }
    val weeks = ChronoUnit.WEEKS.between(best.date, today)
    val isTraining = history.last().date >= today.minusDays(STALE_DAYS)
    if (weeks < PLATEAU_WEEKS || sessions < PLATEAU_SESSIONS || !isTraining) return null
    val sinceBest = history.filter { it.date >= best.date }
    if (sinceBest.first().date == sinceBest.last().date) return Plateau(weeks.toInt(), sessions)
    val trend = fitLine(
        sinceBest.map { ChronoUnit.DAYS.between(today, it.date).toDouble() to it.max.grams.toDouble() },
    )
    val isRising = trend.slope * DAYS_PER_WEEK > best.max.grams * PLATEAU_MAX_WEEKLY_GAIN
    return if (isRising) null else Plateau(weeks.toInt(), sessions)
}

private fun grams(value: Double) = Weight(max(0, value.roundToInt()))

private class Line(
    val slope: Double,
    private val meanX: Double,
    private val meanY: Double,
    private val spreadX: Double,
    private val scatter: Double,
    private val samples: Double,
) {
    fun at(x: Double) = meanY + slope * (x - meanX)

    /** Half the width of the band at [x]: the scatter of single days plus the doubt about the line itself. */
    fun margin(x: Double): Double {
        val freedom = max(samples - 2, 1.0)
        // Student's t for few samples, from its first correction to the normal quantile.
        val quantile = NORMAL_QUANTILE + (NORMAL_QUANTILE.pow(3) + NORMAL_QUANTILE) / (4 * freedom)
        return quantile * scatter * sqrt(1 + 1 / samples + (x - meanX).pow(2) / (samples * spreadX))
    }
}

/** Least squares over (days from today, value), weighted by age. */
private fun fitLine(points: List<Pair<Double, Double>>): Line {
    val weights = points.map { (x, _) -> 0.5.pow(-x / HALF_LIFE_DAYS) }
    val total = weights.sum()
    fun mean(value: (Pair<Double, Double>) -> Double) = points.indices.sumOf { weights[it] * value(points[it]) } / total
    val meanX = mean { it.first }
    val meanY = mean { it.second }
    val spreadX = mean { (it.first - meanX).pow(2) }
    val slope = mean { (it.first - meanX) * (it.second - meanY) } / spreadX
    // How many equally weighted days would say as much.
    val samples = total.pow(2) / weights.sumOf { it.pow(2) }
    val residual = mean { (x, y) -> (y - meanY - slope * (x - meanX)).pow(2) }
    val scatter = sqrt(residual * samples / max(samples - 2, 1.0))
    return Line(slope, meanX, meanY, spreadX, scatter, samples)
}
