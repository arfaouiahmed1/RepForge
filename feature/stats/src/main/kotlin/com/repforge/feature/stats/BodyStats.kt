package com.repforge.feature.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.FillBar
import com.repforge.core.designsystem.component.LineChart
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.muscleName
import com.repforge.core.equipment.unitName
import com.repforge.core.equipment.weightChartPoints
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import java.text.NumberFormat
import kotlin.math.ceil

private const val FEWEST_CHART_POINTS = 3
private const val MAX_BODY_WEIGHT = 1000.0

@Composable
internal fun BodyStats(state: StatsUiState, viewModel: StatsViewModel) {
    var isLogging by rememberSaveable { mutableStateOf(false) }
    val last = state.lastWeighIn
    Tile(color = RepForgeTheme.colors.sky, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.stats_body_weight),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            RoundIconButton(
                icon = RepForgeIcons.Plus,
                contentDescription = stringResource(R.string.stats_log_weight),
                onClick = { isLogging = true },
                containerColor = RepForgeTheme.colors.onBlock,
                contentColor = RepForgeTheme.colors.sky,
            )
        }
        if (last == null) {
            Text(stringResource(R.string.stats_no_weight), style = MaterialTheme.typography.titleLarge)
        } else {
            BigNumber(text = last.weight.format(state.unit), maxSize = 112.sp)
            Text(
                text = stringResource(
                    R.string.stats_average,
                    unitName(state.unit),
                    state.bodyWeight.last().average.rounded(state.unit),
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            BodyWeightChart(state)
            TextAction(
                text = stringResource(R.string.stats_remove_last),
                onClick = { viewModel.removeBodyWeight(last) },
                modifier = Modifier.offset(x = (-4).dp),
                color = RepForgeTheme.colors.onBlock,
            )
        }
    }
    if (state.muscles.isNotEmpty()) Muscles(state)
    if (isLogging) {
        WeighInSheet(state.unit, onSave = viewModel::logBodyWeight, onDismiss = { isLogging = false })
    }
}

/** Draws the seven-day average, so that one salty dinner is not a trend. */
@Composable
private fun BodyWeightChart(state: StatsUiState) {
    val points = state.bodyWeight
    if (points.size < FEWEST_CHART_POINTS) return
    var selected by rememberSaveable(points.size) { mutableIntStateOf(points.lastIndex) }
    val unit = unitName(state.unit)
    val point = points[selected]
    LineChart(
        points = weightChartPoints(points.map { it.date to it.average }),
        selected = selected,
        onSelect = { selected = it },
        label = stringResource(R.string.stats_point, point.average.rounded(state.unit), unit, point.date.text()),
        contentDescription = stringResource(
            R.string.stats_from_to,
            points.first().average.rounded(state.unit),
            points.last().average.rounded(state.unit),
            unit,
        ),
        color = RepForgeTheme.colors.forest,
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
    )
}

@Composable
private fun Muscles(state: StatsUiState) {
    SectionTitle(stringResource(R.string.stats_muscles))
    CardTile {
        val most = state.muscles.first().second
        val numbers = NumberFormat.getNumberInstance(LocalLocale.current.platformLocale)
        Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
            state.muscles.forEach { (muscle, sets) ->
                Column {
                    Row {
                        Text(
                            text = muscleName(muscle),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            pluralStringResource(R.plurals.stats_sets, ceil(sets).toInt(), numbers.format(sets)),
                        )
                    }
                    FillBar(
                        fraction = (sets / most).toFloat(),
                        color = RepForgeTheme.colors.coral,
                        modifier = Modifier.padding(top = 5.dp),
                    )
                }
            }
            Text(stringResource(R.string.stats_muscles_hint), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun WeighInSheet(unit: WeightUnit, onSave: (Weight) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val value = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it < MAX_BODY_WEIGHT }
    Sheet(title = stringResource(R.string.stats_log_weight), onDismiss = onDismiss) { close ->
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.stats_body_weight)) },
            suffix = { Text(unitName(unit)) },
            isError = text.isNotBlank() && value == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
        )
        ActionButton(
            text = stringResource(R.string.stats_save),
            onClick = {
                if (value != null) onSave(Weight.of(value, unit))
                close()
            },
            height = 64.dp,
            enabled = value != null,
        )
    }
}
