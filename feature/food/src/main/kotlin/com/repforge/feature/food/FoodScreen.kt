package com.repforge.feature.food

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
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
import com.repforge.core.designsystem.component.CardTile
import com.repforge.core.designsystem.component.MacroSplitBar
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.SwitchRow
import com.repforge.core.designsystem.component.TabTitle
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.component.clearOfTabs
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.FoodTarget
import com.repforge.core.model.Meal
import com.repforge.core.model.MealEntry
import java.time.LocalDate
import java.time.LocalTime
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
    onScan: (LocalDate, Meal) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    var isSettingTarget by rememberSaveable { mutableStateOf(false) }
    var openEntry by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenPadding, vertical = 8.dp)
            .clearOfTabs(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TabTitle(stringResource(R.string.food_title))
        SearchBar(
            onSearch = { onAdd(state.date, mealAt(LocalTime.now())) },
            onScan = { onScan(state.date, mealAt(LocalTime.now())) },
        )
        DayPicker(state, viewModel)
        Energy(state, onSetTarget = { isSettingTarget = true })
        Macros(state)
        Column {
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
        SegmentedColumn {
            SwitchRow(
                index = 0,
                count = 1,
                title = stringResource(R.string.food_fully_logged),
                checked = state.isFullyLogged,
                onCheckedChange = { viewModel.setFullyLogged(state.date, it) },
                supporting = stringResource(R.string.food_fully_logged_detail),
            )
        }
    }
    if (isSettingTarget) {
        TargetSheet(
            target = state.target,
            bodyWeight = state.bodyWeight,
            today = state.today,
            onSave = viewModel::setTarget,
            onDismiss = { isSettingTarget = false },
        )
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

/** Opens the search for the meal the time of day suggests; the screen after it can still change that. */
@Composable
private fun SearchBar(onSearch: () -> Unit, onScan: () -> Unit) {
    val colors = RepForgeTheme.colors
    Surface(onClick = onSearch, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceBright) {
        Row(
            modifier = Modifier.padding(start = 18.dp, top = 6.dp, end = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(RepForgeIcons.Search, contentDescription = null)
            Text(
                text = stringResource(R.string.food_search),
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
            RoundIconButton(
                icon = RepForgeIcons.Scan,
                contentDescription = stringResource(R.string.food_scan),
                onClick = onScan,
                containerColor = colors.accent,
                contentColor = colors.onBlock,
            )
        }
    }
}

@Composable
private fun DayPicker(state: FoodUiState, viewModel: FoodViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = dayName(state),
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
        )
        RoundIconButton(
            icon = RepForgeIcons.Previous,
            contentDescription = stringResource(R.string.food_earlier_day),
            onClick = viewModel::showEarlierDay,
        )
        RoundIconButton(
            icon = RepForgeIcons.Next,
            contentDescription = stringResource(R.string.food_later_day),
            onClick = viewModel::showLaterDay,
            enabled = state.date < state.today,
        )
    }
}

@Composable
private fun Energy(state: FoodUiState, onSetTarget: () -> Unit) {
    val eaten = (state.total.kcal ?: 0.0).roundToInt()
    val target = state.target
    val number = if (target == null) eaten else abs(target.kcal - eaten)
    Tile(color = RepForgeTheme.colors.accent, modifier = Modifier.fillMaxWidth()) {
        BigNumber(text = number.toString(), maxSize = 128.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (target == null) {
                    stringResource(R.string.food_eaten)
                } else {
                    comparisonText(eaten, target)
                },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            TextAction(
                text = stringResource(if (target == null) R.string.food_set_target else R.string.food_change_target),
                onClick = onSetTarget,
                color = RepForgeTheme.colors.onBlock,
            )
        }
    }
}

@Composable
private fun comparisonText(eaten: Int, target: FoodTarget): String {
    val isOver = eaten > target.kcal
    val text = if (eaten in target.kcalRange) {
        if (isOver) R.string.food_over_on_target else R.string.food_left_on_target
    } else {
        if (isOver) R.string.food_over else R.string.food_left
    }
    return stringResource(text, target.kcal)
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
    val hasMacros = (total.protein ?: 0.0) + (total.carbs ?: 0.0) + (total.fat ?: 0.0) > 0.0
    CardTile {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (hasMacros) {
                MacroSplitBar(
                    proteinKcal = (total.protein ?: 0.0).toFloat() * KCAL_PER_GRAM_PROTEIN_CARBS,
                    carbsKcal = (total.carbs ?: 0.0).toFloat() * KCAL_PER_GRAM_PROTEIN_CARBS,
                    fatKcal = (total.fat ?: 0.0).toFloat() * KCAL_PER_GRAM_FAT,
                    contentDescription = macrosText(total),
                    targetKcal = target?.kcal?.toFloat(),
                )
            }
            Macro(stringResource(R.string.food_protein), total.protein, target?.protein, colors.protein, isLeast = true)
            Macro(stringResource(R.string.food_carbs), total.carbs, target?.carbs, colors.carbs, isLeast = false)
            Macro(stringResource(R.string.food_fat), total.fat, target?.fat, colors.fat, isLeast = true)
            if (state.incomplete > 0) {
                Text(
                    text = pluralStringResource(R.plurals.food_incomplete, state.incomplete, state.incomplete),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

private const val KCAL_PER_GRAM_PROTEIN_CARBS = 4f
private const val KCAL_PER_GRAM_FAT = 9f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Macro(name: String, eaten: Double?, target: Int?, color: Color, isLeast: Boolean) {
    val isTracked = target != null && target > 0
    val grams = (eaten ?: 0.0).roundToInt()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .size(10.dp)
                    .background(color, CircleShape),
            )
            Text(text = name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(
                text = when {
                    target == null || !isTracked -> stringResource(R.string.food_grams, grams)
                    isLeast -> stringResource(R.string.food_grams_of_at_least, grams, target)
                    else -> stringResource(R.string.food_grams_of, grams, target)
                },
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (target != null && isTracked) {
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
    val total = entries.map { it.nutrients }.sum()
    Column(modifier = Modifier.padding(start = 4.dp)) {
        Text(text = kcalText(total.kcal), style = MaterialTheme.typography.titleMedium)
        Text(text = macrosText(total), style = MaterialTheme.typography.bodyMedium)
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
