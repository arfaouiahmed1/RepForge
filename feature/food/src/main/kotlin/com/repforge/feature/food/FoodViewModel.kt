package com.repforge.feature.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.BodyWeightRepository
import com.repforge.core.data.FoodDiaryRepository
import com.repforge.core.data.Repositories
import com.repforge.core.model.FoodTarget
import com.repforge.core.model.Meal
import com.repforge.core.model.MealEntry
import com.repforge.core.model.Nutrients
import com.repforge.core.model.Weight
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FoodUiState(
    val date: LocalDate,
    val today: LocalDate,
    val entries: List<MealEntry>,
    /** Meals eaten the day before that are still empty on [date]. */
    val copyable: Set<Meal>,
    /** The target that applied on [date], or null before the first one. */
    val target: FoodTarget?,
    /** The lifter says that nothing is missing on [date]. */
    val isFullyLogged: Boolean,
    /** The last weigh-in, to show grams per kilogram. */
    val bodyWeight: Weight?,
) {
    val total: Nutrients = entries.map { it.nutrients }.sum()

    /** Entries whose source did not give every number, so the total is too low. */
    val incomplete: Int = entries.count { !it.nutrients.isComplete }
}

/** Adds up what is known. An unknown number counts as nothing here, so say so next to the total. */
internal fun List<Nutrients>.sum() = Nutrients(
    kcal = sumOf { it.kcal ?: 0.0 },
    protein = sumOf { it.protein ?: 0.0 },
    carbs = sumOf { it.carbs ?: 0.0 },
    fat = sumOf { it.fat ?: 0.0 },
)

class FoodViewModel(
    private val diary: FoodDiaryRepository,
    bodyWeights: BodyWeightRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val daysBack = MutableStateFlow(0L)

    /** Null while loading. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<FoodUiState?> = daysBack.flatMapLatest { back ->
        val today = LocalDate.now(clock)
        val date = today.minusDays(back)
        combine(
            diary.entries(date.minusDays(1), date),
            diary.targets,
            diary.completeDays,
            bodyWeights.entries,
        ) { entries, targets, completeDays, weighIns ->
            val (current, before) = entries.partition { it.date == date }
            FoodUiState(
                date = date,
                today = today,
                entries = current,
                copyable = before.map { it.meal }.toSet() - current.map { it.meal }.toSet(),
                target = targets.lastOrNull { !it.validFrom.isAfter(date) },
                isFullyLogged = date in completeDays,
                bodyWeight = weighIns.lastOrNull()?.weight,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun showEarlierDay() = daysBack.update { it + 1 }

    fun showLaterDay() = daysBack.update { (it - 1).coerceAtLeast(0) }

    fun setGrams(entry: MealEntry, grams: Int) {
        viewModelScope.launch { diary.setGrams(entry.id, grams) }
    }

    fun remove(entry: MealEntry) {
        viewModelScope.launch { diary.remove(entry.id) }
    }

    fun copyFromDayBefore(meal: Meal, date: LocalDate) {
        viewModelScope.launch { diary.copyMeal(meal, from = date.minusDays(1), to = date) }
    }

    fun setFullyLogged(date: LocalDate, isFullyLogged: Boolean) {
        viewModelScope.launch { diary.setComplete(date, isFullyLogged) }
    }

    /** Applies from today on; earlier days keep the target they had. */
    fun setTarget(target: FoodTarget) {
        viewModelScope.launch { diary.setTarget(target.copy(validFrom = LocalDate.now(clock))) }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(repositories: Repositories): ViewModelProvider.Factory = viewModelFactory {
            initializer { FoodViewModel(repositories.foodDiary, repositories.bodyWeight) }
        }
    }
}
