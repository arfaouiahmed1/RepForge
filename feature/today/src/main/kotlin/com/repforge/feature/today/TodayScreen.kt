package com.repforge.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.component.clearOfTabs
import com.repforge.core.designsystem.component.describedAs
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.EquipmentThumbnail
import com.repforge.core.equipment.ExercisePicture
import com.repforge.core.equipment.sampleWeight
import com.repforge.core.equipment.unitName
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import com.repforge.core.training.SuggestionReason
import java.time.format.TextStyle
import kotlin.math.abs

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TodayScreen(
    state: TodayUiState,
    onStart: () -> Unit,
    onOpenFood: () -> Unit,
    onOpenExercise: (id: String) -> Unit,
    onEditPlan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        TodayUiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }

        TodayUiState.NoPlan -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(modifier = Modifier.padding(ScreenPadding), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = stringResource(R.string.today_no_plan), style = MaterialTheme.typography.headlineSmall)
                ActionButton(
                    text = stringResource(R.string.today_edit_plan),
                    onClick = onEditPlan,
                    modifier = Modifier.padding(top = 18.dp),
                )
            }
        }

        is TodayUiState.Ready -> Column(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding, vertical = 8.dp)
                .clearOfTabs(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = dayText(state),
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            BigNumber(
                text = state.workoutName,
                maxSize = 96.sp,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .semantics { heading() },
                color = MaterialTheme.colorScheme.onSurface,
            )
            WeekStrip(state.week)
            WorkoutTile(state, onStart)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                state.lifts.firstOrNull { it.weight != null }?.let { NextWeight(it, state.unit, Modifier.weight(1.2f)) }
                FoodTile(state.food, onOpenFood, Modifier.weight(1f))
            }
            SectionTitle(stringResource(R.string.today_lifts))
            Lifts(state, onOpenExercise)
        }
    }
}

/** This week: filled where a workout was done, ringed where one is planned, square today. */
@Composable
private fun WeekStrip(week: List<WeekDay>) {
    val locale = LocalLocale.current.platformLocale
    val colors = RepForgeTheme.colors
    val scheme = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        week.forEach { day ->
            val name = day.day.getDisplayName(TextStyle.FULL, locale)
            val description = stringResource(
                when {
                    day.isTrained -> R.string.today_day_trained
                    day.isPlanned -> R.string.today_day_planned
                    else -> R.string.today_day_free
                },
                name,
            )
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .describedAs(description),
                shape = RoundedCornerShape(if (day.isToday) 14.dp else 26.dp),
                color = when {
                    day.isTrained -> colors.accent
                    day.isToday -> scheme.inverseSurface
                    else -> scheme.surfaceBright
                },
                contentColor = when {
                    day.isTrained -> colors.onBlock
                    day.isToday -> scheme.inverseOnSurface
                    else -> scheme.onSurface
                },
                border = if (day.isPlanned && !day.isTrained) BorderStroke(2.5.dp, scheme.onSurface) else null,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = day.day.getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkoutTile(state: TodayUiState.Ready, onStart: () -> Unit) {
    val colors = RepForgeTheme.colors
    Tile(
        color = colors.hero,
        modifier = Modifier.fillMaxWidth(),
        contentColor = colors.onHero,
        contentPadding = PaddingValues(14.dp),
    ) {
        state.lifts.firstOrNull()?.let { lift ->
            ExercisePicture(exerciseId = lift.exerciseId, kind = lift.kind, modifier = Modifier.fillMaxWidth())
            Row(
                modifier = Modifier.padding(start = 6.dp, top = 6.dp, end = 6.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BigNumber(text = lift.name, maxSize = 40.sp, modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.today_sets_times_reps, lift.sets, lift.reps.first, lift.reps.last),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
        ActionButton(
            text = stringResource(if (state.isInProgress) R.string.today_resume else R.string.today_start),
            onClick = onStart,
            height = 76.dp,
            containerColor = colors.accent,
            contentColor = colors.onBlock,
        )
    }
}

@Composable
private fun NextWeight(lift: TodayLift, unit: WeightUnit, modifier: Modifier = Modifier) {
    val weight = lift.weight ?: return
    Tile(color = RepForgeTheme.colors.second, modifier = modifier.height(PairHeight)) {
        Text(
            text = stringResource(R.string.today_next_lift, lift.name),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        BigNumber(text = weight.format(unit), maxSize = 72.sp, modifier = Modifier.weight(1f))
        Text(
            text = stringResource(
                when (lift.reason) {
                    SuggestionReason.ReachedTop -> R.string.today_step_up
                    SuggestionReason.MissedTwice -> R.string.today_step_down
                    else -> R.string.today_same_again
                },
                unitName(unit),
            ),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
        )
    }
}

private val PairHeight = 156.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FoodTile(food: FoodToday, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val target = food.target
    Surface(
        onClick = onOpen,
        modifier = modifier.height(PairHeight),
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceBright,
        contentColor = scheme.onSurface,
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            val left = target?.minus(food.eaten)
            Text(
                text = stringResource(
                    when {
                        left == null -> R.string.today_food_eaten
                        left < 0 -> R.string.today_food_over
                        else -> R.string.today_food_left
                    },
                ),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
            )
            BigNumber(
                text = abs(left ?: food.eaten).toString(),
                maxSize = 60.sp,
                modifier = Modifier.weight(1f),
            )
            if (target != null && target > 0) {
                LinearWavyProgressIndicator(
                    progress = { (food.eaten.toFloat() / target).coerceAtMost(1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = RepForgeTheme.colors.protein,
                    trackColor = scheme.surfaceContainerHigh,
                )
            }
        }
    }
}

@Composable
private fun Lifts(state: TodayUiState.Ready, onOpenExercise: (String) -> Unit) {
    SegmentedColumn {
        state.lifts.forEachIndexed { index, lift ->
            SegmentedRow(
                index = index,
                count = state.lifts.size,
                title = lift.name,
                supporting = lift.summary(state.unit),
                onClick = { onOpenExercise(lift.exerciseId) },
                trailing = {
                    EquipmentThumbnail(
                        kind = lift.kind,
                        weight = lift.weight ?: sampleWeight(lift.kind),
                        perSide = lift.perSide,
                        gym = state.gym,
                    )
                },
            )
        }
    }
}

@Composable
private fun dayText(state: TodayUiState.Ready): String {
    val weekday = state.weekday?.getDisplayName(TextStyle.FULL, LocalLocale.current.platformLocale)
    return when {
        state.isInProgress -> stringResource(R.string.today_in_progress)
        state.daysAway == 0 -> stringResource(R.string.today_today)
        weekday != null -> stringResource(R.string.today_next_on, weekday)
        else -> stringResource(R.string.today_next_up)
    }
}

@Composable
private fun TodayLift.summary(unit: WeightUnit): String {
    val plan = pluralStringResource(R.plurals.today_sets_of_reps, sets, sets, reps.first, reps.last)
    val load = weight ?: return plan
    val name = unitName(unit)
    val weightText = when (kind) {
        EquipmentKind.Barbell, EquipmentKind.Stack -> stringResource(R.string.today_weight, load.format(unit), name)
        EquipmentKind.Dumbbell -> stringResource(R.string.today_weight_each, load.format(unit), name)
        EquipmentKind.BodyWeight -> stringResource(R.string.today_weight_added, load.format(unit), name)
    }
    return stringResource(R.string.today_weight_and_plan, weightText, plan)
}
