package com.repforge.feature.stats

import com.repforge.core.model.FoodTarget
import com.repforge.core.model.MealEntry
import com.repforge.core.model.Weight
import java.time.LocalDate
import kotlin.math.roundToInt

/** One day of eating. The numbers are null when nothing was logged. */
data class FoodDay(
    val date: LocalDate,
    val kcal: Double?,
    val protein: Double?,
    val hasUnknownKcal: Boolean = false,
    val carbs: Double? = null,
    val fat: Double? = null,
)

data class FoodStats(
    /** Oldest first; the last one is today. */
    val days: List<FoodDay>,
    val target: FoodTarget?,
    /** Over finished days with something logged; null without one. */
    val averageKcal: Double?,
    /** Finished days that had a target, and how many of them ended inside its calorie band. */
    val daysWithTarget: Int,
    val daysOnKcal: Int,
    /** The same for days whose target had protein. */
    val daysWithProtein: Int,
    val daysOnProtein: Int,
    val proteinPerKg: Double?,
    /** Finished days where at least one logged food had no calorie value. */
    val unknownKcalDays: Int = 0,
)

/** Today is left out of the averages: half a day would pull them down. */
internal fun foodStats(
    entries: List<MealEntry>,
    targets: List<FoodTarget>,
    bodyWeight: Weight?,
    firstDay: LocalDate,
    today: LocalDate,
): FoodStats {
    val byDay = entries.groupBy { it.date }
    val days = generateSequence(firstDay) { it.plusDays(1) }.takeWhile { !it.isAfter(today) }.map { date ->
        val eaten = byDay[date]
        FoodDay(
            date = date,
            kcal = eaten?.sumOf { it.nutrients.kcal ?: 0.0 },
            protein = eaten?.sumOf { it.nutrients.protein ?: 0.0 },
            hasUnknownKcal = eaten?.any { it.nutrients.kcal == null } == true,
            carbs = eaten?.mapNotNull { it.nutrients.carbs }?.ifEmpty { null }?.sum(),
            fat = eaten?.mapNotNull { it.nutrients.fat }?.ifEmpty { null }?.sum(),
        )
    }.toList()
    val finished = days.filter { it.date < today && it.kcal != null }
    fun targetOn(date: LocalDate) = targets.lastOrNull { !it.validFrom.isAfter(date) }
    val measured = finished.mapNotNull { day -> targetOn(day.date)?.let { day to it } }
    val withProtein = measured.filter { (_, target) -> target.protein > 0 }
    val protein = finished.mapNotNull { it.protein }.ifEmpty { null }?.average()
    return FoodStats(
        days = days,
        target = targetOn(today),
        averageKcal = finished.mapNotNull { it.kcal }.ifEmpty { null }?.average(),
        daysWithTarget = measured.size,
        daysOnKcal = measured.count { (day, target) -> (day.kcal ?: 0.0).roundToInt() in target.kcalRange },
        daysWithProtein = withProtein.size,
        daysOnProtein = withProtein.count { (day, target) -> (day.protein ?: 0.0) >= target.protein },
        proteinPerKg = if (protein == null || bodyWeight == null) null else protein * GRAMS_PER_KG / bodyWeight.grams,
        unknownKcalDays = finished.count { it.hasUnknownKcal },
    )
}

private const val GRAMS_PER_KG = 1000
