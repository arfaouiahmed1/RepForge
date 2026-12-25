package com.repforge.feature.stats

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.BarChart
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.ChartBar
import com.repforge.core.designsystem.component.LineChart
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.unitName
import com.repforge.core.equipment.weightChartPoints
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format

private const val FEWEST_CHART_POINTS = 3

@Composable
internal fun StrengthStats(state: StatsUiState, onSelectLift: (String) -> Unit) {
    val strength = state.strength
    if (strength == null) {
        Text(text = stringResource(R.string.stats_no_strength), style = MaterialTheme.typography.titleMedium)
    } else {
        LiftPicker(state, onSelectLift)
        MaxTile(strength, state.unit)
        MaxChart(strength, state.unit)
    }
    if (state.weeks.isNotEmpty()) {
        ThisWeek(state)
        Tonnage(state)
    }
}

@Composable
private fun LiftPicker(state: StatsUiState, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.lifts.forEach { lift ->
            FilterChip(
                selected = lift.id == state.strength?.exercise?.id,
                onClick = { onSelect(lift.id) },
                label = { Text(lift.name) },
            )
        }
    }
}

@Composable
private fun MaxTile(strength: LiftStrength, unit: WeightUnit) {
    val colors = RepForgeTheme.colors
    val best = strength.points.maxOfOrNull { it.max } ?: return
    Tile(color = colors.forest, modifier = Modifier.fillMaxWidth(), contentColor = colors.onForest) {
        Text(strength.exercise.name, style = MaterialTheme.typography.titleMedium)
        BigNumber(text = best.rounded(unit), maxSize = 112.sp, color = colors.lime)
        Text(stringResource(R.string.stats_estimated_max, unitName(unit)), style = MaterialTheme.typography.titleMedium)
        strength.best?.let {
            Text(
                text = stringResource(R.string.stats_from_set, it.weight.format(unit), unitName(unit), it.reps),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun MaxChart(strength: LiftStrength, unit: WeightUnit) {
    val points = strength.points
    CardTile {
        if (points.size < FEWEST_CHART_POINTS) {
            Text(stringResource(R.string.stats_more_workouts), style = MaterialTheme.typography.bodyMedium)
            return@CardTile
        }
        var selected by rememberSaveable(strength.exercise.id, points.size) { mutableIntStateOf(points.lastIndex) }
        val point = points[selected]
        val name = unitName(unit)
        LineChart(
            points = weightChartPoints(points.map { it.date to it.max }),
            selected = selected,
            onSelect = { selected = it },
            label = stringResource(R.string.stats_point, point.max.rounded(unit), name, point.date.text()),
            contentDescription = stringResource(
                R.string.stats_from_to,
                points.first().max.rounded(unit),
                points.last().max.rounded(unit),
                name,
            ),
            color = RepForgeTheme.colors.lift,
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
        )
    }
}

@Composable
private fun ThisWeek(state: StatsUiState) {
    val week = state.weeks.last()
    Tile(color = RepForgeTheme.colors.lime, modifier = Modifier.fillMaxWidth()) {
        BigNumber(text = week.done.toString(), maxSize = 54.sp)
        Text(
            text = pluralStringResource(R.plurals.stats_workouts_this_week, week.planned, week.planned),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun Tonnage(state: StatsUiState) {
    SectionTitle(stringResource(R.string.stats_tonnage, unitName(state.unit)))
    CardTile {
        val current = state.tonnage.last().second.format(state.unit)
        BarChart(
            bars = state.tonnage.mapIndexed { index, (week, weight) ->
                ChartBar(
                    label = week.columnLabel(),
                    value = weight.grams.toFloat().takeIf { it > 0f },
                    isMarked = index == state.tonnage.lastIndex,
                )
            },
            contentDescription = stringResource(R.string.stats_tonnage_now, current, unitName(state.unit)),
            color = RepForgeTheme.colors.forest,
            markedColor = RepForgeTheme.colors.coral,
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
        )
        Text(
            text = stringResource(R.string.stats_tonnage_now, current, unitName(state.unit)),
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

@Composable
internal fun CardTile(content: @Composable ColumnScope.() -> Unit) {
    Tile(
        color = MaterialTheme.colorScheme.surfaceBright,
        modifier = Modifier.fillMaxWidth(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        content = content,
    )
}

/** An estimate does not deserve more than a tenth. */
internal fun Weight.rounded(unit: WeightUnit): String {
    val step = unit.grams / 10
    return Weight((Math.round(grams / step) * step).toInt()).format(unit)
}
