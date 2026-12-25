package com.repforge.feature.train

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ActionRow
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.StepAction
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import java.time.format.TextStyle

private const val NEW_DAY = "new"

/** The plan: its days, and the lifts of the selected one. */
@Composable
fun TrainScreen(
    state: TrainUiState?,
    viewModel: TrainViewModel,
    onStarted: () -> Unit,
    onAddLift: (dayId: String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenExercise: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == null) {
        Loading(modifier)
        return
    }
    var editedDay by rememberSaveable { mutableStateOf<String?>(null) }
    var editedLift by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    OfferUndo(state.removed, snackbar, viewModel)

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ScreenPadding, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Title(onOpenLibrary, onOpenHistory)
                if (state.days.size > 1) {
                    ChoiceRow(
                        options = state.days,
                        selected = state.selected,
                        onSelect = { viewModel.select(it.id) },
                        label = { it.name },
                    )
                }
                state.selected?.let { day ->
                    DayTile(day, onEdit = { editedDay = day.id })
                    Lifts(day, viewModel, onEdit = { editedLift = it.id })
                }
                PlanActions(state, onAddLift = onAddLift, onAddDay = { editedDay = NEW_DAY })
            }
            StartButton(state, onStart = { viewModel.start(onStarted) })
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    editedDay?.let { id ->
        DaySheet(
            day = state.days.find { it.id == id },
            viewModel = viewModel,
            onDismiss = { editedDay = null },
        )
    }
    state.selected?.exercises?.find { it.id == editedLift }?.let { lift ->
        LiftSheet(
            lift = lift,
            onSave = viewModel::save,
            onOpenExercise = {
                editedLift = null
                onOpenExercise(lift.exercise.id)
            },
            onDismiss = { editedLift = null },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Loading(modifier: Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
}

@Composable
private fun OfferUndo(removed: RemovedLift?, snackbar: SnackbarHostState, viewModel: TrainViewModel) {
    val message = removed?.let { stringResource(R.string.train_removed, it.lift.exercise.name) }
    val undo = stringResource(R.string.train_undo)
    LaunchedEffect(removed) {
        if (removed == null || message == null) return@LaunchedEffect
        val result = snackbar.showSnackbar(message, actionLabel = undo, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) viewModel.undoRemove() else viewModel.forgetRemoved(removed)
    }
}

@Composable
private fun Title(onOpenLibrary: () -> Unit, onOpenHistory: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.train_title),
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        RoundIconButton(RepForgeIcons.Search, stringResource(R.string.train_all_lifts), onClick = onOpenLibrary)
        RoundIconButton(RepForgeIcons.Calendar, stringResource(R.string.train_history), onClick = onOpenHistory)
    }
}

@Composable
private fun DayTile(day: PlanDay, onEdit: () -> Unit) {
    Tile(color = RepForgeTheme.colors.lime, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                BigNumber(text = day.name, maxSize = 54.sp)
                val locale = LocalLocale.current.platformLocale
                val weekday = day.weekday?.getDisplayName(TextStyle.FULL, locale)
                    ?: stringResource(R.string.train_any_day)
                val sets = day.exercises.sumOf { it.sets }
                Text(
                    text = stringResource(
                        R.string.train_day_summary,
                        weekday,
                        pluralStringResource(R.plurals.train_sets, sets, sets),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            RoundIconButton(
                icon = RepForgeIcons.Note,
                contentDescription = stringResource(R.string.train_edit_day, day.name),
                onClick = onEdit,
                containerColor = RepForgeTheme.colors.onBlock,
                contentColor = RepForgeTheme.colors.lime,
            )
        }
    }
}

@Composable
private fun Lifts(day: PlanDay, viewModel: TrainViewModel, onEdit: (PlannedExercise) -> Unit) {
    if (day.exercises.isEmpty()) {
        Text(text = stringResource(R.string.train_no_lifts), modifier = Modifier.padding(4.dp))
        return
    }
    SegmentedColumn {
        day.exercises.forEachIndexed { index, lift ->
            SegmentedRow(
                index = index,
                count = day.exercises.size,
                title = lift.exercise.name,
                supporting = pluralStringResource(
                    R.plurals.train_sets_of_reps,
                    lift.sets,
                    lift.sets,
                    lift.reps.first,
                    lift.reps.last,
                ),
                onClick = { onEdit(lift) },
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (index > 0) {
                            RoundIconButton(
                                icon = RepForgeIcons.Up,
                                contentDescription = stringResource(R.string.train_move_up, lift.exercise.name),
                                onClick = { viewModel.moveUp(lift.id) },
                            )
                        }
                        RoundIconButton(
                            icon = RepForgeIcons.Close,
                            contentDescription = stringResource(R.string.train_remove, lift.exercise.name),
                            onClick = { viewModel.remove(lift) },
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun PlanActions(state: TrainUiState, onAddLift: (String) -> Unit, onAddDay: () -> Unit) {
    val addLift = stringResource(R.string.train_add_lift)
    val addDay = stringResource(R.string.train_add_day)
    ActionRow(
        listOfNotNull(
            state.selected?.let { day -> StepAction(addLift, onClick = { onAddLift(day.id) }) },
            StepAction(addDay, onClick = onAddDay).takeIf { state.canAddDay },
        ),
    )
}

@Composable
private fun StartButton(state: TrainUiState, onStart: () -> Unit) {
    val day = state.selected
    val text = when {
        state.isWorkoutRunning -> stringResource(R.string.train_resume)
        day != null -> stringResource(R.string.train_start, day.name)
        else -> return
    }
    ActionButton(
        text = text,
        onClick = onStart,
        modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 8.dp),
        height = 72.dp,
        enabled = state.isWorkoutRunning || day?.exercises.orEmpty().isNotEmpty(),
    )
}
