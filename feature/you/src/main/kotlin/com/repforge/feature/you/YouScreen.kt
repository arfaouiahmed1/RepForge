package com.repforge.feature.you

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.CardTile
import com.repforge.core.designsystem.component.HelpButton
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.TabTitle
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.component.UndoBar
import com.repforge.core.designsystem.component.clearOfTabs
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.ExerciseThumbnail
import com.repforge.core.equipment.TrainingGrid
import com.repforge.core.equipment.WeightChart
import com.repforge.core.equipment.forecastText
import com.repforge.core.equipment.formatEstimate
import com.repforge.core.equipment.trainingGoalName
import com.repforge.core.equipment.trainingGoalSummary
import com.repforge.core.equipment.unitName
import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import com.repforge.core.training.TOP_TRAINING_LEVEL
import java.text.NumberFormat

private const val FEWEST_CHART_POINTS = 3
private const val LEGEND_EMPTY_ALPHA = 0.12f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun YouScreen(
    state: YouUiState?,
    viewModel: YouViewModel,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenExercise: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    var isLogging by rememberSaveable { mutableStateOf(false) }
    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding, vertical = 8.dp)
                .clearOfTabs(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TabTitle(stringResource(R.string.you_title)) {
                RoundIconButton(
                    icon = RepForgeIcons.Calendar,
                    contentDescription = stringResource(R.string.you_past_workouts),
                    onClick = onOpenHistory,
                )
                RoundIconButton(
                    icon = RepForgeIcons.Tune,
                    contentDescription = stringResource(R.string.you_open_settings),
                    onClick = onOpenSettings,
                )
            }
            GridTile(state)
            Totals(state)
            TrainingGoalTile(state, onOpenSettings)
            BodyWeightTile(state, onLog = { isLogging = true }, onRemoveLast = viewModel::removeBodyWeight)
            if (state.bests.isNotEmpty()) Bests(state, onOpenExercise)
        }
        UndoBar(
            change = state.removed,
            message = stringResource(R.string.you_weight_removed),
            undoLabel = stringResource(R.string.you_undo),
            onUndo = viewModel::undoRemove,
            onForget = viewModel::forgetRemoved,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .clearOfTabs(),
        )
    }
    if (isLogging) {
        WeighInSheet(
            unit = state.unit,
            last = state.lastWeighIn,
            onSave = viewModel::logBodyWeight,
            onDismiss = { isLogging = false },
        )
    }
}

@Composable
private fun GridTile(state: YouUiState) {
    val colors = RepForgeTheme.colors
    val weeks = YouViewModel.GRID_WEEKS
    val title = pluralStringResource(R.plurals.you_workouts, state.workouts, state.workouts, weeks)
    Tile(color = colors.hero, modifier = Modifier.fillMaxWidth(), contentColor = colors.onHero) {
        Titled(title, stringResource(R.string.you_grid_help))
        TrainingGrid(days = state.grid, description = title, modifier = Modifier.fillMaxWidth())
        GridLegend()
        if (state.workouts == 0) {
            Text(
                text = stringResource(R.string.you_grid_empty),
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun GridLegend() {
    val colors = RepForgeTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(text = stringResource(R.string.you_grid_less), style = MaterialTheme.typography.labelSmall)
        Box(
            Modifier
                .size(10.dp)
                .background(colors.onHero.copy(alpha = LEGEND_EMPTY_ALPHA), RoundedCornerShape(3.dp))
                .clearAndSetSemantics {},
        )
        for (level in 1..TOP_TRAINING_LEVEL) {
            val shade = lerp(colors.hero, colors.accent, (level + 0.5f) / (TOP_TRAINING_LEVEL + 0.5f))
            Box(
                Modifier
                    .size(10.dp)
                    .background(shade, RoundedCornerShape(3.dp))
                    .clearAndSetSemantics {},
            )
        }
        Text(text = stringResource(R.string.you_grid_more), style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .size(10.dp)
                .background(colors.second, CircleShape)
                .clearAndSetSemantics {},
        )
        Text(text = stringResource(R.string.you_grid_best), style = MaterialTheme.typography.labelSmall)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TrainingGoalTile(state: YouUiState, onOpenSettings: () -> Unit) {
    val target = state.daysPerWeek.coerceAtLeast(1)
    CardTile {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = trainingGoalName(state.goal), style = MaterialTheme.typography.titleLarge)
                Text(text = trainingGoalSummary(state.goal), style = MaterialTheme.typography.bodySmall)
            }
            RoundIconButton(
                icon = RepForgeIcons.Tune,
                contentDescription = stringResource(R.string.you_change_goal),
                onClick = onOpenSettings,
            )
        }
        Text(
            text = pluralStringResource(R.plurals.you_week_progress, target, state.trainedThisWeek, target),
            modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
            style = MaterialTheme.typography.titleSmall,
        )
        LinearWavyProgressIndicator(
            progress = { (state.trainedThisWeek.toFloat() / target).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}

@Composable
private fun Totals(state: YouUiState) {
    val colors = RepForgeTheme.colors
    // As high as the taller of the two, whose title may take more lines.
    Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Total(
            title = stringResource(R.string.you_on_plan),
            help = stringResource(R.string.you_on_plan_help),
            value = state.weeksOnPlan.toString(),
            color = colors.accent,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
        Total(
            title = stringResource(R.string.you_lifted, unitName(state.unit)),
            help = stringResource(R.string.you_lifted_help, YouViewModel.GRID_WEEKS),
            value = formatTotal(state.liftedGrams, state.unit),
            color = colors.second,
            modifier = Modifier
                .weight(1.5f)
                .fillMaxHeight(),
        )
    }
}

@Composable
private fun Total(title: String, help: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Tile(color = color, modifier = modifier) {
        Titled(title, help, MaterialTheme.typography.titleSmall)
        Spacer(Modifier.weight(1f))
        BigNumber(text = value, maxSize = 84.sp)
    }
}

/** Whole units with the reader's separators, as in 48,250. */
@Composable
private fun formatTotal(grams: Long, unit: WeightUnit): String =
    NumberFormat.getIntegerInstance(LocalLocale.current.platformLocale).format(grams / unit.grams)

@Composable
private fun BodyWeightTile(state: YouUiState, onLog: () -> Unit, onRemoveLast: (BodyWeightEntry) -> Unit) {
    val colors = RepForgeTheme.colors
    Tile(color = colors.third, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Titled(stringResource(R.string.you_body_weight), stringResource(R.string.you_body_help))
            }
            RoundIconButton(
                icon = RepForgeIcons.Plus,
                contentDescription = stringResource(R.string.you_log_weight),
                onClick = onLog,
                containerColor = colors.onBlock,
                contentColor = colors.third,
            )
        }
        val last = state.lastWeighIn
        if (last == null) {
            Text(stringResource(R.string.you_no_weight), style = MaterialTheme.typography.headlineSmall)
            return@Tile
        }
        Row {
            BigNumber(
                text = last.weight.format(state.unit),
                maxSize = 96.sp,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .alignByBaseline(),
            )
            Text(
                text = unitName(state.unit),
                modifier = Modifier
                    .padding(start = 4.dp)
                    .alignByBaseline(),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (state.bodyWeight.size >= FEWEST_CHART_POINTS) {
            WeightChart(
                history = state.bodyWeight.map { it.date to it.average },
                forecast = state.bodyForecast,
                unit = state.unit,
                color = colors.hero,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
            )
        }
        state.bodyForecast?.let { Text(forecastText(it, state.unit), style = MaterialTheme.typography.titleMedium) }
        TextAction(
            text = stringResource(R.string.you_remove_last),
            onClick = { onRemoveLast(last) },
            modifier = Modifier.offset(x = (-4).dp),
            color = colors.onBlock,
        )
    }
}

@Composable
private fun Bests(state: YouUiState, onOpenExercise: (String) -> Unit) {
    SectionTitle(stringResource(R.string.you_bests), help = stringResource(R.string.you_bests_help))
    SegmentedColumn {
        state.bests.forEachIndexed { index, best ->
            SegmentedRow(
                index = index,
                count = state.bests.size,
                title = best.exercise.name,
                onClick = { onOpenExercise(best.exercise.id) },
                leading = { ExerciseThumbnail(best.exercise.id, best.exercise.kind, width = 68.dp, height = 44.dp) },
                trailing = {
                    Row {
                        BigNumber(
                            text = best.max.formatEstimate(state.unit),
                            maxSize = 34.sp,
                            modifier = Modifier.alignByBaseline(),
                        )
                        Text(
                            text = unitName(state.unit),
                            modifier = Modifier
                                .padding(start = 3.dp)
                                .alignByBaseline(),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun Titled(title: String, help: String, style: TextStyle = MaterialTheme.typography.titleLarge) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = title, modifier = Modifier.weight(1f, fill = false), style = style)
        HelpButton(topic = title, text = help)
    }
}
