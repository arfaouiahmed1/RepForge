package com.repforge.core.equipment

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.repforge.core.designsystem.component.ChartPoint
import com.repforge.core.designsystem.component.ChartRange
import com.repforge.core.designsystem.component.LineChart
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import com.repforge.core.training.Forecast
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

/** Weights by date, oldest first, and where [forecast] sees them going. Tapping a day shows its value. */
@Composable
fun WeightChart(
    history: List<Pair<LocalDate, Weight>>,
    forecast: Forecast?,
    unit: WeightUnit,
    color: Color,
    modifier: Modifier = Modifier,
) {
    if (history.isEmpty()) return
    var selected by rememberSaveable(history.size) { mutableIntStateOf(history.lastIndex) }
    val name = unitName(unit)
    val (date, weight) = history[selected.coerceIn(history.indices)]
    val start = history.first().first
    val ahead = forecast?.let { listOf(it.start) + it.points }.orEmpty()
    val span = ChronoUnit.DAYS.between(start, ahead.lastOrNull()?.date ?: history.last().first).coerceAtLeast(1)
    fun position(day: LocalDate) = ChronoUnit.DAYS.between(start, day).toFloat() / span
    LineChart(
        points = history.map { (day, value) -> ChartPoint(position(day), value.grams.toFloat()) },
        selected = selected,
        onSelect = { selected = it },
        label = stringResource(R.string.weight_on_day, weight.formatEstimate(unit), name, date.mediumText()),
        contentDescription = stringResource(
            R.string.weight_from_to,
            history.first().second.formatEstimate(unit),
            history.last().second.formatEstimate(unit),
            name,
        ),
        color = color,
        modifier = modifier,
        ahead = ahead.map {
            ChartRange(
                position = position(it.date),
                value = it.expected.grams.toFloat(),
                low = it.low.grams.toFloat(),
                high = it.high.grams.toFloat(),
            )
        },
    )
}

/** "104 kg by 22 Jan 2026, most likely 101 to 107". */
@Composable
fun forecastText(forecast: Forecast, unit: WeightUnit): String {
    val end = forecast.points.last()
    return stringResource(
        R.string.weight_forecast,
        end.expected.formatEstimate(unit),
        unitName(unit),
        end.date.mediumText(),
        end.low.formatEstimate(unit),
        end.high.formatEstimate(unit),
    )
}

/** An estimate does not deserve more than a tenth. */
fun Weight.formatEstimate(unit: WeightUnit): String {
    val step = unit.grams / 10
    return Weight((Math.round(grams / step) * step).toInt()).format(unit)
}

@Composable
fun LocalDate.mediumText(): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(LocalLocale.current.platformLocale).format(this)
