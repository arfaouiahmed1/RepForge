package com.repforge.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.BodyWeightRepository
import com.repforge.core.data.FoodDiaryRepository
import com.repforge.core.data.PlanRepository
import com.repforge.core.data.Repositories
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.Exercise
import com.repforge.core.model.Muscle
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutSet
import com.repforge.core.training.BodyWeightPoint
import com.repforge.core.training.StrengthPoint
import com.repforge.core.training.WeekCount
import com.repforge.core.training.bestSet
import com.repforge.core.training.bodyWeightTrend
import com.repforge.core.training.setsPerMuscle
import com.repforge.core.training.strengthHistory
import com.repforge.core.training.tonnagePerWeek
import com.repforge.core.training.weeklyConsistency
import com.repforge.core.training.workoutsInWeek
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StatsUiState(
    /** Lifts with an estimated max, the most trained first. */
    val lifts: List<Exercise>,
    /** Null until one of the lifts has an estimated max. */
    val strength: LiftStrength?,
    val tonnage: List<Pair<LocalDate, Weight>>,
    val weeks: List<WeekCount>,
    val bodyWeight: List<BodyWeightPoint>,
    val lastWeighIn: BodyWeightEntry?,
    /** This week, the most trained first. */
    val muscles: List<Pair<Muscle, Double>>,
    val unit: WeightUnit,
)

data class LiftStrength(val exercise: Exercise, val points: List<StrengthPoint>, val best: WorkoutSet?)

class StatsViewModel(
    plan: PlanRepository,
    workouts: WorkoutRepository,
    private val bodyWeights: BodyWeightRepository,
    settings: SettingsRepository,
    diary: FoodDiaryRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val selectedLift = MutableStateFlow<String?>(null)

    /** Null while loading. */
    val state: StateFlow<StatsUiState?> = combine(
        plan.days,
        workouts.history,
        bodyWeights.entries,
        settings.settings,
        selectedLift,
    ) { days, history, weights, currentSettings, liftId ->
        buildState(days.count { it.exercises.isNotEmpty() }, history, weights, currentSettings.unit, liftId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    /** Null while loading. */
    val food: StateFlow<FoodStats?> = flow {
        val today = LocalDate.now(clock)
        val firstDay = today.minusDays(FOOD_DAYS - 1)
        val entries = diary.entries(firstDay, today)
        emitAll(
            combine(entries, diary.targets, bodyWeights.entries) { eaten, targets, weights ->
                foodStats(eaten, targets, weights.lastOrNull()?.weight, firstDay, today)
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun selectLift(exerciseId: String) {
        selectedLift.value = exerciseId
    }

    fun logBodyWeight(weight: Weight) {
        viewModelScope.launch { bodyWeights.log(weight) }
    }

    fun removeBodyWeight(entry: BodyWeightEntry) {
        viewModelScope.launch { bodyWeights.remove(entry.id) }
    }

    private fun buildState(
        plannedPerWeek: Int,
        history: List<Workout>,
        weights: List<BodyWeightEntry>,
        unit: WeightUnit,
        liftId: String?,
    ): StatsUiState {
        val today = LocalDate.now(clock)
        val lifts = history.flatMap { it.lifts }
            .filter { it.sets.isNotEmpty() }
            .groupingBy { it.exercise }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .distinctBy { it.id }
            .filter { bestSet(history, it.id) != null }
        val lift = lifts.find { it.id == liftId } ?: lifts.firstOrNull()
        val muscles = setsPerMuscle(workoutsInWeek(history, clock.zone, today))
        return StatsUiState(
            lifts = lifts,
            strength = lift?.let {
                LiftStrength(it, strengthHistory(history, it.id, clock.zone), bestSet(history, it.id))
            },
            tonnage = tonnagePerWeek(history, clock.zone, today, SHOWN_WEEKS),
            weeks = weeklyConsistency(history, plannedPerWeek, clock.zone, today, SHOWN_WEEKS),
            bodyWeight = bodyWeightTrend(weights, clock.zone),
            lastWeighIn = weights.lastOrNull(),
            muscles = muscles.toList().sortedByDescending { it.second },
            unit = unit,
        )
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val SHOWN_WEEKS = 8
        private const val FOOD_DAYS = 7L

        fun factory(repositories: Repositories): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                StatsViewModel(
                    repositories.plan,
                    repositories.workouts,
                    repositories.bodyWeight,
                    repositories.settings,
                    repositories.foodDiary,
                )
            }
        }
    }
}
