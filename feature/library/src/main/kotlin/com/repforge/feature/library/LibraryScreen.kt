package com.repforge.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenHeader
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SearchField
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.equipment.ExerciseThumbnail
import com.repforge.core.equipment.kindName
import com.repforge.core.equipment.muscleName
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibraryScreen(
    state: LibraryUiState?,
    viewModel: LibraryViewModel,
    onBack: () -> Unit,
    onOpenExercise: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    var query by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf<EquipmentKind?>(null) }
    var isAdding by rememberSaveable { mutableStateOf(false) }
    val shown = state.exercises.ofKind(kind).filter { exercise ->
        val muscles = (listOf(exercise.muscle) + exercise.helpers).map { muscleName(it) }
        matches(query, muscles + exercise.name)
    }
    val motion = MaterialTheme.motionScheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(
            title = state.dayName?.let { stringResource(R.string.library_add_to, it) }
                ?: stringResource(R.string.library_title),
            backLabel = stringResource(R.string.library_back),
            onBack = onBack,
            modifier = Modifier.padding(top = 8.dp),
            supporting = pluralStringResource(R.plurals.library_count, shown.size, shown.size),
        ) {
            RoundIconButton(RepForgeIcons.Plus, stringResource(R.string.library_new), onClick = { isAdding = true })
        }
        SearchField(query, onQueryChange = { query = it }, label = stringResource(R.string.library_search))
        ChoiceRow(
            options = listOf(null) + EquipmentKind.entries,
            selected = kind,
            onSelect = { kind = it },
            label = { choice -> choice?.let { kindName(it) } ?: stringResource(R.string.library_all) },
        )
        if (shown.isEmpty()) Text(stringResource(R.string.library_no_match), Modifier.padding(4.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            itemsIndexed(shown, key = { _, exercise -> exercise.id }) { index, exercise ->
                ExerciseRow(
                    index = index,
                    count = shown.size,
                    exercise = exercise,
                    isPlanned = exercise.id in state.plannedIds,
                    onClick = {
                        if (state.dayName == null) {
                            onOpenExercise(exercise.id)
                        } else {
                            viewModel.addToDay(exercise, onAdded = onBack)
                        }
                    },
                    modifier = Modifier.animateItem(
                        fadeInSpec = motion.defaultEffectsSpec(),
                        placementSpec = motion.defaultSpatialSpec(),
                        fadeOutSpec = motion.fastEffectsSpec(),
                    ),
                )
            }
        }
    }
    if (isAdding) OwnExerciseSheet(exercise = null, onSave = viewModel::saveOwn, onDismiss = { isAdding = false })
}

@Composable
private fun ExerciseRow(
    index: Int,
    count: Int,
    exercise: Exercise,
    isPlanned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val detail = stringResource(R.string.library_muscle_and_kind, muscleName(exercise.muscle), kindName(exercise.kind))
    SegmentedRow(
        index = index,
        count = count,
        title = exercise.name,
        modifier = modifier,
        supporting = if (isPlanned) stringResource(R.string.library_on_this_day, detail) else detail,
        onClick = onClick,
        trailing = { ExerciseThumbnail(exercise.id, exercise.kind) },
    )
}
