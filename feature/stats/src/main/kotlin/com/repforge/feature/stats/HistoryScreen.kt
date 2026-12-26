package com.repforge.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.CardTile
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenHeader
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.SetsSheet
import com.repforge.core.equipment.UndoSetChange
import com.repforge.core.equipment.mediumText
import com.repforge.core.equipment.unitName
import com.repforge.core.model.Workout
import com.repforge.core.model.format
import com.repforge.core.training.tonnage
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit

private const val DAYS_IN_WEEK = 7

/** A month at a time, with the workouts of the chosen day underneath. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HistoryScreen(
    state: HistoryUiState?,
    viewModel: HistoryViewModel,
    onBack: () -> Unit,
    onOpenExercise: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    val latest = state.byDay.keys.lastOrNull() ?: state.today
    var chosenDay by rememberSaveable { mutableLongStateOf(latest.toEpochDay()) }
    val day = LocalDate.ofEpochDay(chosenDay)
    var monthsBack by rememberSaveable { mutableLongStateOf(state.monthsBackTo(day)) }
    val month = YearMonth.from(state.today).minusMonths(monthsBack)
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    var openLiftId by rememberSaveable { mutableStateOf<String?>(null) }
    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScreenHeader(
                title = stringResource(R.string.stats_history),
                backLabel = stringResource(R.string.stats_back),
                onBack = onBack,
            )
            CardTile {
                MonthHeader(
                    month = month,
                    canGoBack = month > state.months.start,
                    canGoOn = month < state.months.endInclusive,
                    onMove = { monthsBack -= it },
                )
                MonthGrid(month, state, chosen = day, onChoose = { chosenDay = it.toEpochDay() })
            }
            val workouts = state.byDay[day].orEmpty()
            if (workouts.isEmpty()) {
                Text(
                    text = stringResource(
                        if (state.byDay.isEmpty()) R.string.stats_no_history else R.string.stats_rest_day,
                    ),
                    modifier = Modifier.padding(4.dp),
                )
            }
            workouts.forEach { workout ->
                WorkoutDetails(workout, state, onOpenLift = { openLiftId = it }, onDelete = { deleting = workout.id })
            }
        }
        UndoSetChange(
            change = state.undo,
            onUndo = viewModel::undoSetChange,
            onForget = viewModel::forgetSetChange,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding(),
        )
    }
    state.byDay.values.flatten().flatMap { it.lifts }.find { it.id == openLiftId }?.let { lift ->
        SetsSheet(
            lift = lift,
            unit = state.unit,
            onSave = { after ->
                lift.sets.find { it.id == after.id }?.let { viewModel.correctSet(lift.id, before = it, after = after) }
            },
            onRemove = { viewModel.removeSet(lift.id, it) },
            onDismiss = { openLiftId = null },
        ) {
            TextAction(
                text = stringResource(R.string.stats_about_lift),
                onClick = {
                    openLiftId = null
                    onOpenExercise(lift.exercise.id)
                },
            )
        }
    }
    state.byDay.values.flatten().find { it.id == deleting }?.let { workout ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(workout)
                        deleting = null
                    },
                ) { Text(stringResource(R.string.stats_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.stats_keep)) } },
            title = { Text(stringResource(R.string.stats_delete_title)) },
            text = { Text(stringResource(R.string.stats_delete_text)) },
        )
    }
}

private fun HistoryUiState.monthsBackTo(day: LocalDate): Long =
    ChronoUnit.MONTHS.between(YearMonth.from(day), YearMonth.from(today))

@Composable
private fun MonthHeader(month: YearMonth, canGoBack: Boolean, canGoOn: Boolean, onMove: (Long) -> Unit) {
    val locale = LocalLocale.current.platformLocale
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = DateTimeFormatter.ofPattern("LLLL y", locale).format(month),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
        )
        RoundIconButton(
            icon = RepForgeIcons.Previous,
            contentDescription = stringResource(R.string.stats_earlier_month),
            onClick = { onMove(-1) },
            enabled = canGoBack,
        )
        RoundIconButton(
            icon = RepForgeIcons.Next,
            contentDescription = stringResource(R.string.stats_later_month),
            onClick = { onMove(1) },
            enabled = canGoOn,
        )
    }
}

@Composable
private fun MonthGrid(month: YearMonth, state: HistoryUiState, chosen: LocalDate, onChoose: (LocalDate) -> Unit) {
    val locale = LocalLocale.current.platformLocale
    Row(modifier = Modifier.padding(top = 8.dp)) {
        DayOfWeek.entries.forEach {
            Text(
                text = it.getDisplayName(TextStyle.NARROW, locale),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
    val blanks = month.atDay(1).dayOfWeek.ordinal
    val cells = List(blanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    cells.chunked(DAYS_IN_WEEK).forEach { week ->
        Row {
            week.forEach { date -> DayCell(date, state, isChosen = date == chosen, onChoose) }
            repeat(DAYS_IN_WEEK - week.size) { Box(Modifier.weight(1f)) }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RowScope.DayCell(
    date: LocalDate?,
    state: HistoryUiState,
    isChosen: Boolean,
    onChoose: (LocalDate) -> Unit,
) {
    val workouts = date?.let { state.byDay[it] }.orEmpty()
    if (date == null || workouts.isEmpty()) {
        Box(
            Modifier
                .weight(1f)
                .height(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (date != null) Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium)
        }
        return
    }
    val description = stringResource(R.string.stats_day, workouts.joinToString { it.name }, date.mediumText())
    val ring = if (isChosen) MaterialTheme.colorScheme.onSurface else Color.Transparent
    Box(
        modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(3.dp, ring, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button) { onChoose(date) }
            .semantics {
                contentDescription = description
                selected = isChosen
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .background(
                    color = blockColor(state.names.indexOf(workouts.last().name)),
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                ),
        )
        Text(
            text = date.dayOfMonth.toString(),
            modifier = Modifier.clearAndSetSemantics {},
            color = RepForgeTheme.colors.onBlock,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun blockColor(index: Int): Color {
    val colors = RepForgeTheme.colors
    return listOf(colors.second, colors.accent, colors.third)[index.coerceAtLeast(0) % 3]
}

@Composable
private fun WorkoutDetails(
    workout: Workout,
    state: HistoryUiState,
    onOpenLift: (id: String) -> Unit,
    onDelete: () -> Unit,
) {
    val unit = unitName(state.unit)
    Column {
        SectionTitle(workout.name)
        Text(
            text = stringResource(
                R.string.stats_workout_summary,
                workout.duration?.toMinutes() ?: 0,
                workout.tonnage().format(state.unit),
                unit,
            ),
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        val lifts = workout.lifts.filter { it.sets.isNotEmpty() }
        SegmentedColumn {
            lifts.forEachIndexed { index, lift ->
                val sets = lift.sets.map {
                    stringResource(R.string.stats_set, it.weight.format(state.unit), unit, it.reps)
                }
                SegmentedRow(
                    index = index,
                    count = lifts.size,
                    title = lift.exercise.name,
                    supporting = listOf(sets.joinToString(), lift.note).filter { it.isNotBlank() }.joinToString("\n"),
                    onClick = { onOpenLift(lift.id) },
                )
            }
        }
        if (workout.note.isNotBlank()) Text(workout.note, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
        TextAction(stringResource(R.string.stats_delete), onDelete)
    }
}
