package com.repforge.feature.food

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenHeader
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SearchField
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.model.Food
import com.repforge.core.model.Meal
import java.util.UUID

@Composable
fun AddFoodScreen(
    viewModel: AddFoodViewModel,
    onBack: () -> Unit,
    onScan: (Meal) -> Unit,
    onLogged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val chosen by viewModel.chosen.collectAsStateWithLifecycle()
    var isAddingOwn by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val meal by viewModel.meal.collectAsStateWithLifecycle()
    BackHandler(enabled = chosen != null) { viewModel.choose(null) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(
            title = stringResource(R.string.food_add_to, mealName(meal)),
            backLabel = stringResource(R.string.food_back),
            onBack = onBack,
            actions = {
                RoundIconButton(RepForgeIcons.Scan, stringResource(R.string.food_scan), onClick = { onScan(meal) })
            },
        )
        ChoiceRow(
            options = Meal.entries,
            selected = meal,
            onSelect = viewModel::setMeal,
            label = { mealName(it) },
        )
        SearchField(query, onQueryChange = viewModel::search, label = stringResource(R.string.food_search))
        Results(
            results = results,
            onChoose = {
                focus.clearFocus()
                viewModel.choose(it)
            },
            onAddOwn = { isAddingOwn = true },
            modifier = Modifier.weight(1f),
        )
        AnimatedVisibility(
            visible = chosen != null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            chosen?.let { food ->
                // With the keyboard open there may be less room than the tile needs.
                PortionTile(
                    food = food,
                    addLabel = stringResource(R.string.food_add),
                    onAdd = { viewModel.log(food, it, onLogged) },
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            }
        }
    }
    if (isAddingOwn) {
        val id = rememberSaveable { UUID.randomUUID().toString() }
        OwnFoodSheet(start = null, id = id, onSave = viewModel::saveOwnFood, onDismiss = { isAddingOwn = false })
    }
}

@Composable
private fun Results(
    results: FoodResults?,
    onChoose: (Food) -> Unit,
    onAddOwn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val foods = results?.foods.orEmpty()
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (results != null) {
            item(key = "title") {
                when {
                    foods.isEmpty() && results.query.isEmpty() -> Text(stringResource(R.string.food_search_hint))
                    foods.isEmpty() -> Text(stringResource(R.string.food_no_match))
                    results.query.isEmpty() -> SectionTitle(stringResource(R.string.food_recent))
                }
            }
        }
        itemsIndexed(foods, key = { _, food -> "${food.source}-${food.id}" }) { index, food ->
            SegmentedRow(
                index = index,
                count = foods.size,
                title = food.name,
                supporting = listOfNotNull(food.brand, stringResource(R.string.food_per_100_short)).joinToString(),
                onClick = { onChoose(food) },
                trailing = { Text(kcalText(food.per100g.kcal), style = MaterialTheme.typography.titleMedium) },
            )
        }
        item(key = "own") { TextAction(stringResource(R.string.food_own_new), onAddOwn) }
    }
}
