package com.repforge.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.Repositories
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.ChangedSet
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutSet
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HistoryUiState(
    val byDay: Map<LocalDate, List<Workout>>,
    /** Names in the order they were first used, so a kind of workout keeps its colour. */
    val names: List<String>,
    val today: LocalDate,
    val unit: WeightUnit,
    /** The last change to a logged set, while it can be taken back. */
    val undo: ChangedSet?,
) {
    val months: ClosedRange<YearMonth> =
        (byDay.keys.minOrNull()?.let { YearMonth.from(it) } ?: YearMonth.from(today))..YearMonth.from(today)
}

class HistoryViewModel(
    private val workouts: WorkoutRepository,
    settings: SettingsRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val changedSet = MutableStateFlow<ChangedSet?>(null)
    private val pendingEmptyWorkoutId = MutableStateFlow<String?>(null)

    /** Null while loading. */
    val state: StateFlow<HistoryUiState?> = combine(
        workouts.history,
        settings.settings,
        changedSet,
        pendingEmptyWorkoutId,
    ) { history, currentSettings, undo, pendingEmptyId ->
        val oldestFirst = history
            .filterNot { it.id == pendingEmptyId }
            .sortedBy { it.startedAt }
        HistoryUiState(
            byDay = oldestFirst.groupBy { it.startedAt.atZone(clock.zone).toLocalDate() },
            names = oldestFirst.map { it.name }.distinct(),
            today = LocalDate.now(clock),
            unit = currentSettings.unit,
            undo = undo,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun delete(workout: Workout) {
        viewModelScope.launch {
            if (pendingEmptyWorkoutId.value == workout.id) pendingEmptyWorkoutId.value = null
            workouts.delete(workout.id)
        }
    }

    fun correctSet(liftId: String, before: WorkoutSet, after: WorkoutSet) {
        if (before == after) return
        viewModelScope.launch {
            flushEmptyWorkout()
            workouts.saveSet(liftId, after)
            changedSet.value = ChangedSet(liftId, before, isRemoved = false)
        }
    }

    fun removeSet(liftId: String, set: WorkoutSet) {
        val owner = state.value
            ?.byDay
            ?.values
            ?.flatten()
            ?.find { workout -> workout.lifts.any { it.id == liftId } }
        val remainingSets = owner?.lifts?.sumOf { lift -> lift.sets.count { it.id != set.id } }
        viewModelScope.launch {
            flushEmptyWorkout()
            workouts.removeSet(set.id)
            pendingEmptyWorkoutId.value = owner?.id?.takeIf { remainingSets == 0 }
            changedSet.value = ChangedSet(liftId, set, isRemoved = true)
        }
    }

    fun undoSetChange() {
        val change = changedSet.value ?: return
        changedSet.value = null
        pendingEmptyWorkoutId.value = null
        viewModelScope.launch { workouts.saveSet(change.liftId, change.before) }
    }

    fun forgetSetChange(change: ChangedSet) {
        if (changedSet.compareAndSet(change, null)) {
            viewModelScope.launch { flushEmptyWorkout() }
        }
    }

    private suspend fun flushEmptyWorkout() {
        val emptyId = pendingEmptyWorkoutId.value ?: return
        pendingEmptyWorkoutId.value = null
        withContext(NonCancellable) { workouts.delete(emptyId) }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(repositories: Repositories): ViewModelProvider.Factory = viewModelFactory {
            initializer { HistoryViewModel(repositories.workouts, repositories.settings) }
        }
    }
}
