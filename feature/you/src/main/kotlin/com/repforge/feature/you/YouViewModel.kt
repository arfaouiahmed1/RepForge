package com.repforge.feature.you

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.BodyWeightRepository
import com.repforge.core.data.PlanRepository
import com.repforge.core.data.Repositories
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.Exercise
import com.repforge.core.model.Goal
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.training.BodyWeightPoint
import com.repforge.core.training.Forecast
import com.repforge.core.training.TrainingDay
import com.repforge.core.training.bodyWeightTrend
import com.repforge.core.training.forecast
import com.repforge.core.training.strengthHistory
import com.repforge.core.training.tonnage
import com.repforge.core.training.trainingGrid
import com.repforge.core.training.weeksOnPlan
import com.repforge.core.training.workoutsInWeek
import java.time.Clock
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class YouUiState(
    val grid: List<TrainingDay>,
    /** Finished inside the grid. */
    val workouts: Int,
    val weeksOnPlan: Int,
    /** Reps times weight, for everything inside the grid. A strong year is more grams than an Int holds. */
    val liftedGrams: Long,
    /** The most trained lift first. */
    val bests: List<LiftBest>,
    val bodyWeight: List<BodyWeightPoint>,
    /** Null until there is enough to go on. */
    val bodyForecast: Forecast?,
    val lastWeighIn: BodyWeightEntry?,
    val unit: WeightUnit,
    /** Just taken out, and still to be put back. */
    val removed: BodyWeightEntry?,
    val goal: Goal = Goal.Strength,
    val daysPerWeek: Int = 3,
    val trainedThisWeek: Int = 0,
)

data class LiftBest(val exercise: Exercise, val max: Weight)

class YouViewModel(
    plan: PlanRepository,
    workouts: WorkoutRepository,
    private val bodyWeights: BodyWeightRepository,
    settings: SettingsRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val removed = MutableStateFlow<BodyWeightEntry?>(null)

    /** Null while loading. */
    val state: StateFlow<YouUiState?> = combine(
        plan.days,
        workouts.history,
        bodyWeights.entries,
        settings.settings,
        removed,
    ) { days, history, weights, currentSettings, removedEntry ->
        buildState(days.count { it.exercises.isNotEmpty() }, history, weights, currentSettings, removedEntry)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun logBodyWeight(weight: Weight) {
        viewModelScope.launch { bodyWeights.log(weight) }
    }

    fun removeBodyWeight(entry: BodyWeightEntry) {
        viewModelScope.launch {
            bodyWeights.remove(entry.id)
            removed.value = entry
        }
    }

    fun undoRemove() {
        val entry = removed.value ?: return
        removed.value = null
        viewModelScope.launch { bodyWeights.restore(entry) }
    }

    /** [entry] stays out. Another one may have been removed since. */
    fun forgetRemoved(entry: BodyWeightEntry) {
        removed.compareAndSet(entry, null)
    }

    private fun buildState(
        plannedPerWeek: Int,
        history: List<Workout>,
        weights: List<BodyWeightEntry>,
        settings: Settings,
        removed: BodyWeightEntry?,
    ): YouUiState {
        val today = LocalDate.now(clock)
        val grid = trainingGrid(history, clock.zone, today, GRID_WEEKS)
        val start = grid.first().date.atStartOfDay(clock.zone).toInstant()
        val shown = history.filter { it.startedAt >= start }
        val trend = bodyWeightTrend(weights, clock.zone)
        val targetPerWeek = plannedPerWeek.takeIf { it > 0 } ?: settings.daysPerWeek
        val rawDaily = weights
            .groupBy { it.measuredAt.atZone(clock.zone).toLocalDate() }
            .toSortedMap()
            .map { (date, day) -> date to Weight(day.map { it.weight.grams.toDouble() }.average().roundToInt()) }
        return YouUiState(
            grid = grid,
            workouts = shown.size,
            weeksOnPlan = weeksOnPlan(history, targetPerWeek, clock.zone, today),
            liftedGrams = shown.sumOf { it.tonnage().grams.toLong() },
            bests = bests(history),
            bodyWeight = trend,
            bodyForecast = forecast(rawDaily, today, FORECAST_WEEKS),
            lastWeighIn = weights.lastOrNull(),
            unit = settings.unit,
            removed = removed,
            goal = settings.goal,
            daysPerWeek = targetPerWeek,
            trainedThisWeek = workoutsInWeek(history, clock.zone, today).size,
        )
    }

    private fun bests(history: List<Workout>): List<LiftBest> = history.flatMap { it.lifts }
        .filter { it.sets.isNotEmpty() }
        .groupBy { it.exercise.id }
        .values
        .sortedByDescending { it.size }
        .mapNotNull { lifts ->
            val exercise = lifts.first().exercise
            strengthHistory(history, exercise.id, clock.zone).maxOfOrNull { it.max }?.let { LiftBest(exercise, it) }
        }
        .take(SHOWN_BESTS)

    companion object {
        internal const val GRID_WEEKS = 20
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val FORECAST_WEEKS = 4
        private const val SHOWN_BESTS = 5

        fun factory(repositories: Repositories): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                YouViewModel(repositories.plan, repositories.workouts, repositories.bodyWeight, repositories.settings)
            }
        }
    }
}
