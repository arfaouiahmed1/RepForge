package com.repforge.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.GymRepository
import com.repforge.core.data.PlanRepository
import com.repforge.core.data.Repositories
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Gym
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.training.LoadResult
import com.repforge.core.training.loadBar
import com.repforge.core.training.suggestNext
import com.repforge.core.training.tonnage
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface TodayUiState {
    data object Loading : TodayUiState

    /** Every day of the plan has been emptied. */
    data object NoPlan : TodayUiState

    data class Ready(
        val workoutName: String,
        /** Days until this workout: 0 is today. Null when the plan day has no weekday. */
        val daysAway: Int?,
        val weekday: DayOfWeek?,
        val isInProgress: Boolean,
        val lifts: List<TodayLift>,
        /** Null when nothing has been finished this week. */
        val weekTonnage: Weight?,
        val gym: Gym,
        val unit: WeightUnit,
    ) : TodayUiState
}

/** [weight] is null until the exercise has been done once. */
data class TodayLift(
    val id: String,
    val exerciseId: String,
    val name: String,
    val kind: EquipmentKind,
    val sets: Int,
    val reps: IntRange,
    val weight: Weight?,
    val perSide: List<Weight>,
)

class TodayViewModel(
    private val plan: PlanRepository,
    private val workouts: WorkoutRepository,
    gym: GymRepository,
    settings: SettingsRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    val state: StateFlow<TodayUiState> = combine(
        plan.days,
        workouts.active,
        workouts.history,
        gym.gym,
        settings.settings,
    ) { days, active, history, currentGym, currentSettings ->
        buildState(days, active, history, currentGym, currentSettings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TodayUiState.Loading)

    /** Starts the shown workout, or picks up the one in progress, then calls [onStarted]. */
    fun start(onStarted: () -> Unit) {
        viewModelScope.launch {
            if (workouts.active.first() == null) {
                val today = LocalDate.now(clock)
                val done = workouts.history.first().doneOn(today)
                val day = nextDay(plan.days.first(), today, done) ?: return@launch
                workouts.start(day)
            }
            onStarted()
        }
    }

    private fun buildState(
        days: List<PlanDay>,
        active: Workout?,
        history: List<Workout>,
        gym: Gym,
        settings: Settings,
    ): TodayUiState {
        val today = LocalDate.now(clock)
        val done = history.doneOn(today)
        val day = days.find { it.id == active?.planDayId } ?: nextDay(days, today, done) ?: return TodayUiState.NoPlan
        return TodayUiState.Ready(
            workoutName = active?.name ?: day.name,
            daysAway = day.daysAway(today, done),
            weekday = day.weekday,
            isInProgress = active != null,
            lifts = day.exercises.map { toLift(it, history, gym) },
            weekTonnage = weekTonnage(history, today),
            gym = gym,
            unit = settings.unit,
        )
    }

    private fun List<Workout>.doneOn(date: LocalDate): Set<String> =
        filter { it.startedAt.atZone(clock.zone).toLocalDate() == date }.mapNotNull { it.planDayId }.toSet()

    private fun toLift(planned: PlannedExercise, history: List<Workout>, gym: Gym): TodayLift {
        val exercise = planned.exercise
        val past = history.flatMap { it.lifts }.filter { it.exercise.id == exercise.id }
        val weight = suggestNext(
            sessions = past,
            reps = planned.reps,
            targetRepsLeft = planned.targetRepsLeft,
            plannedSets = planned.sets,
            kind = exercise.kind,
            gym = gym,
        ).weight
        return TodayLift(
            id = planned.id,
            exerciseId = exercise.id,
            name = exercise.name,
            kind = exercise.kind,
            sets = planned.sets,
            reps = planned.reps,
            weight = weight,
            perSide = weight?.takeIf { exercise.kind == EquipmentKind.Barbell }?.let { plates(it, gym) }.orEmpty(),
        )
    }

    private fun plates(weight: Weight, gym: Gym): List<Weight> = when (val result = loadBar(weight, gym)) {
        is LoadResult.Exact -> result.loadout.perSide
        is LoadResult.Between -> (result.below ?: result.above)?.perSide.orEmpty()
    }

    private fun weekTonnage(history: List<Workout>, today: LocalDate): Weight? {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val start = monday.atStartOfDay(clock.zone).toInstant()
        val thisWeek = history.filter { it.startedAt >= start }
        if (thisWeek.isEmpty()) return null
        return thisWeek.fold(Weight.Zero) { total, workout -> total + workout.tonnage() }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(repositories: Repositories): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TodayViewModel(repositories.plan, repositories.workouts, repositories.gym, repositories.settings)
            }
        }
    }
}

/**
 * The plan day that comes up first from [today] on; the ones already [done] today wait a week. Days
 * without a weekday come after those with one.
 */
internal fun nextDay(days: List<PlanDay>, today: LocalDate, done: Set<String> = emptySet()): PlanDay? = days
    .filter { it.exercises.isNotEmpty() }
    .minByOrNull { it.daysAway(today, done) ?: (2 * DayOfWeek.entries.size) }

private fun PlanDay.daysAway(today: LocalDate, done: Set<String>): Int? {
    val days = weekday?.let { daysUntil(it, today) } ?: return null
    return if (days == 0 && id in done) DayOfWeek.entries.size else days
}

internal fun daysUntil(weekday: DayOfWeek, today: LocalDate): Int =
    ChronoUnit.DAYS.between(today, today.with(TemporalAdjusters.nextOrSame(weekday))).toInt()
