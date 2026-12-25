package com.repforge.feature.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.FoodDiaryRepository
import com.repforge.core.data.Repositories
import com.repforge.core.food.FoodCatalog
import com.repforge.core.model.Food
import com.repforge.core.model.Meal
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What a search shows. [query] is the one the [foods] belong to; blank means recent foods. */
data class FoodResults(val query: String, val foods: List<Food>)

class AddFoodViewModel(
    private val diary: FoodDiaryRepository,
    private val catalog: FoodCatalog,
    private val date: LocalDate,
    meal: Meal,
) : ViewModel() {
    private val mutableMeal = MutableStateFlow(meal)
    val meal: StateFlow<Meal> = mutableMeal.asStateFlow()

    private val mutableQuery = MutableStateFlow("")
    val query: StateFlow<String> = mutableQuery.asStateFlow()

    private val mutableChosen = MutableStateFlow<Food?>(null)
    val chosen: StateFlow<Food?> = mutableChosen.asStateFlow()

    /** Null while loading. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val results: StateFlow<FoodResults?> = combine(
        mutableQuery.mapLatest { query ->
            if (query.isBlank()) return@mapLatest FoodResults("", emptyList())
            delay(TYPING_PAUSE_MILLIS)
            FoodResults(query, catalog.search(query, MOST_RESULTS))
        },
        diary.ownFoods,
        diary.recent(MOST_RECENT),
    ) { found, own, recent ->
        if (found.query.isEmpty()) {
            FoodResults("", recent)
        } else {
            FoodResults(found.query, own.filter { matches(found.query, it) } + found.foods)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun setMeal(meal: Meal) {
        mutableMeal.value = meal
    }

    fun search(query: String) {
        mutableQuery.value = query
    }

    fun choose(food: Food?) {
        mutableChosen.value = food
    }

    fun saveOwnFood(food: Food) {
        viewModelScope.launch {
            diary.saveOwnFood(food)
            mutableChosen.value = food
        }
    }

    fun log(food: Food, grams: Int, onLogged: () -> Unit) {
        viewModelScope.launch {
            diary.log(date, mutableMeal.value, food, grams)
            onLogged()
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val TYPING_PAUSE_MILLIS = 120L
        private const val MOST_RESULTS = 40
        private const val MOST_RECENT = 20

        fun factory(repositories: Repositories, catalog: FoodCatalog, date: LocalDate, meal: Meal) =
            viewModelFactory { initializer { AddFoodViewModel(repositories.foodDiary, catalog, date, meal) } }
    }
}

/** Every word of [query] has to start a word of the food's name or brand, as in the catalogue. */
internal fun matches(query: String, food: Food): Boolean {
    val words = "${food.name} ${food.brand.orEmpty()}".split(' ', ',')
    return query.split(' ', ',').filter { it.isNotBlank() }.all { typed ->
        words.any { it.startsWith(typed, ignoreCase = true) }
    }
}
