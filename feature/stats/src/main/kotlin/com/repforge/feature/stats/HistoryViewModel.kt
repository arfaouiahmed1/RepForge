package com.repforge.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.Repositories
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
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
) {
    val months: ClosedRange<YearMonth> =
        (byDay.keys.minOrNull()?.let { YearMonth.from(it) } ?: YearMonth.from(today))..YearMonth.from(today)
}

class HistoryViewModel(
    private val workouts: WorkoutRepository,
    settings: SettingsRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    /** Null while loading. */
    val state: StateFlow<HistoryUiState?> = combine(workouts.history, settings.settings) { history, currentSettings ->
        val oldestFirst = history.sortedBy { it.startedAt }
        HistoryUiState(
            byDay = oldestFirst.groupBy { it.startedAt.atZone(clock.zone).toLocalDate() },
            names = oldestFirst.map { it.name }.distinct(),
            today = LocalDate.now(clock),
            unit = currentSettings.unit,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun delete(workout: Workout) {
        viewModelScope.launch { workouts.delete(workout.id) }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(repositories: Repositories): ViewModelProvider.Factory = viewModelFactory {
            initializer { HistoryViewModel(repositories.workouts, repositories.settings) }
        }
    }
}
