package com.repforge.feature.stats

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.icon.RepForgeIcons
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class StatsTab(@param:StringRes val label: Int) {
    Strength(R.string.stats_strength),
    Body(R.string.stats_body),
    Food(R.string.stats_food),
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatsScreen(
    state: StatsUiState?,
    viewModel: StatsViewModel,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    var tab by rememberSaveable { mutableStateOf(StatsTab.Strength) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.stats_title),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
                    .semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
            )
            RoundIconButton(RepForgeIcons.Calendar, stringResource(R.string.stats_history), onClick = onOpenHistory)
        }
        ChoiceRow(
            options = StatsTab.entries,
            selected = tab,
            onSelect = { tab = it },
            label = { stringResource(it.label) },
        )
        when (tab) {
            StatsTab.Strength -> StrengthStats(state, onSelectLift = viewModel::selectLift)
            StatsTab.Body -> BodyStats(state, viewModel)
            StatsTab.Food -> FoodStatsContent(viewModel)
        }
    }
}

@Composable
internal fun LocalDate.text(): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(LocalLocale.current.platformLocale).format(this)

/** Day and month, short enough to stand under a column. */
@Composable
internal fun LocalDate.columnLabel(): String =
    DateTimeFormatter.ofPattern("d/M", LocalLocale.current.platformLocale).format(this)
