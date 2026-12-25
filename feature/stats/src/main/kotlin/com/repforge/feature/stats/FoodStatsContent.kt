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
        )
        Text(text = stringResource(R.string.stats_food_chart), style = MaterialTheme.typography.bodySmall)
    }
    Protein(stats)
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
                stringResource(R.string.stats_food_average_target, target.kcal)
            },
            style = MaterialTheme.typography.titleMedium,
        )
        Text(stringResource(R.string.stats_food_average_days), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Protein(stats: FoodStats) {
    val format = NumberFormat.getNumberInstance(LocalLocale.current.platformLocale).apply { maximumFractionDigits = 1 }
    val rows = listOfNotNull(
        if (stats.daysWithTarget == 0) {
            null
        } else {
            stringResource(R.string.stats_protein_days) to
                stringResource(R.string.stats_protein_days_value, stats.daysOnProtein, stats.daysWithTarget)
        },
        stats.proteinPerKg?.let {
            stringResource(R.string.stats_protein_per_kg) to
                stringResource(R.string.stats_protein_per_kg_value, format.format(it))
        },
    )
    if (rows.isEmpty()) return
    SectionTitle(stringResource(R.string.stats_protein))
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
