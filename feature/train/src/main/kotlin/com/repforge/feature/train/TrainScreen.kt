package com.repforge.feature.train

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ActionRow
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.LocalTabSpace
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.StepAction
import com.repforge.core.designsystem.component.TabTitle
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.component.UndoBar
import com.repforge.core.designsystem.component.clearOfTabs
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.muscleName
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import java.time.format.TextStyle

private const val NEW_DAY = "new"
private const val SET_DURATION_SECONDS = 45
private const val MAX_DAY_MUSCLES = 3

/** Rough length of [day] in whole minutes, allowing for set work and rest. */
internal fun estimateDayMinutes(day: PlanDay): Int {
    val seconds = day.exercises.sumOf { it.sets * (it.restSeconds + SET_DURATION_SECONDS) }
    return if (seconds == 0) 0 else (seconds + 59) / 60
}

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
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val motion = MaterialTheme.motionScheme
    val surface = MaterialTheme.colorScheme.surface

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ScreenPadding,
                top = topInset + 8.dp,
                end = ScreenPadding,
                bottom = bottomInset + LocalTabSpace.current + 8.dp,
            ),
        ) {
            item(key = "title") {
                TabTitle(stringResource(R.string.train_title), modifier = Modifier.padding(bottom = 12.dp)) {
                    RoundIconButton(
                        RepForgeIcons.Search,
                        stringResource(R.string.train_all_lifts),
                        onClick = onOpenLibrary,
                    )
                    RoundIconButton(
                        RepForgeIcons.Calendar,
                        stringResource(R.string.train_history),
                        onClick = onOpenHistory,
                    )
                }
            }
            if (state.days.size > 1) {
                item(key = "days") {
                    ChoiceRow(
                        options = state.days,
                        selected = state.selected,
                        onSelect = { viewModel.select(it.id) },
                        label = { it.name },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }
            state.selected?.let { day ->
                item(key = "day-${day.id}") {
                    DayTile(
                        day = day,
                        isWorkoutRunning = state.isWorkoutRunning,
                        onEdit = { editedDay = day.id },
                        onStart = { viewModel.start(onStarted) },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                if (day.exercises.isEmpty()) {
                    item(key = "no-lifts") {
                        Text(
                            text = stringResource(R.string.train_no_lifts),
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 12.dp),
                        )
                    }
                } else {
                    itemsIndexed(day.exercises, key = { _, lift -> lift.id }) { index, lift ->
                        val isLast = index == day.exercises.lastIndex
                        Box(
                            modifier = Modifier
                                .animateItem(
                                    fadeInSpec = motion.defaultEffectsSpec(),
                                    placementSpec = motion.defaultSpatialSpec(),
                                    fadeOutSpec = motion.fastEffectsSpec(),
                                )
                                .padding(bottom = if (isLast) 12.dp else 0.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(surface, rowBackingShape(index, day.exercises.size))
                                    .padding(bottom = if (isLast) 0.dp else 3.dp),
                            ) {
                                LiftRow(
                                    index = index,
                                    count = day.exercises.size,
                                    lift = lift,
                                    onEdit = { editedLift = lift.id },
                                    onMoveUp = { viewModel.moveUp(lift.id) },
                                    onRemove = { viewModel.remove(lift) },
                                )
                            }
                        }
                    }
                }
            }
            item(key = "actions") {
                PlanActions(
                    state = state,
                    onAddLift = onAddLift,
                    onAddDay = { editedDay = NEW_DAY },
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            if (!state.isWorkoutRunning) {
                item(key = "unplanned") {
                    val name = stringResource(R.string.train_unplanned_name)
                    TextAction(
                        text = stringResource(R.string.train_start_unplanned),
                        onClick = { viewModel.startUnplanned(name, onStarted) },
                    )
                }
            }
        }
        UndoBar(
            change = state.removed,
            message = stringResource(R.string.train_removed, state.removed?.lift?.exercise?.name.orEmpty()),
            undoLabel = stringResource(R.string.train_undo),
            onUndo = viewModel::undoRemove,
            onForget = viewModel::forgetRemoved,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .clearOfTabs(),
        )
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
private fun DayTile(
    day: PlanDay,
    isWorkoutRunning: Boolean,
    onEdit: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RepForgeTheme.colors
    Tile(color = colors.accent, modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                BigNumber(text = day.name, maxSize = 72.sp)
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
                containerColor = colors.onBlock,
                contentColor = colors.accent,
            )
        }
        val minutes = estimateDayMinutes(day)
        val muscles = day.exercises.map { it.exercise.muscle }.distinct().take(MAX_DAY_MUSCLES)
        if (minutes > 0 || muscles.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (minutes > 0) DayPill(stringResource(R.string.train_est_minutes, minutes))
                muscles.forEach { muscle -> DayPill(muscleName(muscle)) }
            }
        }
        ActionButton(
            text = stringResource(if (isWorkoutRunning) R.string.train_resume else R.string.train_start),
            onClick = onStart,
            modifier = Modifier.padding(top = 14.dp),
            height = 68.dp,
            containerColor = colors.onBlock,
            contentColor = colors.accent,
            enabled = isWorkoutRunning || day.exercises.isNotEmpty(),
        )
    }
}

@Composable
private fun DayPill(text: String) {
    val colors = RepForgeTheme.colors
    Surface(
        shape = CircleShape,
        color = colors.accent,
        contentColor = colors.onBlock,
        border = BorderStroke(1.5.dp, colors.onBlock.copy(alpha = 0.35f)),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

@Composable
private fun LiftRow(
    index: Int,
    count: Int,
    lift: PlannedExercise,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onRemove: () -> Unit,
) {
    val setsAndReps = pluralStringResource(
        R.plurals.train_sets_of_reps,
        lift.sets,
        lift.sets,
        lift.reps.first,
        lift.reps.last,
    )
    SegmentedRow(
        index = index,
        count = count,
        title = lift.exercise.name,
        supporting = stringResource(
            R.string.train_lift_detail,
            muscleName(lift.exercise.muscle),
            setsAndReps,
            clockText(lift.restSeconds),
        ),
        onClick = onEdit,
        leading = {
            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .clearAndSetSemantics {},
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.train_sets_badge, lift.sets),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                    )
                }
            }
        },
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (index > 0) {
                    RoundIconButton(
                        icon = RepForgeIcons.Up,
                        contentDescription = stringResource(R.string.train_move_up, lift.exercise.name),
                        onClick = onMoveUp,
                    )
                }
                RoundIconButton(
                    icon = RepForgeIcons.Close,
                    contentDescription = stringResource(R.string.train_remove, lift.exercise.name),
                    onClick = onRemove,
                )
            }
        },
    )
}

/** Matches SegmentedColumn's outer corners so the backdrop never shows through the gap between rows. */
private fun rowBackingShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 26.dp else 0.dp
    val bottom = if (index == count - 1) 26.dp else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

@Composable
private fun PlanActions(
    state: TrainUiState,
    onAddLift: (String) -> Unit,
    onAddDay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val addLift = stringResource(R.string.train_add_lift)
    val addDay = stringResource(R.string.train_add_day)
    ActionRow(
        actions = listOfNotNull(
            state.selected?.let { day -> StepAction(addLift, onClick = { onAddLift(day.id) }) },
            StepAction(addDay, onClick = onAddDay).takeIf { state.canAddDay },
        ),
        modifier = modifier,
    )
}
