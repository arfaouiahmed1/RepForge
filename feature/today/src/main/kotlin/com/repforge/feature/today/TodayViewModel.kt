package com.repforge.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.FoodDiaryRepository
import com.repforge.core.data.GymRepository
import com.repforge.core.data.PlanRepository
import com.repforge.core.data.Repositories
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Gym
import com.repforge.core.model.Muscle
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.SetType
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.training.LoadResult
import com.repforge.core.training.SuggestionReason
import com.repforge.core.training.daysAway
import com.repforge.core.training.daysDoneOn
import com.repforge.core.training.lastTrained
import com.repforge.core.training.loadBar
import com.repforge.core.training.nextDay
import com.repforge.core.training.suggestNext
import com.repforge.core.training.tonnage
import com.repforge.core.training.workoutsInWeek
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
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
        /** Monday to Sunday of this week. */
        val week: List<WeekDay>,
        val food: FoodToday,
        val gym: Gym,
        val unit: WeightUnit,
        val trainedThisWeek: Int = 0,
        val targetPerWeek: Int = 3,
        val weekTonnageGrams: Long = 0L,
        val estimatedMinutes: Int = 0,
        val muscles: List<Muscle> = emptyList(),
    ) : TodayUiState
}

data class WeekDay(val day: DayOfWeek, val isTrained: Boolean, val isPlanned: Boolean, val isToday: Boolean)

/** [target] is null until the lifter sets one. */
data class FoodToday(val eaten: Int, val target: Int?)

/** [weight] is null until the exercise has been done once. */
data class TodayLift(
    val id: String,
    val exerciseId: String,
    val name: String,
    val kind: EquipmentKind,
    val sets: Int,
    val reps: IntRange,
    val weight: Weight?,
    /** Null when suggestions are off and [weight] is simply the last one used. */
    val reason: SuggestionReason?,
    val perSide: List<Weight>,
    val isOneDumbbell: Boolean = false,
)

class TodayViewModel(
    private val plan: PlanRepository,
    private val workouts: WorkoutRepository,
    gym: GymRepository,
    settings: SettingsRepository,
    diary: FoodDiaryRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val food: Flow<FoodToday> = flow {
        val today = LocalDate.now(clock)
        emitAll(
            combine(diary.entries(today, today), diary.target) { entries, target ->
                FoodToday(entries.sumOf { it.nutrients.kcal ?: 0.0 }.roundToInt(), target?.kcal)
            },
        )
    }

    val state: StateFlow<TodayUiState> = combine(
        plan.days,
        workouts.active,
        workouts.history,
        combine(gym.gym, settings.settings, ::Pair),
        food,
    ) { days, active, history, (currentGym, currentSettings), foodToday ->
        buildState(days, active, history, currentGym, currentSettings, foodToday)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TodayUiState.Loading)

    /** Starts the shown workout, or picks up the one in progress, then calls [onStarted]. */
    fun start(onStarted: () -> Unit) {
        viewModelScope.launch { if (startNextWorkout(plan, workouts, clock)) onStarted() }
    }

    /** A workout without a plan day; lifts are picked on the way. */
    fun startUnplanned(name: String, onStarted: () -> Unit) {
        viewModelScope.launch {
            workouts.startUnplanned(name)
            onStarted()
        }
    }

    private fun buildState(
        days: List<PlanDay>,
        active: Workout?,
        history: List<Workout>,
        gym: Gym,
        settings: Settings,
        food: FoodToday,
    ): TodayUiState {
        val today = LocalDate.now(clock)
        val done = history.daysDoneOn(today, clock.zone)
        val day = nextDay(days, today, done, history.lastTrained(clock.zone))
        val lifts = active?.lifts ?: day?.exercises?.map { it.asLift() } ?: return TodayUiState.NoPlan
        val thisWeek = workoutsInWeek(history, clock.zone, today)
        val targetPerWeek = days.count { it.exercises.isNotEmpty() }.takeIf { it > 0 } ?: settings.daysPerWeek
        val seconds = lifts.sumOf { it.plannedSets * (it.restSeconds + SET_DURATION_SECONDS) }
        return TodayUiState.Ready(
            workoutName = active?.name ?: day?.name.orEmpty(),
            daysAway = day?.daysAway(today, done),
            weekday = day?.weekday,
            isInProgress = active != null,
            lifts = lifts.map { toLift(it, history, gym, settings.suggestWeights) },
            week = week(days, history, today),
            food = food,
            gym = gym,
            unit = settings.unit,
            trainedThisWeek = thisWeek.size,
            targetPerWeek = targetPerWeek,
            weekTonnageGrams = thisWeek.sumOf { it.tonnage().grams.toLong() },
            estimatedMinutes = if (seconds == 0) 0 else (seconds + 59) / 60,
            muscles = lifts.map { it.exercise.muscle }.distinct(),
        )
    }

    private fun PlannedExercise.asLift() =
        WorkoutLift(id, exercise, sets, reps, targetRepsLeft, restSeconds, "", emptyList(), minRestSeconds)

    private fun toLift(lift: WorkoutLift, history: List<Workout>, gym: Gym, suggest: Boolean): TodayLift {
        val exercise = lift.exercise
        val past = history.flatMap { it.lifts }.filter { it.exercise.id == exercise.id }
        val next = suggestNext(
            sessions = past,
            reps = lift.reps,
            targetRepsLeft = lift.targetRepsLeft,
            plannedSets = lift.plannedSets,
            kind = exercise.kind,
            gym = gym,
        ).takeIf { suggest }
        val lastUsed = past.firstNotNullOfOrNull { one -> one.sets.lastOrNull { it.type == SetType.Working } }
        val weight = if (next == null) lastUsed?.weight else next.weight
        return TodayLift(
            id = lift.id,
            exerciseId = exercise.id,
            name = exercise.name,
            kind = exercise.kind,
            isOneDumbbell = exercise.isOneDumbbell,
            sets = lift.plannedSets,
            reps = lift.reps,
            weight = weight,
            reason = next?.reason,
            perSide = weight?.takeIf { exercise.kind == EquipmentKind.Barbell }?.let { plates(it, gym) }.orEmpty(),
        )
    }

    private fun plates(weight: Weight, gym: Gym): List<Weight> = when (val result = loadBar(weight, gym)) {
        is LoadResult.Exact -> result.loadout.perSide
        is LoadResult.Between -> (result.below ?: result.above)?.perSide.orEmpty()
    }

    private fun week(days: List<PlanDay>, history: List<Workout>, today: LocalDate): List<WeekDay> {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val trained = history.map { it.startedAt.atZone(clock.zone).toLocalDate() }.toSet()
        val planned = days.filter { it.exercises.isNotEmpty() }.mapNotNull { it.weekday }.toSet()
        return DayOfWeek.entries.map { day ->
            val date = monday.with(TemporalAdjusters.nextOrSame(day))
            WeekDay(day, isTrained = date in trained, isPlanned = day in planned, isToday = date == today)
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val SET_DURATION_SECONDS = 45

        fun factory(repositories: Repositories): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TodayViewModel(
                    repositories.plan,
                    repositories.workouts,
                    repositories.gym,
                    repositories.settings,
                    repositories.foodDiary,
                )
            }
        }
    }
}

/** Starts what comes up next, or keeps the workout in progress. False when the plan has no lifts. */
suspend fun startNextWorkout(
    plan: PlanRepository,
    workouts: WorkoutRepository,
    clock: Clock = Clock.systemDefaultZone(),
): Boolean {
    if (workouts.active.first() != null) return true
    val today = LocalDate.now(clock)
    val history = workouts.history.first()
    val done = history.daysDoneOn(today, clock.zone)
    val day = nextDay(plan.days.first(), today, done, history.lastTrained(clock.zone)) ?: return false
    workouts.start(day)
    return true
}
