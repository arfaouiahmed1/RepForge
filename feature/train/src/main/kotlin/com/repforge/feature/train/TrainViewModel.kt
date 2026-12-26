package com.repforge.feature.train

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.PlanRepository
import com.repforge.core.data.Repositories
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import java.time.DayOfWeek
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A lift taken off a day, kept so that it can be put back where it was. */
data class RemovedLift(val dayId: String, val lift: PlannedExercise, val order: List<String>)

data class TrainUiState(
    val days: List<PlanDay>,
    /** Null only when the plan has no days. */
    val selected: PlanDay?,
    val isWorkoutRunning: Boolean,
    val removed: RemovedLift?,
) {
    val canAddDay: Boolean get() = days.size < DayOfWeek.entries.size
}

class TrainViewModel(private val plan: PlanRepository, private val workouts: WorkoutRepository) : ViewModel() {
    private val selectedId = MutableStateFlow<String?>(null)
    private val removed = MutableStateFlow<RemovedLift?>(null)

    /** Null while loading. */
    val state: StateFlow<TrainUiState?> =
        combine(plan.days, workouts.active, selectedId, removed) { days, active, id, removedLift ->
            TrainUiState(
                days = days,
                selected = days.find { it.id == id } ?: days.firstOrNull(),
                isWorkoutRunning = active != null,
                removed = removedLift,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun select(dayId: String) = selectedId.update { dayId }

    fun moveUp(liftId: String) {
        val day = state.value?.selected ?: return
        val order = day.exercises.map { it.id }.toMutableList()
        val index = order.indexOf(liftId)
        if (index < 1) return
        order.add(index - 1, order.removeAt(index))
        viewModelScope.launch { plan.reorder(day.id, order) }
    }

    fun remove(lift: PlannedExercise) {
        val day = state.value?.selected ?: return
        viewModelScope.launch {
            plan.remove(lift.id)
            removed.value = RemovedLift(day.id, lift, day.exercises.map { it.id })
        }
    }

    fun undoRemove() {
        val undone = removed.value ?: return
        removed.value = null
        viewModelScope.launch {
            plan.save(undone.dayId, undone.lift)
            plan.reorder(undone.dayId, undone.order)
        }
    }

    fun forgetRemoved(lift: RemovedLift) = removed.update { if (it == lift) null else it }

    fun save(lift: PlannedExercise) {
        val day = state.value?.selected ?: return
        viewModelScope.launch { plan.save(day.id, lift) }
    }

    fun addDay(name: String, weekday: DayOfWeek?) {
        viewModelScope.launch { selectedId.value = plan.addDay(name, weekday) }
    }

    fun updateDay(dayId: String, name: String, weekday: DayOfWeek?) {
        viewModelScope.launch { plan.updateDay(dayId, name, weekday) }
    }

    fun removeDay(dayId: String) {
        viewModelScope.launch { plan.removeDay(dayId) }
    }

    /** Starts the selected day, or returns to the workout in progress, then calls [onStarted]. */
    fun start(onStarted: () -> Unit) {
        val day = state.value?.selected
        viewModelScope.launch {
            if (workouts.active.first() == null) workouts.start(day ?: return@launch)
            onStarted()
        }
    }

    /** A workout without a plan day; lifts are picked on the way. */
    fun startUnplanned(name: String, onStarted: () -> Unit) {
        viewModelScope.launch {
            workouts.startUnplanned(name)
            onStarted()
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(repositories: Repositories): ViewModelProvider.Factory = viewModelFactory {
            initializer { TrainViewModel(repositories.plan, repositories.workouts) }
        }
    }
}
