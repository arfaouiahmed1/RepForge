package com.repforge.feature.stats

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.BarChart
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.CardTile
import com.repforge.core.designsystem.component.ChartBar
import com.repforge.core.designsystem.component.HelpButton
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.WeightChart
import com.repforge.core.equipment.forecastText
import com.repforge.core.equipment.formatEstimate
import com.repforge.core.equipment.unitName
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import com.repforge.core.training.MAX_ESTIMATED_REPS
import com.repforge.core.training.MAX_RELIABLE_REPS
import com.repforge.core.training.Plateau
import com.repforge.core.training.effortAdjustedMax
import com.repforge.core.training.repMaxTable

private const val FEWEST_CHART_POINTS = 3
private val TableReps = listOf(3, 5, 8, 10, 12)

@Composable
internal fun StrengthStats(state: StatsUiState, onSelectLift: (String) -> Unit) {
    val strength = state.strength
    if (strength == null) {
        Text(text = stringResource(R.string.stats_no_strength), style = MaterialTheme.typography.titleMedium)
    } else {
        LiftPicker(state, onSelectLift)
        MaxTile(strength, state.unit)
        RepMaxes(strength, state.unit)
        Direction(strength, state.unit)
        strength.plateau?.let { PlateauTile(it) }
    }
    if (state.weeks.isNotEmpty()) {
        ThisWeek(state)
        Tonnage(state)
    }
    if (state.muscles.isNotEmpty()) Muscles(state)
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
    Tile(color = colors.hero, modifier = Modifier.fillMaxWidth(), contentColor = colors.onHero) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.stats_estimated_max, unitName(unit)),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            HelpButton(
                topic = stringResource(R.string.stats_estimated_max, unitName(unit)),
                text = stringResource(R.string.stats_estimated_max_help),
            )
        }
        BigNumber(text = best.formatEstimate(unit), maxSize = 128.sp, color = colors.accent)
        strength.best?.let {
            Text(
                text = stringResource(R.string.stats_from_set, it.weight.format(unit), unitName(unit), it.reps),
                style = MaterialTheme.typography.titleMedium,
            )
            if (it.reps > MAX_RELIABLE_REPS) {
                Text(
                    text = stringResource(R.string.stats_rough_estimate, MAX_RELIABLE_REPS),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** What the estimated max means for other rep counts. Left out for body weight lifts, whose max counts the lifter. */
@Composable
private fun RepMaxes(strength: LiftStrength, unit: WeightUnit) {
    val best = strength.points.maxOfOrNull { it.max } ?: return
    if (strength.exercise.kind == EquipmentKind.BodyWeight || best <= Weight.Zero) return
    val title = stringResource(R.string.stats_rep_maxes)
    SectionTitle(title, help = stringResource(R.string.stats_rep_maxes_help))
    val rows = repMaxTable(best, TableReps)
    SegmentedColumn {
        rows.forEachIndexed { index, (reps, weight) ->
            SegmentedRow(
                index = index,
                count = rows.size,
                title = pluralStringResource(R.plurals.stats_reps, reps, reps),
                trailing = {
                    Text(
                        text = stringResource(R.string.stats_weight, weight.formatEstimate(unit), unitName(unit)),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
            )
        }
    }
    strength.best?.let { set ->
        val left = set.repsLeft ?: 0
        if (left > 0 && set.weight > Weight.Zero && set.reps + left <= MAX_ESTIMATED_REPS) {
            val adjusted = effortAdjustedMax(set.weight, set.reps, left)
            Text(
                text = pluralStringResource(
                    R.plurals.stats_effort_max,
                    left,
                    left,
                    adjusted.formatEstimate(unit),
                    unitName(unit),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** The lift over time and, once there is enough to go on, where it is heading. */
@Composable
private fun Direction(strength: LiftStrength, unit: WeightUnit) {
    val title = stringResource(R.string.stats_direction, strength.exercise.name)
    CardTile {
        if (strength.points.size < FEWEST_CHART_POINTS) {
            Text(stringResource(R.string.stats_more_workouts), style = MaterialTheme.typography.titleMedium)
            return@CardTile
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            HelpButton(topic = title, text = stringResource(R.string.stats_direction_help))
        }
        WeightChart(
            history = strength.points.map { it.date to it.max },
            forecast = strength.forecast,
            unit = unit,
            color = RepForgeTheme.colors.lift,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
        )
        strength.forecast?.let { Text(forecastText(it, unit), style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun PlateauTile(plateau: Plateau) {
    val title = pluralStringResource(R.plurals.stats_plateau, plateau.weeks, plateau.weeks)
    Tile(color = RepForgeTheme.colors.second, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            HelpButton(
                topic = title,
                text = pluralStringResource(R.plurals.stats_plateau_help, plateau.sessions, plateau.sessions),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThisWeek(state: StatsUiState) {
    val week = state.weeks.last()
    val colors = RepForgeTheme.colors
    Tile(color = colors.accent, modifier = Modifier.fillMaxWidth()) {
        BigNumber(text = week.done.toString(), maxSize = 54.sp)
        Text(
            text = pluralStringResource(R.plurals.stats_workouts_this_week, week.planned, week.planned),
            style = MaterialTheme.typography.titleMedium,
        )
        LinearWavyProgressIndicator(
            progress = { (week.done.toFloat() / week.planned.coerceAtLeast(1)).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            color = colors.onBlock,
            trackColor = colors.onBlock.copy(alpha = 0.2f),
        )
    }
}

@Composable
private fun Tonnage(state: StatsUiState) {
    SectionTitle(stringResource(R.string.stats_tonnage, unitName(state.unit)))
    CardTile {
        val current = state.tonnage.last().second.format(state.unit)
        val labels = state.tonnage.map { (week, _) -> week.columnLabel() }
        val spoken = state.tonnage.zip(labels) { (_, weight), label -> "$label ${weight.format(state.unit)}" }
        BarChart(
            bars = state.tonnage.mapIndexed { index, (_, weight) ->
                ChartBar(
                    label = labels[index],
                    value = weight.grams.toFloat().takeIf { it > 0f },
                    isMarked = index == state.tonnage.lastIndex,
                )
            },
            contentDescription = stringResource(R.string.stats_tonnage_values, spoken.joinToString()),
            color = MaterialTheme.colorScheme.primary,
            markedColor = RepForgeTheme.colors.second,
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
