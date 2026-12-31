package com.repforge.feature.setup

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.ForgeNumberField
import com.repforge.core.designsystem.component.ScreenHeader
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.designsystem.component.Stepper
import com.repforge.core.designsystem.component.SwitchRow
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.component.describedAs
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.equipment.trainingGoalName
import com.repforge.core.equipment.trainingGoalSummary
import com.repforge.core.equipment.unitName
import com.repforge.core.model.Goal
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import java.time.format.TextStyle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GymScreen(
    state: GymUiState?,
    viewModel: GymViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    onCustomizePlan: (() -> Unit)? = null,
) {
    if (state == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    if (state.isFirstRun) {
        GuidedOnboarding(state, viewModel, onBack, onSaved, onCustomizePlan, modifier)
    } else {
        EquipmentEditor(state, viewModel, onBack, onSaved, modifier)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GuidedOnboarding(
    state: GymUiState,
    viewModel: GymViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onCustomizePlan: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var showsFineTune by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = state.step != SetupStep.Goal) { viewModel.previousStep() }
    val fade = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
    ) {
        ScreenHeader(
            title = stringResource(stepTitle(state.step)),
            backLabel = stringResource(R.string.setup_back),
            onBack = { if (!viewModel.previousStep()) onBack() },
        )
        LinearWavyProgressIndicator(
            progress = { (state.step.ordinal + 1f) / SetupStep.entries.size },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp)
                .describedAs(
                    stringResource(R.string.setup_step_progress, state.step.ordinal + 1, SetupStep.entries.size),
                ),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
        AnimatedContent(
            targetState = state.step,
            modifier = Modifier.weight(1f),
            transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
            label = "setup-step",
        ) { step ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
            ) {
                when (step) {
                    SetupStep.Goal -> GoalStep(state, viewModel)
                    SetupStep.Gym -> GymStep(state, viewModel, onFineTune = { showsFineTune = true })
                    SetupStep.Plan -> PlanStep(state)
                }
            }
        }
        when (state.step) {
            SetupStep.Goal -> ActionButton(
                text = stringResource(R.string.setup_next_gym),
                onClick = { viewModel.nextStep(from = SetupStep.Goal) },
            )

            SetupStep.Gym -> ActionButton(
                text = stringResource(R.string.setup_next_plan),
                onClick = { viewModel.nextStep(from = SetupStep.Gym) },
                enabled = !state.isBodyWeightWrong,
            )

            SetupStep.Plan -> {
                if (onCustomizePlan != null) {
                    TextAction(
                        text = stringResource(R.string.setup_customize_plan),
                        onClick = { viewModel.save(onCustomizePlan) },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 4.dp),
                    )
                }
                ActionButton(
                    text = stringResource(if (state.keepsPlan) R.string.setup_finish else R.string.setup_start_plan),
                    onClick = { viewModel.save(onSaved) },
                    enabled = !state.isSaving && !state.isBodyWeightWrong,
                )
            }
        }
    }
    if (showsFineTune) {
        FineTuneSheet(state, viewModel, onDismiss = { showsFineTune = false })
    }
}

@Composable
private fun EquipmentEditor(
    state: GymUiState,
    viewModel: GymViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
        }
        ActionButton(
            text = stringResource(R.string.setup_save_gym),
            onClick = { viewModel.save(onSaved) },
            enabled = !state.isSaving && !state.isBodyWeightWrong,
        )
    }
}

@Composable
private fun GoalStep(state: GymUiState, viewModel: GymViewModel) {
    Text(text = stringResource(R.string.setup_goal_step_text), modifier = Modifier.padding(horizontal = 4.dp))
    Units(state, viewModel)
    Training(state, viewModel)
}

@Composable
private fun GymStep(state: GymUiState, viewModel: GymViewModel, onFineTune: () -> Unit) {
    Text(text = stringResource(R.string.setup_gym_text), modifier = Modifier.padding(horizontal = 4.dp))
    Profiles(state, viewModel)
    SectionTitle(stringResource(R.string.setup_fine_tune_section))
    SegmentedColumn {
        SegmentedRow(
            index = 0,
            count = 1,
            title = stringResource(R.string.setup_fine_tune_title),
            supporting = gymSummary(state),
            onClick = onFineTune,
            trailing = { Icon(RepForgeIcons.Next, contentDescription = null) },
        )
    }
    BodyWeight(state, viewModel)
}

@Composable
private fun PlanStep(state: GymUiState) {
    val locale = LocalLocale.current.platformLocale
    Text(
        text = if (state.keepsPlan) {
            stringResource(R.string.setup_plan_kept)
        } else {
            pluralStringResource(
                R.plurals.setup_plan_step_text,
                state.starterPlan.size,
                state.starterPlan.size,
                trainingGoalName(state.goal).lowercase(locale),
            )
        },
        modifier = Modifier.padding(horizontal = 4.dp),
    )
    if (state.starterPlan.isNotEmpty()) {
        SectionTitle(stringResource(R.string.setup_plan_days_title))
        SegmentedColumn {
            state.starterPlan.forEachIndexed { index, day ->
                val dayPrefix = day.weekday?.getDisplayName(TextStyle.SHORT, locale)
                val liftsText = day.exercises.joinToString { it.exercise.name }
                val title = if (dayPrefix != null) "$dayPrefix · ${day.name}" else day.name
                SegmentedRow(
                    index = index,
                    count = state.starterPlan.size,
                    title = title,
                    supporting = liftsText,
                    trailing = {
                        Text(
                            text = pluralStringResource(R.plurals.setup_lifts, day.exercises.size, day.exercises.size),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun FineTuneSheet(state: GymUiState, viewModel: GymViewModel, onDismiss: () -> Unit) {
    Sheet(
        title = stringResource(R.string.setup_fine_tune_title),
        onDismiss = onDismiss,
        action = { close ->
            ActionButton(text = stringResource(R.string.setup_done), onClick = close, height = 64.dp)
        },
    ) {
        Bars(state, viewModel)
        Plates(state, viewModel)
        DumbbellsAndCables(state, viewModel)
    }
}

@Composable
private fun Profiles(state: GymUiState, viewModel: GymViewModel) {
    SectionTitle(stringResource(R.string.setup_profile))
    SegmentedColumn {
        GymProfile.entries.forEachIndexed { index, profile ->
            val isSelected = profile == state.profile
            SegmentedRow(
                index = index,
                count = GymProfile.entries.size,
                title = stringResource(profileTitle(profile)),
                modifier = Modifier.semantics { selected = isSelected },
                supporting = stringResource(profileHint(profile)),
                onClick = { viewModel.setProfile(profile) },
                trailing = {
                    if (isSelected) Icon(RepForgeIcons.Check, contentDescription = null)
                },
            )
        }
    }
}

@Composable
private fun gymSummary(state: GymUiState): String {
    val barText = if (state.gym.bar > Weight.Zero && state.gym.plates.any { it.pairs > 0 }) {
        state.gym.bar.text(state.unit)
    } else {
        stringResource(R.string.setup_no_plates)
    }
    val dumbbellText = state.gym.dumbbells.maxOrNull()?.text(state.unit) ?: stringResource(R.string.setup_no_plates)
    return stringResource(R.string.setup_gym_brief, barText, dumbbellText)
}

private fun stepTitle(step: SetupStep): Int = when (step) {
    SetupStep.Goal -> R.string.setup_step_goal_title
    SetupStep.Gym -> R.string.setup_gym_title
    SetupStep.Plan -> R.string.setup_step_plan_title
}

private fun profileTitle(profile: GymProfile): Int = when (profile) {
    GymProfile.Commercial -> R.string.setup_profile_commercial
    GymProfile.HomeBarbell -> R.string.setup_profile_home_barbell
    GymProfile.DumbbellsOnly -> R.string.setup_profile_dumbbells
}

private fun profileHint(profile: GymProfile): Int = when (profile) {
    GymProfile.Commercial -> R.string.setup_profile_commercial_hint
    GymProfile.HomeBarbell -> R.string.setup_profile_home_barbell_hint
    GymProfile.DumbbellsOnly -> R.string.setup_profile_dumbbells_hint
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
    val heaviest = gym.dumbbells.maxOrNull() ?: Weight.Zero
    val hasStack = gym.stackMax > Weight.Zero
    val rows = if (hasStack) 3 else 2
    SectionTitle(stringResource(R.string.setup_dumbbells_and_cables))
    SegmentedColumn {
        SegmentedRow(
            index = 0,
            count = rows,
            title = stringResource(R.string.setup_heaviest_dumbbell),
            supporting = stringResource(R.string.setup_in_steps, preset.dumbbellSpacing.text(state.unit)),
            trailing = {
                Stepper(
                    value = if (heaviest > Weight.Zero) {
                        heaviest.format(state.unit)
                    } else {
                        stringResource(R.string.setup_no_plates)
                    },
                    lessLabel = stringResource(R.string.setup_lighter_dumbbell),
                    moreLabel = stringResource(R.string.setup_heavier_dumbbell),
                    onLess = { viewModel.setHeaviestDumbbell(heaviest - preset.dumbbellSpacing) },
                    onMore = { viewModel.setHeaviestDumbbell(heaviest + preset.dumbbellSpacing) },
                    canLess = heaviest > Weight.Zero,
                )
            },
        )
        SegmentedRow(
            index = 1,
            count = rows,
            title = stringResource(R.string.setup_cable_stack),
            supporting = stringResource(R.string.setup_in_steps, gym.stackStep.text(state.unit)),
            trailing = {
                Stepper(
                    value = if (hasStack) gym.stackMax.format(state.unit) else stringResource(R.string.setup_no_plates),
                    lessLabel = stringResource(R.string.setup_lighter_stack),
                    moreLabel = stringResource(R.string.setup_heavier_stack),
                    onLess = { viewModel.setStackMax(gym.stackMax - preset.stackSpacing) },
                    onMore = { viewModel.setStackMax(gym.stackMax + preset.stackSpacing) },
                    canLess = hasStack,
                )
            },
        )
        if (hasStack) {
            SwitchRow(
                index = 2,
                count = rows,
                title = stringResource(R.string.setup_add_on, preset.addOn.text(state.unit)),
                checked = gym.stackAddOn != null,
                onCheckedChange = viewModel::setAddOn,
                supporting = stringResource(R.string.setup_add_on_hint),
            )
        }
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
