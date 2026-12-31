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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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

    /** Null while loading. */
    val state: StateFlow<HistoryUiState?> = combine(
        workouts.history,
        settings.settings,
        changedSet,
    ) { history, currentSettings, undo ->
        val oldestFirst = history.sortedBy { it.startedAt }
        HistoryUiState(
            byDay = oldestFirst.groupBy { it.startedAt.atZone(clock.zone).toLocalDate() },
            names = oldestFirst.map { it.name }.distinct(),
            today = LocalDate.now(clock),
            unit = currentSettings.unit,
            undo = undo,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun delete(workout: Workout) {
        viewModelScope.launch { workouts.delete(workout.id) }
    }

    fun correctSet(liftId: String, before: WorkoutSet, after: WorkoutSet) {
        if (before == after) return
        viewModelScope.launch {
            workouts.saveSet(liftId, after)
            changedSet.value = ChangedSet(liftId, before, isRemoved = false)
        }
    }

    fun removeSet(liftId: String, set: WorkoutSet) {
        viewModelScope.launch {
            workouts.removeSet(set.id)
            changedSet.value = ChangedSet(liftId, set, isRemoved = true)
        }
    }

    fun undoSetChange() {
        val change = changedSet.value ?: return
        changedSet.value = null
        viewModelScope.launch { workouts.saveSet(change.liftId, change.before) }
    }

    fun forgetSetChange(change: ChangedSet) {
        changedSet.compareAndSet(change, null)
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(repositories: Repositories): ViewModelProvider.Factory = viewModelFactory {
            initializer { HistoryViewModel(repositories.workouts, repositories.settings) }
        }
    }
}
