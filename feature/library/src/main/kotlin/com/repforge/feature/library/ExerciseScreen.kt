package com.repforge.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenHeader
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.SystemBarIcons
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.ExercisePicture
import com.repforge.core.equipment.MuscleMap
import com.repforge.core.equipment.WeightChart
import com.repforge.core.equipment.kindName
import com.repforge.core.equipment.muscleName
import com.repforge.core.equipment.unitName
import com.repforge.core.model.Exercise
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.WorkoutSet
import com.repforge.core.model.format
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val FEWEST_CHART_POINTS = 3
private const val SHOWN_SESSIONS = 10

/** What an exercise is, how to do it, and how it has gone. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExerciseScreen(
    state: ExerciseUiState?,
    viewModel: ExerciseViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val exercise = state?.exercise
    SystemBarIcons(darkStatus = if (exercise == null) null else true, darkNavigation = null)
    if (state == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    if (exercise == null) {
        ScreenHeader(
            title = stringResource(R.string.library_deleted),
            backLabel = stringResource(R.string.library_back),
            onBack = onBack,
            modifier = modifier
                .statusBarsPadding()
                .padding(ScreenPadding),
        )
        return
    }
    var isEditing by rememberSaveable { mutableStateOf(false) }
    var asksToDelete by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        Hero(exercise, onBack, onEdit = { isEditing = true }, onDelete = { asksToDelete = true })
        Column(modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 14.dp)) {
            Muscles(exercise)
            if (exercise.cues.isNotEmpty()) {
                SectionTitle(stringResource(R.string.library_how_to))
                Steps(exercise.cues)
            }
            Strength(state)
            Sessions(state)
        }
    }
    if (isEditing) OwnExerciseSheet(exercise, onSave = viewModel::save, onDismiss = { isEditing = false })
    if (asksToDelete) {
        AlertDialog(
            onDismissRequest = { asksToDelete = false },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(onDeleted = onBack) }) {
                    Text(stringResource(R.string.library_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { asksToDelete = false }) { Text(stringResource(R.string.library_keep)) }
            },
            title = { Text(stringResource(R.string.library_delete_title, exercise.name)) },
            text = { Text(stringResource(R.string.library_delete_text)) },
        )
    }
}

@Composable
private fun Hero(exercise: Exercise, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val colors = RepForgeTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.third, RoundedCornerShape(bottomStart = 48.dp, bottomEnd = 48.dp))
            .statusBarsPadding()
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeroButton(RepForgeIcons.Back, stringResource(R.string.library_back), onBack)
            Text(
                text = exercise.name,
                modifier = Modifier.weight(1f),
                color = colors.onBlock,
                style = MaterialTheme.typography.headlineSmall,
            )
            if (exercise.isOwn) {
                HeroButton(RepForgeIcons.Note, stringResource(R.string.library_change), onEdit)
                HeroButton(RepForgeIcons.Trash, stringResource(R.string.library_delete), onDelete)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HeroPill(kindName(exercise.kind))
            HeroPill(stringResource(R.string.library_rest_time, formatRest(exercise.restSeconds)))
        }
        ExercisePicture(
            exerciseId = exercise.id,
            kind = exercise.kind,
            modifier = Modifier.fillMaxWidth(0.86f),
            ground = colors.third,
            animate = true,
        )
    }
}

@Composable
private fun HeroPill(text: String) {
    val colors = RepForgeTheme.colors
    Surface(
        shape = CircleShape,
        color = colors.third,
        contentColor = colors.onBlock,
        border = BorderStroke(1.dp, colors.onBlock.copy(alpha = 0.35f)),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

private fun formatRest(seconds: Int): String = "${seconds / 60}:${"${seconds % 60}".padStart(2, '0')}"

@Composable
private fun HeroButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = RepForgeTheme.colors
    RoundIconButton(icon, label, onClick, containerColor = colors.third, contentColor = colors.onBlock)
}

@Composable
private fun Muscles(exercise: Exercise) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tile(color = RepForgeTheme.colors.second, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.library_main_muscle), style = MaterialTheme.typography.labelMedium)
                Text(muscleName(exercise.muscle), style = MaterialTheme.typography.titleLarge)
            }
            if (exercise.helpers.isNotEmpty()) {
                Tile(
                    color = MaterialTheme.colorScheme.surfaceBright,
                    modifier = Modifier.weight(1f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Text(stringResource(R.string.library_also_works), style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = exercise.helpers.map { muscleName(it) }.joinToString(),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
        val mapLabel = listOf(muscleName(exercise.muscle))
            .plus(exercise.helpers.map { muscleName(it) })
            .joinToString()
        Tile(
            color = MaterialTheme.colorScheme.surfaceBright,
            modifier = Modifier.fillMaxWidth(),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            MuscleMap(
                primary = setOf(exercise.muscle),
                helpers = exercise.helpers,
                description = mapLabel,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Steps(steps: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        steps.forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(RepForgeTheme.colors.accent, MaterialShapes.Cookie9Sided.toShape()),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = (index + 1).toString(),
                        color = RepForgeTheme.colors.onBlock,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Text(text = step, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Strength(state: ExerciseUiState) {
    val best = state.best ?: return
    SectionTitle(stringResource(R.string.library_strength))
    Tile(
        color = MaterialTheme.colorScheme.surfaceBright,
        modifier = Modifier.fillMaxWidth(),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Text(
            text = stringResource(R.string.library_best_set, best.text(state.unit)),
            style = MaterialTheme.typography.titleMedium,
        )
        val points = state.strength
        if (points.size < FEWEST_CHART_POINTS) {
            Text(stringResource(R.string.library_more_sessions), style = MaterialTheme.typography.bodySmall)
        } else {
            WeightChart(
                history = points.map { it.date to it.max },
                forecast = null,
                unit = state.unit,
                color = RepForgeTheme.colors.lift,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp),
            )
        }
    }
}

@Composable
private fun Sessions(state: ExerciseUiState) {
    if (state.sessions.isEmpty()) return
    SectionTitle(stringResource(R.string.library_history))
    val shown = state.sessions.take(SHOWN_SESSIONS)
    SegmentedColumn {
        shown.forEachIndexed { index, session ->
            SegmentedRow(
                index = index,
                count = shown.size,
                title = session.date.short(),
                supporting = session.sets.map { it.text(state.unit) }.joinToString(),
            )
        }
    }
}

@Composable
private fun WorkoutSet.text(unit: WeightUnit): String =
    stringResource(R.string.library_set, weight.format(unit), unitName(unit), reps)

@Composable
private fun LocalDate.short(): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(LocalLocale.current.platformLocale).format(this)
