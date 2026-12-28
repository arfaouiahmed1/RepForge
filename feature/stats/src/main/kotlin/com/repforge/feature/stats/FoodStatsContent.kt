package com.repforge.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repforge.core.designsystem.component.BarChart
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.CardTile
import com.repforge.core.designsystem.component.ChartBar
import com.repforge.core.designsystem.component.MacroSplitBar
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.theme.RepForgeTheme
import java.text.NumberFormat
import java.time.format.TextStyle
import kotlin.math.roundToInt

private const val KCAL_PER_GRAM_PROTEIN_CARBS = 4f
private const val KCAL_PER_GRAM_FAT = 9f

@Composable
internal fun FoodStatsContent(viewModel: StatsViewModel) {
    val stats = viewModel.food.collectAsStateWithLifecycle().value ?: return
    if (stats.days.all { it.kcal == null }) {
        Text(text = stringResource(R.string.stats_no_food), style = MaterialTheme.typography.titleMedium)
        return
    }
    Average(stats)
    val today = stats.days.lastOrNull()
    if (today?.kcal != null) TodayBreakdown(today, stats.target?.kcal)
    // Until a day is finished there is nothing to compare, and one bar looks like a broken chart.
    if (stats.averageKcal != null) {
        CardTile {
            val locale = LocalLocale.current.platformLocale
            val bars = stats.days.mapIndexed { index, day ->
                ChartBar(
                    label = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                    value = day.kcal?.toFloat(),
                    isMarked = index == stats.days.lastIndex,
                )
            }
            val spoken = bars.mapNotNull { bar -> bar.value?.let { "${bar.label} ${it.roundToInt()}" } }.joinToString()
            BarChart(
                bars = bars,
                contentDescription = stringResource(R.string.stats_food_chart_values, spoken),
                color = MaterialTheme.colorScheme.primary,
                markedColor = RepForgeTheme.colors.second,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                target = stats.target?.kcal?.toFloat(),
                band = stats.target?.kcalRange?.let { it.first.toFloat()..it.last.toFloat() },
            )
            Text(text = stringResource(R.string.stats_food_chart), style = MaterialTheme.typography.bodySmall)
        }
    }
    OnTarget(stats)
}

@Composable
private fun Average(stats: FoodStats) {
    Tile(color = RepForgeTheme.colors.second, modifier = Modifier.fillMaxWidth()) {
        val average = stats.averageKcal
        if (average == null) {
            Text(stringResource(R.string.stats_food_only_today), style = MaterialTheme.typography.titleLarge)
            return@Tile
        }
        val target = stats.target
        BigNumber(text = average.roundToInt().toString(), maxSize = 112.sp)
        Text(
            text = if (target == null) {
                stringResource(R.string.stats_food_average)
            } else {
                stringResource(R.string.stats_food_average_target, target.kcalRange.first, target.kcalRange.last)
            },
            style = MaterialTheme.typography.titleMedium,
        )
        Text(stringResource(R.string.stats_food_average_days), style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TodayBreakdown(today: FoodDay, targetKcal: Int?) {
    val colors = RepForgeTheme.colors
    val kcal = (today.kcal ?: 0.0).roundToInt()
    val protein = today.protein ?: 0.0
    val carbs = today.carbs ?: 0.0
    val fat = today.fat ?: 0.0
    val proteinText = stringResource(R.string.stats_food_grams, protein.roundToInt())
    val carbsText = stringResource(R.string.stats_food_grams, carbs.roundToInt())
    val fatText = stringResource(R.string.stats_food_grams, fat.roundToInt())
    CardTile {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = stringResource(R.string.stats_food_today), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigNumber(
                    text = kcal.toString(),
                    maxSize = 56.sp,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .alignByBaseline(),
                )
                if (targetKcal != null && targetKcal > 0) {
                    Text(
                        text = stringResource(R.string.stats_food_of_target, targetKcal),
                        modifier = Modifier.alignByBaseline(),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            if (targetKcal != null && targetKcal > 0) {
                LinearWavyProgressIndicator(
                    progress = { (kcal.toFloat() / targetKcal).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.protein,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
            }
            if (protein + carbs + fat > 0.0) {
                MacroSplitBar(
                    proteinKcal = protein.toFloat() * KCAL_PER_GRAM_PROTEIN_CARBS,
                    carbsKcal = carbs.toFloat() * KCAL_PER_GRAM_PROTEIN_CARBS,
                    fatKcal = fat.toFloat() * KCAL_PER_GRAM_FAT,
                    contentDescription = stringResource(
                        R.string.stats_food_macros_desc,
                        proteinText,
                        carbsText,
                        fatText,
                    ),
                    targetKcal = targetKcal?.toFloat(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MacroValue(
                        label = stringResource(R.string.stats_food_protein),
                        value = proteinText,
                        color = colors.protein,
                        modifier = Modifier.weight(1f),
                    )
                    MacroValue(
                        label = stringResource(R.string.stats_food_carbs),
                        value = carbsText,
                        color = colors.carbs,
                        modifier = Modifier.weight(1f),
                    )
                    MacroValue(
                        label = stringResource(R.string.stats_food_fat),
                        value = fatText,
                        color = colors.fat,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MacroValue(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier
                    .size(10.dp)
                    .background(color, CircleShape),
            )
            Text(text = label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
        Text(text = value, style = MaterialTheme.typography.titleMedium, maxLines = 1)
    }
}

@Composable
private fun OnTarget(stats: FoodStats) {
    val format = NumberFormat.getNumberInstance(LocalLocale.current.platformLocale).apply { maximumFractionDigits = 1 }
    val rows = buildList {
        if (stats.daysWithTarget > 0) {
            val days = stringResource(R.string.stats_days_of, stats.daysOnKcal, stats.daysWithTarget)
            add(stringResource(R.string.stats_kcal_days) to days)
        }
        if (stats.daysWithProtein > 0) {
            val days = stringResource(R.string.stats_days_of, stats.daysOnProtein, stats.daysWithProtein)
            add(stringResource(R.string.stats_protein_days) to days)
        }
        stats.proteinPerKg?.let {
            val average = stringResource(R.string.stats_protein_per_kg_value, format.format(it))
            add(stringResource(R.string.stats_protein_per_kg) to average)
        }
    }
    if (rows.isEmpty()) return
    SectionTitle(stringResource(R.string.stats_on_target))
    SegmentedColumn {
        rows.forEachIndexed { index, (title, value) ->
            SegmentedRow(
                index = index,
                count = rows.size,
                title = title,
                trailing = { Text(value, style = MaterialTheme.typography.titleMedium) },
            )
        }
    }
}
