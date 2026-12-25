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
import com.repforge.core.designsystem.component.FillBar
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.muscleName
import java.text.NumberFormat
import kotlin.math.ceil

@Composable
internal fun Muscles(state: StatsUiState) {
    SectionTitle(stringResource(R.string.stats_muscles), help = stringResource(R.string.stats_muscles_hint))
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
                        color = RepForgeTheme.colors.second,
                        modifier = Modifier.padding(top = 5.dp),
                    )
                }
            }
        }
    }
}
