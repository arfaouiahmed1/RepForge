package com.repforge.feature.food

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.SystemBarIcons
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.Meal
import com.repforge.core.model.MealEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FoodScreen(
    state: FoodUiState?,
    viewModel: FoodViewModel,
    onAdd: (LocalDate, Meal) -> Unit,
    modifier: Modifier = Modifier,
) {
    SystemBarIcons(darkStatus = if (state == null) null else true, darkNavigation = null)
    if (state == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    var isSettingTarget by rememberSaveable { mutableStateOf(false) }
    var openEntry by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Hero(state, viewModel, onSetTarget = { isSettingTarget = true })
        Column(Modifier.padding(start = ScreenPadding, end = ScreenPadding, bottom = 18.dp)) {
            Macros(state)
            Meal.entries.forEach { meal ->
                MealSection(
                    meal = meal,
                    entries = state.entries.filter { it.meal == meal },
                    canCopy = meal in state.copyable,
                    onCopy = { viewModel.copyFromDayBefore(meal, state.date) },
                    onAdd = { onAdd(state.date, meal) },
                    onOpen = { openEntry = it.id },
                )
            }
        }
    }
    if (isSettingTarget) {
        TargetSheet(state.target, onSave = viewModel::setTarget, onDismiss = { isSettingTarget = false })
    }
    state.entries.find { it.id == openEntry }?.let { entry ->
        EntrySheet(
            entry = entry,
            onSave = { viewModel.setGrams(entry, it) },
            onRemove = { viewModel.remove(entry) },
            onDismiss = { openEntry = null },
        )
    }
}

@Composable
private fun Hero(state: FoodUiState, viewModel: FoodViewModel, onSetTarget: () -> Unit) {
    val ink = RepForgeTheme.colors.onBlock
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(RepForgeTheme.colors.coral, RoundedCornerShape(bottomStart = 52.dp, bottomEnd = 52.dp))
            .statusBarsPadding()
            .padding(start = 22.dp, top = 8.dp, end = 14.dp, bottom = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = dayName(state),
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                color = ink,
                style = MaterialTheme.typography.headlineSmall,
            )
            RoundIconButton(
                icon = RepForgeIcons.Previous,
                contentDescription = stringResource(R.string.food_earlier_day),
                onClick = viewModel::showEarlierDay,
                containerColor = ink,
                contentColor = RepForgeTheme.colors.coral,
            )
            if (state.date < state.today) {
                RoundIconButton(
                    icon = RepForgeIcons.Next,
                    contentDescription = stringResource(R.string.food_later_day),
                    onClick = viewModel::showLaterDay,
                    containerColor = ink,
                    contentColor = RepForgeTheme.colors.coral,
                )
            }
        }
        val eaten = (state.total.kcal ?: 0.0).roundToInt()
        val target = state.target
        val number = if (target == null) eaten else abs(target.kcal - eaten)
        BigNumber(text = number.toString(), maxSize = 118.sp, color = ink)
        Text(
            text = when {
                target == null -> stringResource(R.string.food_eaten)
                eaten > target.kcal -> stringResource(R.string.food_over, target.kcal)
                else -> stringResource(R.string.food_left, target.kcal)
            },
            color = ink,
            style = MaterialTheme.typography.titleMedium,
        )
        TextAction(
            text = stringResource(if (target == null) R.string.food_set_target else R.string.food_change_target),
            onClick = onSetTarget,
            modifier = Modifier.offset(x = (-4).dp),
            color = ink,
        )
    }
}

@Composable
private fun dayName(state: FoodUiState): String = when (state.date) {
    state.today -> stringResource(R.string.food_today)

    state.today.minusDays(1) -> stringResource(R.string.food_yesterday)

    else ->
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(LocalLocale.current.platformLocale)
            .format(state.date)
}

@Composable
private fun Macros(state: FoodUiState) {
    val colors = RepForgeTheme.colors
    val total = state.total
    val target = state.target
    Column(
        modifier = Modifier.padding(start = 6.dp, top = 18.dp, end = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Macro(stringResource(R.string.food_protein), total.protein, target?.protein, colors.protein)
        Macro(stringResource(R.string.food_carbs), total.carbs, target?.carbs, colors.carbs)
        Macro(stringResource(R.string.food_fat), total.fat, target?.fat, colors.fat)
        if (state.incomplete > 0) {
            Text(
                text = pluralStringResource(R.plurals.food_incomplete, state.incomplete, state.incomplete),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Macro(name: String, eaten: Double?, target: Int?, color: Color) {
    val grams = (eaten ?: 0.0).roundToInt()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text(text = name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (target == null) {
                    stringResource(R.string.food_grams, grams)
                } else {
                    stringResource(R.string.food_grams_of, grams, target)
                },
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (target != null && target > 0) {
            val stroke = with(LocalDensity.current) { Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round) }
            LinearWavyProgressIndicator(
                progress = { (grams.toFloat() / target).coerceAtMost(1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp),
                color = color,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                stroke = stroke,
                trackStroke = stroke,
            )
        }
    }
}

@Composable
private fun MealSection(
    meal: Meal,
    entries: List<MealEntry>,
    canCopy: Boolean,
    onCopy: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (MealEntry) -> Unit,
) {
    val name = mealName(meal)
    Row(modifier = Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionTitle(text = name, modifier = Modifier.weight(1f))
        RoundIconButton(RepForgeIcons.Plus, stringResource(R.string.food_add_to, name), onClick = onAdd)
    }
    if (entries.isEmpty()) {
        if (canCopy) {
            TextAction(stringResource(R.string.food_copy), onCopy)
        } else {
            Text(text = stringResource(R.string.food_nothing), modifier = Modifier.padding(start = 4.dp))
        }
        return
    }
    SegmentedColumn {
        entries.forEachIndexed { index, entry ->
            SegmentedRow(
                index = index,
                count = entries.size,
                title = entry.name,
                supporting = stringResource(R.string.food_grams, entry.grams),
                onClick = { onOpen(entry) },
                trailing = { Text(kcalText(entry.nutrients.kcal), style = MaterialTheme.typography.titleMedium) },
            )
        }
    }
}
