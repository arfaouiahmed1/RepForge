package com.repforge.wear

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.model.PlanDay
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import com.repforge.core.training.newestSet
import com.repforge.core.watchlink.WatchLog
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class Rest(val startedAt: Instant, val endsAt: Instant)

/** [next] is null once every planned set is done. */
internal data class Training(
    val workout: Workout,
    val next: NextSet?,
    val rest: Rest?,
    val last: Pair<WorkoutLift, WorkoutSet>?,
)

internal data class WatchUiState(
    val hasPlan: Boolean,
    val nextDay: PlanDay?,
    val otherDays: List<PlanDay>,
    val unit: WeightUnit,
    val training: Training?,
    val lastFinished: Workout?,
    val waiting: List<Workout>,
)

internal class WatchViewModel(private val workouts: WatchWorkouts, val clock: Clock) : ViewModel() {
    private val pickedLift = MutableStateFlow<String?>(null)
    private val choice = MutableStateFlow<Choice?>(null)

    /** Null until the log is read. */
    val state: StateFlow<WatchUiState?> = combine(workouts.log, pickedLift, choice, ::uiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MILLIS), null)

    fun begin(day: PlanDay) = launch {
        pickedLift.value = null
        choice.value = null
        workouts.begin(day)
    }

    fun pick(lift: WorkoutLift) {
        pickedLift.value = lift.id
    }

    fun setWeight(weight: Weight) = choose { copy(weight = weight) }

    fun setReps(reps: Int) = choose { copy(reps = reps.coerceAtLeast(1)) }

    fun logSet() = launch {
        val next = state.value?.training?.next ?: return@launch
        workouts.logSet(next.lift.id, next.weight, next.reps)
    }

    fun changeLastReps(reps: Int) = launch { workouts.changeLastReps(reps.coerceAtLeast(1)) }

    fun undoLastSet() = launch { workouts.undoLastSet() }

    fun moveRestEnd(seconds: Int) = launch { workouts.moveRestEnd(Duration.ofSeconds(seconds.toLong())) }

    fun skipRest() = launch { workouts.skipRest() }

    fun finish() = launch { workouts.finish() }

    fun sendWaiting() = launch { workouts.sendWaiting() }

    private fun choose(edit: Choice.() -> Choice) {
        val lift = state.value?.training?.next?.lift ?: return
        val current = choice.value?.takeIf { it.liftId == lift.id && it.setsDone == lift.sets.size }
        choice.value = (current ?: Choice(lift.id, lift.sets.size)).edit()
    }

    private fun uiState(log: WatchLog, pickedId: String?, choice: Choice?): WatchUiState {
        val plan = log.plan
        val nextDay = log.nextDay(LocalDate.now(clock), clock.zone)
        return WatchUiState(
            hasPlan = plan != null,
            nextDay = nextDay,
            otherDays = plan?.days.orEmpty().filter { it.exercises.isNotEmpty() && it.id != nextDay?.id },
            unit = plan?.unit ?: WeightUnit.Kilograms,
            training = if (plan == null) {
                null
            } else {
                log.running?.let { workout ->
                    val last = workout.newestSet()
                    Training(
                        workout = workout,
                        next = nextSet(workout, plan, pickedId, choice),
                        rest = log.restEndsAt?.let { Rest(last?.second?.completedAt ?: it, it) },
                        last = last,
                    )
                }
            },
            lastFinished = log.lastFinished,
            waiting = log.unsent,
        )
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        private const val STOP_MILLIS = 5_000L

        fun factory(workouts: WatchWorkouts, clock: Clock) = viewModelFactory {
            initializer { WatchViewModel(workouts, clock) }
        }
    }
}
