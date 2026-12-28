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
import com.repforge.core.model.Exercise
import com.repforge.core.model.Muscle
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutSet
import com.repforge.core.training.Forecast
import com.repforge.core.training.Plateau
import com.repforge.core.training.StrengthPoint
import com.repforge.core.training.WeekCount
import com.repforge.core.training.bestSet
import com.repforge.core.training.forecast
import com.repforge.core.training.plateau
import com.repforge.core.training.setsPerMuscle
import com.repforge.core.training.strengthHistory
import com.repforge.core.training.tonnagePerWeek
import com.repforge.core.training.usualSets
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

data class StatsUiState(
    /** Lifts with an estimated max, the most trained first. */
    val lifts: List<Exercise>,
    /** Null until one of the lifts has an estimated max. */
    val strength: LiftStrength?,
    val tonnage: List<Pair<LocalDate, Weight>>,
    val weeks: List<WeekCount>,
    /** This week, the most trained first, and then those that are usually trained. */
    val muscles: List<MuscleSets>,
    val unit: WeightUnit,
)

/** [usual] is null until there are enough weeks to tell. */
data class MuscleSets(val muscle: Muscle, val sets: Double, val usual: ClosedFloatingPointRange<Double>?)

data class LiftStrength(
    val exercise: Exercise,
    val points: List<StrengthPoint>,
    val best: WorkoutSet?,
    /** Null until there is enough to go on. */
    val forecast: Forecast?,
    val plateau: Plateau?,
)

class StatsViewModel(
    plan: PlanRepository,
    workouts: WorkoutRepository,
    bodyWeights: BodyWeightRepository,
    settings: SettingsRepository,
    diary: FoodDiaryRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val selectedLift = MutableStateFlow<String?>(null)

    /** Null while loading. */
    val state: StateFlow<StatsUiState?> = combine(
        plan.days,
        workouts.history,
        settings.settings,
        selectedLift,
    ) { days, history, currentSettings, liftId ->
        buildState(days.count { it.exercises.isNotEmpty() }, history, currentSettings, liftId)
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

    private fun buildState(
        plannedPerWeek: Int,
        history: List<Workout>,
        settings: Settings,
        liftId: String?,
    ): StatsUiState {
        val today = LocalDate.now(clock)
        val targetPerWeek = plannedPerWeek.takeIf { it > 0 } ?: settings.daysPerWeek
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
        val sets = setsPerMuscle(workoutsInWeek(history, clock.zone, today))
        val usual = usualSets(history, clock.zone, today)
        val trained = sets.keys + usual.filterValues { it.endInclusive > 0 }.keys
        return StatsUiState(
            lifts = lifts,
            strength = lift?.let { strengthOf(it, history, today) },
            tonnage = tonnagePerWeek(history, clock.zone, today, SHOWN_WEEKS),
            weeks = weeklyConsistency(history, targetPerWeek, clock.zone, today, SHOWN_WEEKS),
            muscles = trained.map { MuscleSets(it, sets[it] ?: 0.0, usual[it]) }.sortedByDescending { it.sets },
            unit = settings.unit,
        )
    }

    private fun strengthOf(lift: Exercise, history: List<Workout>, today: LocalDate): LiftStrength {
        val points = strengthHistory(history, lift.id, clock.zone)
        return LiftStrength(
            exercise = lift,
            points = points,
            best = bestSet(history, lift.id),
            forecast = forecast(points.map { it.date to it.max }, today, FORECAST_WEEKS),
            plateau = plateau(points, today),
        )
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val SHOWN_WEEKS = 8
        private const val FORECAST_WEEKS = 4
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
