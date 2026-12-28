package com.repforge.feature.setup

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.ForgeNumberField
import com.repforge.core.designsystem.component.ScreenHeader
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Stepper
import com.repforge.core.designsystem.component.SwitchRow
import com.repforge.core.equipment.trainingGoalName
import com.repforge.core.equipment.trainingGoalSummary
import com.repforge.core.equipment.unitName
import com.repforge.core.model.Goal
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GymScreen(
    state: GymUiState?,
    viewModel: GymViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
    ) {
        ScreenHeader(
            title = stringResource(R.string.setup_gym_title),
            backLabel = stringResource(R.string.setup_back),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
        ) {
            Text(text = stringResource(R.string.setup_gym_text), modifier = Modifier.padding(horizontal = 4.dp))
            Units(state, viewModel)
            Bars(state, viewModel)
            Plates(state, viewModel)
            DumbbellsAndCables(state, viewModel)
            BodyWeight(state, viewModel)
            Training(state, viewModel)
        }
        ActionButton(
            text = stringResource(R.string.setup_save_gym),
            onClick = { viewModel.save(onSaved) },
            enabled = !state.isSaving && !state.isBodyWeightWrong,
        )
    }
}

@Composable
private fun Units(state: GymUiState, viewModel: GymViewModel) {
    SectionTitle(stringResource(R.string.setup_units))
    ChoiceRow(
        options = WeightUnit.entries,
        selected = state.unit,
        onSelect = viewModel::setUnit,
        label = {
            stringResource(if (it == WeightUnit.Kilograms) R.string.setup_kilograms else R.string.setup_pounds)
        },
    )
    Text(
        text = stringResource(R.string.setup_units_hint),
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun Bars(state: GymUiState, viewModel: GymViewModel) {
    SectionTitle(stringResource(R.string.setup_bar))
    ChoiceRow(
        options = GymPreset.of(state.unit).barWeights,
        selected = state.gym.bar,
        onSelect = viewModel::setBar,
        label = { it.text(state.unit) },
    )
}

@Composable
private fun Plates(state: GymUiState, viewModel: GymViewModel) {
    SectionTitle(stringResource(R.string.setup_plates))
    val plates = GymPreset.of(state.unit).plateWeights
    SegmentedColumn {
        plates.forEachIndexed { index, plate ->
            val pairs = state.gym.plates.find { it.weight == plate }?.pairs ?: 0
            SegmentedRow(
                index = index,
                count = plates.size,
                title = plate.text(state.unit),
                supporting = if (pairs == 0) {
                    stringResource(R.string.setup_no_plates)
                } else {
                    pluralStringResource(R.plurals.setup_pairs, pairs, pairs)
                },
                trailing = {
                    Stepper(
                        value = pairs.toString(),
                        lessLabel = stringResource(R.string.setup_fewer_plates, plate.text(state.unit)),
                        moreLabel = stringResource(R.string.setup_more_plates, plate.text(state.unit)),
                        onLess = { viewModel.setPairs(plate, pairs - 1) },
                        onMore = { viewModel.setPairs(plate, pairs + 1) },
                        canLess = pairs > 0,
                        canMore = pairs < GymViewModel.MAX_PAIRS,
                    )
                },
            )
        }
    }
}

@Composable
private fun DumbbellsAndCables(state: GymUiState, viewModel: GymViewModel) {
    val gym = state.gym
    val preset = GymPreset.of(state.unit)
    val heaviest = gym.dumbbells.maxOrNull() ?: preset.dumbbellSpacing
    SectionTitle(stringResource(R.string.setup_dumbbells_and_cables))
    SegmentedColumn {
        SegmentedRow(
            index = 0,
            count = 3,
            title = stringResource(R.string.setup_heaviest_dumbbell),
            supporting = stringResource(R.string.setup_in_steps, preset.dumbbellSpacing.text(state.unit)),
            trailing = {
                Stepper(
                    value = heaviest.format(state.unit),
                    lessLabel = stringResource(R.string.setup_lighter_dumbbell),
                    moreLabel = stringResource(R.string.setup_heavier_dumbbell),
                    onLess = { viewModel.setHeaviestDumbbell(heaviest - preset.dumbbellSpacing) },
                    onMore = { viewModel.setHeaviestDumbbell(heaviest + preset.dumbbellSpacing) },
                    canLess = heaviest > preset.dumbbellSpacing,
                )
            },
        )
        SegmentedRow(
            index = 1,
            count = 3,
            title = stringResource(R.string.setup_cable_stack),
            supporting = stringResource(R.string.setup_in_steps, gym.stackStep.text(state.unit)),
            trailing = {
                Stepper(
                    value = gym.stackMax.format(state.unit),
                    lessLabel = stringResource(R.string.setup_lighter_stack),
                    moreLabel = stringResource(R.string.setup_heavier_stack),
                    onLess = { viewModel.setStackMax(gym.stackMax - preset.stackSpacing) },
                    onMore = { viewModel.setStackMax(gym.stackMax + preset.stackSpacing) },
                    canLess = gym.stackMax > gym.stackStep,
                )
            },
        )
        SwitchRow(
            index = 2,
            count = 3,
            title = stringResource(R.string.setup_add_on, preset.addOn.text(state.unit)),
            checked = gym.stackAddOn != null,
            onCheckedChange = viewModel::setAddOn,
            supporting = stringResource(R.string.setup_add_on_hint),
        )
    }
}

@Composable
private fun BodyWeight(state: GymUiState, viewModel: GymViewModel) {
    SectionTitle(stringResource(R.string.setup_body_weight))
    ForgeNumberField(
        text = state.bodyWeight,
        onTextChange = viewModel::setBodyWeight,
        label = stringResource(R.string.setup_body_weight_label),
        unit = unitName(state.unit),
        supporting = stringResource(R.string.setup_body_weight_hint),
        problem = stringResource(R.string.setup_body_weight_wrong).takeIf { state.isBodyWeightWrong },
    )
}

@Composable
private fun Training(state: GymUiState, viewModel: GymViewModel) {
    SectionTitle(stringResource(R.string.setup_training))
    SegmentedColumn {
        SegmentedRow(
            index = 0,
            count = 2,
            title = stringResource(R.string.setup_goal),
            supporting = trainingGoalSummary(state.goal),
            below = {
                ChoiceRow(
                    options = Goal.entries,
                    selected = state.goal,
                    onSelect = viewModel::setGoal,
                    label = { trainingGoalName(it) },
                )
            },
        )
        SegmentedRow(
            index = 1,
            count = 2,
            title = stringResource(R.string.setup_days_per_week),
            supporting = stringResource(R.string.setup_days_per_week_hint),
            trailing = {
                Stepper(
                    value = state.daysPerWeek.toString(),
                    lessLabel = stringResource(R.string.setup_fewer_days),
                    moreLabel = stringResource(R.string.setup_more_days),
                    onLess = { viewModel.setDaysPerWeek(state.daysPerWeek - 1) },
                    onMore = { viewModel.setDaysPerWeek(state.daysPerWeek + 1) },
                    canLess = state.daysPerWeek > GymViewModel.MIN_DAYS_PER_WEEK,
                    canMore = state.daysPerWeek < GymViewModel.MAX_DAYS_PER_WEEK,
                )
            },
        )
    }
}

@Composable
private fun Weight.text(unit: WeightUnit): String =
    stringResource(R.string.setup_weight_with_unit, format(unit), unitName(unit))
