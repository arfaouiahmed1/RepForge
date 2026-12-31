package com.repforge.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.BackupRepository
import com.repforge.core.data.ExerciseRepository
import com.repforge.core.data.GymRepository
import com.repforge.core.data.Repositories
import com.repforge.core.data.RestoreResult
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.food.ProductLookup
import com.repforge.core.health.HealthLink
import com.repforge.core.model.Gym
import com.repforge.core.model.Settings
import com.repforge.core.sound.GymFeedback
import com.repforge.core.sound.GymSound
import com.repforge.core.training.parseWorkoutCsv
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val settings: Settings,
    val gym: Gym,
    val finishedWorkouts: Int,
    /** A backup, restore or delete is running. */
    val isBusy: Boolean,
    val message: SettingsMessage?,
)

sealed interface SettingsMessage {
    data object Saved : SettingsMessage

    data object SaveFailed : SettingsMessage

    data class Restored(val workouts: Int) : SettingsMessage

    data object NotABackup : SettingsMessage

    data object BackupTooNew : SettingsMessage

    data class CsvImported(val workouts: Int, val skippedRows: Int) : SettingsMessage

    data object NotACsv : SettingsMessage
}

class SettingsViewModel(
    private val settings: SettingsRepository,
    gyms: GymRepository,
    private val workouts: WorkoutRepository,
    private val backup: BackupRepository,
    private val products: ProductLookup,
    private val feedback: GymFeedback,
    private val health: HealthLink,
    private val exercises: ExerciseRepository? = null,
) : ViewModel() {
    /** Null when this phone has no Health Connect. */
    val healthPermissions: Set<String>? = health.permissions.takeIf { health.isAvailable }

    private val isBusy = MutableStateFlow(false)
    private val message = MutableStateFlow<SettingsMessage?>(null)

    /** Null while loading. */
    val state: StateFlow<SettingsUiState?> = combine(
        settings.settings,
        gyms.gym,
        workouts.history,
        isBusy,
        message,
    ) { current, gym, history, busy, shownMessage ->
        SettingsUiState(current, gym, history.size, busy, shownMessage)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun update(transform: (Settings) -> Settings) {
        viewModelScope.launch { settings.update(transform) }
    }

    /** Turns sharing on if access was already given. Otherwise calls [onAsk], and [healthAnswered] follows. */
    fun shareWithHealth(isOn: Boolean, onAsk: () -> Unit) {
        viewModelScope.launch {
            if (isOn && !health.isAllowed()) onAsk() else settings.update { it.copy(healthConnect = isOn) }
        }
    }

    fun healthAnswered(granted: Set<String>) {
        update { it.copy(healthConnect = granted.containsAll(health.permissions)) }
    }

    fun playRestOver() {
        feedback.play(GymSound.RestOver, audible = true, vibrate = state.value?.settings?.vibration == true)
    }

    /** [open] returns null when the chosen file cannot be written. */
    fun export(open: () -> OutputStream?) = save(open, backup::export)

    fun exportCsv(open: () -> OutputStream?) = save(open, backup::exportCsv)

    fun restore(open: () -> InputStream?) = whileBusy {
        val result = withContext(Dispatchers.IO) {
            try {
                open()?.use { backup.restore(it) }
            } catch (_: IOException) {
                null
            }
        }
        message.value = when (result) {
            is RestoreResult.Restored -> SettingsMessage.Restored(result.workouts)
            RestoreResult.TooNew -> SettingsMessage.BackupTooNew
            RestoreResult.Unreadable, null -> SettingsMessage.NotABackup
        }
    }

    fun importCsv(open: () -> InputStream?) = whileBusy {
        val text = withContext(Dispatchers.IO) {
            try {
                open()?.use { it.bufferedReader(Charsets.UTF_8).readText() }
            } catch (_: IOException) {
                null
            }
        }
        val parsed = if (text == null) {
            null
        } else {
            parseWorkoutCsv(text, defaultUnit = settings.settings.first().unit)
        }
        if (parsed == null) {
            message.value = SettingsMessage.NotACsv
            return@whileBusy
        }
        val known = exercises?.exercises?.first().orEmpty()
        val knownIds = known.map { it.id }.toSet()
        val existingIds = workouts.history.first().map { it.id }.toSet()
        val toImport = buildImportedWorkouts(parsed, known).filterNot { it.id in existingIds }
        if (exercises != null) {
            toImport
                .flatMap { it.lifts }
                .map { it.exercise }
                .distinctBy { it.id }
                .filter { it.isOwn && it.id !in knownIds }
                .forEach { exercises.save(it) }
        }
        toImport.forEach { workouts.import(it) }
        message.value = SettingsMessage.CsvImported(toImport.size, parsed.skippedRows.size)
    }

    fun deleteEverything(onDeleted: () -> Unit) = whileBusy {
        products.clear()
        backup.deleteEverything()
        onDeleted()
    }

    fun messageShown() {
        message.value = null
    }

    private fun save(open: () -> OutputStream?, write: suspend (OutputStream) -> Unit) = whileBusy {
        val isSaved = withContext(Dispatchers.IO) {
            try {
                open()?.use { write(it) } != null
            } catch (_: IOException) {
                false
            }
        }
        message.value = if (isSaved) SettingsMessage.Saved else SettingsMessage.SaveFailed
    }

    private fun whileBusy(block: suspend () -> Unit) {
        if (!isBusy.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                block()
            } finally {
                isBusy.value = false
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(
            repositories: Repositories,
            products: ProductLookup,
            feedback: GymFeedback,
            health: HealthLink,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SettingsViewModel(
                    repositories.settings,
                    repositories.gym,
                    repositories.workouts,
                    repositories.backup,
                    products,
                    feedback,
                    health,
                    repositories.exercises,
                )
            }
        }
    }
}
