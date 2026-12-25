package com.repforge.feature.stats

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.TabTitle
import com.repforge.core.designsystem.component.clearOfTabs
import com.repforge.core.designsystem.icon.RepForgeIcons
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class StatsTab(@param:StringRes val label: Int) {
    Strength(R.string.stats_strength),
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
            .padding(horizontal = ScreenPadding, vertical = 8.dp)
            .clearOfTabs(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TabTitle(stringResource(R.string.stats_title)) {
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
            StatsTab.Food -> FoodStatsContent(viewModel)
        }
    }
}

/** Day and month, short enough to stand under a column. */
@Composable
internal fun LocalDate.columnLabel(): String =
    DateTimeFormatter.ofPattern("d/M", LocalLocale.current.platformLocale).format(this)
