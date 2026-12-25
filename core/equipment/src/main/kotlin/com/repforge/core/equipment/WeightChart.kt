package com.repforge.core.equipment

import com.repforge.core.designsystem.component.ChartPoint
import com.repforge.core.model.Weight
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Places weights along a chart by their dates, which must be in order. */
fun weightChartPoints(weights: List<Pair<LocalDate, Weight>>): List<ChartPoint> {
    val first = weights.firstOrNull()?.first ?: return emptyList()
    val span = ChronoUnit.DAYS.between(first, weights.last().first).coerceAtLeast(1)
    return weights.map { (date, weight) ->
        ChartPoint(ChronoUnit.DAYS.between(first, date).toFloat() / span, weight.grams.toFloat())
    }
}
