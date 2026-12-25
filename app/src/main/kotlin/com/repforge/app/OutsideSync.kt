package com.repforge.app

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.repforge.core.data.Repositories
import com.repforge.core.health.HealthLink
import com.repforge.core.model.Workout
import com.repforge.core.training.daysDoneOn
import com.repforge.core.training.nextDay
import com.repforge.core.training.suggestNext
import com.repforge.core.watchlink.SetStart
import com.repforge.core.watchlink.WatchPlan
import com.repforge.core.watchlink.WatchPublisher
import com.repforge.core.watchlink.WorkoutInboxService
import com.repforge.feature.widget.TodayWidget
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Keeps the widget, the watch and Health Connect in step with the log while the process lives. */
internal class OutsideSync(
    private val context: Context,
    private val repositories: Repositories,
    private val watch: WatchPublisher,
    private val health: HealthLink,
) {
    fun start(scope: CoroutineScope) {
        scope.launch { WorkoutInboxService.collectWaiting(context) }
        scope.launch { updateWidget() }
        scope.launch { publishToWatch() }
        scope.launch { shareWithHealth() }
    }

    @OptIn(FlowPreview::class)
    private suspend fun updateWidget() {
        combine(repositories.plan.days, repositories.workouts.active, repositories.workouts.history, ::Triple)
            .debounce(SETTLE_MILLIS)
            .collect { TodayWidget().updateAll(context) }
    }

    @OptIn(FlowPreview::class)
    private suspend fun publishToWatch() {
        combine(
            repositories.plan.days,
            repositories.workouts.history,
            repositories.gym.gym,
            repositories.settings.settings,
        ) { days, history, gym, settings ->
            val today = LocalDate.now()
            val planned = days.flatMap { it.exercises }.distinctBy { it.exercise.id }
            val starts = planned.mapNotNull { plan ->
                val sessions = history.flatMap { it.lifts }.filter { it.exercise.id == plan.exercise.id }
                val next = suggestNext(
                    sessions = sessions,
                    reps = plan.reps,
                    targetRepsLeft = plan.targetRepsLeft,
                    plannedSets = plan.sets,
                    kind = plan.exercise.kind,
                    gym = gym,
                )
                next.weight?.let { plan.exercise.id to SetStart(it, next.reps) }
            }
            WatchPlan(
                days = days,
                nextDayId = nextDay(days, today, history.daysDoneOn(today, ZoneId.systemDefault()))?.id,
                starts = starts.toMap(),
                gym = gym,
                unit = settings.unit,
            )
        }.distinctUntilChanged().debounce(SETTLE_MILLIS).collect { watch.publish(it) }
    }

    /**
     * Writes what is new and removes what was deleted. The last days are written again on every start, in
     * case Health Connect was busy; the same workout twice only replaces itself.
     */
    private suspend fun shareWithHealth() {
        var known: Map<String, Workout>? = null
        combine(
            repositories.workouts.history,
            repositories.settings.settings.map { it.healthConnect }.distinctUntilChanged(),
            ::Pair,
        ).collect { (history, isOn) ->
            if (!isOn) {
                known = null
                return@collect
            }
            val since = Instant.now() - RewriteWindow
            val before = known ?: history.filter { it.startedAt < since }.associateBy { it.id }
            val current = history.associateBy { it.id }
            (current.values - before.values.toSet()).forEach { health.write(it) }
            (before.keys - current.keys).forEach { health.delete(it) }
            known = current
        }
    }

    private companion object {
        /** Several tables change at once; one update for all of them is enough. */
        const val SETTLE_MILLIS = 500L
        val RewriteWindow: Duration = Duration.ofDays(7)
    }
}
