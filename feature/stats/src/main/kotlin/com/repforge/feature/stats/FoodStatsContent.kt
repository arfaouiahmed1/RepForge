package com.repforge.feature.stats

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repforge.core.designsystem.component.BarChart
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.CardTile
import com.repforge.core.designsystem.component.ChartBar
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.theme.RepForgeTheme
import java.text.NumberFormat
import java.time.format.TextStyle
import kotlin.math.roundToInt

@Composable
internal fun FoodStatsContent(viewModel: StatsViewModel) {
    val stats = viewModel.food.collectAsStateWithLifecycle().value ?: return
    if (stats.days.all { it.kcal == null }) {
        Text(text = stringResource(R.string.stats_no_food), style = MaterialTheme.typography.titleMedium)
        return
    }
    Average(stats)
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
