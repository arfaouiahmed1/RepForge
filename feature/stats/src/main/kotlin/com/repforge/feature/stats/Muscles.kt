package com.repforge.feature.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.CardTile
import com.repforge.core.designsystem.component.RangeBar
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.muscleName
import com.repforge.core.training.SETS_GUIDE
import java.text.NumberFormat
import kotlin.math.ceil

@Composable
internal fun Muscles(state: StatsUiState) {
    SectionTitle(
        text = stringResource(R.string.stats_muscles),
        help = stringResource(R.string.stats_muscles_hint, SETS_GUIDE.first, SETS_GUIDE.last),
    )
    CardTile {
        // One scale for all, so that bars can be compared, and never so short that a few sets look like a lot.
        val most = state.muscles.maxOf { maxOf(it.sets, it.usual?.endInclusive ?: 0.0) }
        val end = maxOf(most, SETS_GUIDE.last.toDouble()).toFloat()
        Column(verticalArrangement = Arrangement.spacedBy(13.dp)) { state.muscles.forEach { MuscleRow(it, end) } }
        Text(
            text = stringResource(R.string.stats_muscles_guide, SETS_GUIDE.first, SETS_GUIDE.last),
            modifier = Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun MuscleRow(row: MuscleSets, end: Float) {
    val numbers = NumberFormat.getNumberInstance(LocalLocale.current.platformLocale)
    Column {
        Row {
            Text(
                text = muscleName(row.muscle),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(pluralStringResource(R.plurals.stats_sets, ceil(row.sets).toInt(), numbers.format(row.sets)))
        }
        RangeBar(
            value = row.sets.toFloat(),
            end = end,
            guide = SETS_GUIDE.first.toFloat()..SETS_GUIDE.last.toFloat(),
            usual = row.usual?.let { it.start.toFloat()..it.endInclusive.toFloat() },
            color = RepForgeTheme.colors.second,
            modifier = Modifier.padding(top = 3.dp),
        )
        row.usual?.let {
            val low = numbers.format(it.start)
            val high = numbers.format(it.endInclusive)
            Text(
                text = if (low == high) {
                    stringResource(R.string.stats_usual_one, low)
                } else {
                    stringResource(R.string.stats_usual, low, high)
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
