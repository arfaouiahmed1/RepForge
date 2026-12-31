package com.repforge.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.CardTile
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.component.clearOfTabs
import com.repforge.core.designsystem.component.describedAs
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.EquipmentThumbnail
import com.repforge.core.equipment.ExercisePicture
import com.repforge.core.equipment.SamplePlates
import com.repforge.core.equipment.muscleName
import com.repforge.core.equipment.sampleWeight
import com.repforge.core.equipment.unitName
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import com.repforge.core.training.SuggestionReason
import java.text.NumberFormat
import java.time.format.TextStyle
import kotlin.math.abs

private const val MAX_WORKOUT_MUSCLES = 3

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TodayScreen(
    state: TodayUiState,
    onStart: () -> Unit,
    onStartUnplanned: (name: String) -> Unit,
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
                val name = stringResource(R.string.today_unplanned_name)
                TextAction(
                    text = stringResource(R.string.today_start_unplanned),
                    onClick = { onStartUnplanned(name) },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        is TodayUiState.Ready -> {
            // A workout that starts or ends makes this another page, which is read from the top.
            val scroll = key(state.workoutName, state.isInProgress) { rememberScrollState() }
            Page(state, scroll, onStart, onOpenFood, onOpenExercise, modifier)
        }
    }
}

@Composable
private fun Page(
    state: TodayUiState.Ready,
    scroll: ScrollState,
    onStart: () -> Unit,
    onOpenFood: () -> Unit,
    onOpenExercise: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scroll)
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
        val next = state.lifts.firstOrNull { it.weight != null }
        if (next == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ThisWeekTile(state, Modifier.weight(1f))
                FoodTile(state.food, onOpenFood, Modifier.weight(1f))
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NextWeight(next, state.unit, Modifier.weight(1.2f))
                FoodTile(state.food, onOpenFood, Modifier.weight(1f))
            }
            ThisWeekCard(state)
        }
        SectionTitle(stringResource(R.string.today_lifts))
        Lifts(state, onOpenExercise)
    }
}

/** This week: ticked where a workout was done, ringed where one is planned, square today. */
@Composable
private fun WeekStrip(week: List<WeekDay>) {
    val locale = LocalLocale.current.platformLocale
    val colors = RepForgeTheme.colors
    val scheme = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        week.forEach { day ->
            val name = day.day.getDisplayName(TextStyle.FULL, locale)
            val status = stringResource(
                when {
                    day.isTrained -> R.string.today_day_trained
                    day.isPlanned -> R.string.today_day_planned
                    else -> R.string.today_day_free
                },
                name,
            )
            val description = if (day.isToday) stringResource(R.string.today_day_is_today, status) else status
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
                    if (day.isTrained) {
                        Icon(RepForgeIcons.Check, contentDescription = null)
                    } else {
                        Text(
                            text = day.day.getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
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
            ExercisePicture(
                exerciseId = lift.exerciseId,
                kind = lift.kind,
                modifier = Modifier.fillMaxWidth(),
                animate = true,
            )
            Row(
                modifier = Modifier.padding(start = 6.dp, top = 6.dp, end = 6.dp, bottom = 10.dp),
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
        WorkoutPills(state)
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
private fun WorkoutPills(state: TodayUiState.Ready) {
    val totalSets = state.lifts.sumOf { it.sets }
    if (state.lifts.isEmpty() && state.estimatedMinutes == 0) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, bottom = 12.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (state.lifts.isNotEmpty()) {
            HeroPill(pluralStringResource(R.plurals.today_lift_count, state.lifts.size, state.lifts.size))
            HeroPill(pluralStringResource(R.plurals.today_set_count, totalSets, totalSets))
        }
        if (state.estimatedMinutes > 0) HeroPill(stringResource(R.string.today_est_minutes, state.estimatedMinutes))
        state.muscles.take(MAX_WORKOUT_MUSCLES).forEach { muscle -> HeroPill(muscleName(muscle)) }
    }
}

@Composable
private fun HeroPill(text: String) {
    val colors = RepForgeTheme.colors
    Surface(
        shape = CircleShape,
        color = colors.hero,
        contentColor = colors.onHero,
        border = BorderStroke(1.dp, colors.onHero.copy(alpha = 0.35f)),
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
private fun NextWeight(lift: TodayLift, unit: WeightUnit, modifier: Modifier = Modifier) {
    val weight = lift.weight ?: return
    Tile(color = RepForgeTheme.colors.second, modifier = modifier.height(pairHeight())) {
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
                    SuggestionReason.ReachedTop, SuggestionReason.TooEasy -> R.string.today_step_up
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

/** Grows with the text size, so both tiles stay equally high. */
@Composable
private fun pairHeight(): Dp = with(LocalDensity.current) { 156.sp.toDp() }

@Composable
private fun FoodTile(food: FoodToday, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onOpen,
        modifier = modifier.height(pairHeight()),
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceBright,
        contentColor = scheme.onSurface,
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(text = food.label(), style = MaterialTheme.typography.titleSmall, maxLines = 1)
            BigNumber(text = food.number(), maxSize = 60.sp, modifier = Modifier.weight(1f))
            FoodProgress(food)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThisWeekTile(state: TodayUiState.Ready, modifier: Modifier = Modifier) {
    val colors = RepForgeTheme.colors
    val target = state.targetPerWeek.coerceAtLeast(1)
    Tile(color = colors.third, modifier = modifier.height(pairHeight())) {
        Text(
            text = stringResource(R.string.today_this_week),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
        )
        BigNumber(
            text = stringResource(R.string.today_week_ratio, state.trainedThisWeek, target),
            maxSize = 60.sp,
            modifier = Modifier.weight(1f),
        )
        LinearWavyProgressIndicator(
            progress = { (state.trainedThisWeek.toFloat() / target).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = colors.onBlock,
            trackColor = colors.onBlock.copy(alpha = 0.2f),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThisWeekCard(state: TodayUiState.Ready) {
    val target = state.targetPerWeek.coerceAtLeast(1)
    val volume = state.weekTonnageGrams / state.unit.grams
    val formatted = NumberFormat.getIntegerInstance(LocalLocale.current.platformLocale).format(volume)
    CardTile {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = pluralStringResource(R.plurals.today_week_workouts, target, state.trainedThisWeek, target),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            if (state.weekTonnageGrams > 0L) {
                Text(
                    text = stringResource(R.string.today_week_volume, formatted, unitName(state.unit)),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
        LinearWavyProgressIndicator(
            progress = { (state.trainedThisWeek.toFloat() / target).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}

private fun FoodToday.number(): String = abs(target?.minus(eaten) ?: eaten).toString()

@Composable
private fun FoodToday.label(): String {
    val left = target?.minus(eaten)
    return stringResource(
        when {
            left == null -> R.string.today_food_eaten
            left < 0 -> R.string.today_food_over
            else -> R.string.today_food_left
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FoodProgress(food: FoodToday) {
    val target = food.target ?: return
    if (target <= 0) return
    LinearWavyProgressIndicator(
        progress = { (food.eaten.toFloat() / target).coerceAtMost(1f) },
        modifier = Modifier.fillMaxWidth(),
        color = RepForgeTheme.colors.protein,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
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
                        perSide = if (lift.weight == null) SamplePlates else lift.perSide,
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

        EquipmentKind.Dumbbell -> stringResource(
            if (isOneDumbbell) R.string.today_weight else R.string.today_weight_each,
            load.format(unit),
            name,
        )

        EquipmentKind.BodyWeight -> stringResource(R.string.today_weight_added, load.format(unit), name)
    }
    return stringResource(R.string.today_weight_and_plan, weightText, plan)
}
