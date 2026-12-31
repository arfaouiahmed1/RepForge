package com.repforge.feature.settings

import com.repforge.core.data.RestoreResult
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Goal
import com.repforge.core.model.Muscle
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.sound.GymSound
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val settings = FakeSettings()
    private val gym = FakeGym()
    private val workouts = FakeWorkouts()
    private val backup = FakeBackup()
    private val products = FakeProductLookup()
    private val feedback = FakeFeedback()
    private val health = FakeHealthLink()
    private val exercises = FakeExercises()

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun TestScope.viewModel(healthLink: FakeHealthLink = health): SettingsViewModel =
        SettingsViewModel(settings, gym, workouts, backup, products, feedback, healthLink, exercises).also { model ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.state.collect() }
        }

    private fun SettingsViewModel.current(): SettingsUiState = checkNotNull(state.value)

    private suspend fun SettingsViewModel.awaitIdle(): SettingsUiState = state.filterNotNull().first { !it.isBusy }

    @Test
    fun `state reflects settings, gym and finished workout count`() = runTest {
        workouts.history.value = listOf(finishedWorkout("a"), finishedWorkout("b"))

        val ui = viewModel().current()

        assertEquals(Settings(), ui.settings)
        assertEquals(GYM, ui.gym)
        assertEquals(2, ui.finishedWorkouts)
        assertFalse(ui.isBusy)
        assertNull(ui.message)
    }

    @Test
    fun `update changes the chosen setting and keeps the rest`() = runTest {
        val model = viewModel()

        model.update {
            it.copy(
                unit = WeightUnit.Pounds,
                metalSounds = false,
                goal = Goal.Fitness,
                daysPerWeek = 5,
            )
        }

        assertEquals(
            Settings(unit = WeightUnit.Pounds, metalSounds = false, goal = Goal.Fitness, daysPerWeek = 5),
            model.current().settings,
        )
    }

    @Test
    fun `health permissions are exposed only when Health Connect is available`() = runTest {
        assertEquals(health.permissions, viewModel(FakeHealthLink(isAvailable = true)).healthPermissions)
        assertNull(viewModel(FakeHealthLink(isAvailable = false)).healthPermissions)
    }

    @Test
    fun `turning health sharing on asks for permission when not yet allowed`() = runTest {
        health.allowed = false
        val model = viewModel()
        var asked = 0

        model.shareWithHealth(isOn = true, onAsk = { asked++ })

        assertEquals(1, asked)
        assertFalse(model.current().settings.healthConnect)
    }

    @Test
    fun `turning health sharing on works directly when allowed, and turning off never asks`() = runTest {
        health.allowed = true
        val model = viewModel()
        var asked = 0

        model.shareWithHealth(isOn = true, onAsk = { asked++ })
        assertEquals(0, asked)
        assertTrue(model.current().settings.healthConnect)

        health.allowed = false
        model.shareWithHealth(isOn = false, onAsk = { asked++ })
        assertEquals(0, asked)
        assertFalse(model.current().settings.healthConnect)
    }

    @Test
    fun `health permission answer turns sharing on only when every permission is granted`() = runTest {
        val model = viewModel()

        model.healthAnswered(setOf("write_exercise"))
        assertFalse(model.current().settings.healthConnect)

        model.healthAnswered(setOf("write_exercise", "write_weight"))
        assertTrue(model.current().settings.healthConnect)

        model.healthAnswered(emptySet())
        assertFalse(model.current().settings.healthConnect)
    }

    @Test
    fun `playing the rest alert follows the vibration setting`() = runTest {
        val model = viewModel()

        model.playRestOver()
        model.update { it.copy(vibration = false) }
        model.playRestOver()

        assertEquals(
            listOf(
                Played(GymSound.RestOver, audible = true, vibrate = true),
                Played(GymSound.RestOver, audible = true, vibrate = false),
            ),
            feedback.played,
        )
    }

    @Test
    fun `export writes the backup and shows a saved message until cleared`() = runTest {
        val model = viewModel()
        val output = ByteArrayOutputStream()

        model.export { output }

        assertEquals(SettingsMessage.Saved, model.awaitIdle().message)
        assertEquals(backup.exportContent, output.toString(Charsets.UTF_8.name()))
        assertEquals(1, backup.exportCount)

        model.messageShown()
        assertNull(model.current().message)
    }

    @Test
    fun `csv export writes rows and reports failure when file cannot be written`() = runTest {
        val model = viewModel()
        val output = ByteArrayOutputStream()

        model.exportCsv { output }

        assertEquals(SettingsMessage.Saved, model.awaitIdle().message)
        assertEquals(backup.csvContent, output.toString(Charsets.UTF_8.name()))
        assertEquals(1, backup.csvCount)

        model.exportCsv { null }
        assertEquals(SettingsMessage.SaveFailed, model.awaitIdle().message)

        model.messageShown()
        backup.exportError = IOException("disk full")
        model.export { ByteArrayOutputStream() }
        assertEquals(SettingsMessage.SaveFailed, model.awaitIdle().message)
    }

    @Test
    fun `restore maps each backup result and IO errors to the right message`() = runTest {
        val model = viewModel()

        backup.restoreResult = RestoreResult.Restored(workouts = 3)
        model.restore { "backup-json".byteInputStream() }
        assertEquals(SettingsMessage.Restored(3), model.awaitIdle().message)
        assertEquals("backup-json", backup.restoredContent)

        backup.restoreResult = RestoreResult.TooNew
        model.restore { "newer".byteInputStream() }
        assertEquals(SettingsMessage.BackupTooNew, model.awaitIdle().message)

        backup.restoreResult = RestoreResult.Unreadable
        model.restore { "broken".byteInputStream() }
        assertEquals(SettingsMessage.NotABackup, model.awaitIdle().message)

        model.messageShown()
        model.restore { null }
        assertEquals(SettingsMessage.NotABackup, model.awaitIdle().message)

        model.messageShown()
        model.restore { throw IOException("unreadable") }
        assertEquals(SettingsMessage.NotABackup, model.awaitIdle().message)
    }

    @Test
    fun `delete clears cached products and data once even while busy`() = runTest {
        backup.gate = CompletableDeferred()
        val model = viewModel()
        var callbacks = 0

        model.deleteEverything { callbacks++ }
        model.deleteEverything { callbacks++ }
        model.export { ByteArrayOutputStream() }

        assertTrue(model.current().isBusy)
        assertEquals(0, callbacks)

        backup.gate?.complete(Unit)

        assertFalse(model.current().isBusy)
        assertEquals(1, products.cleared)
        assertEquals(1, backup.deleted)
        assertEquals(0, backup.exportCount)
        assertEquals(1, callbacks)
    }

    @Test
    fun `csv import honours current unit, saves unmatched exercises visibly and skips duplicates`() = runTest {
        val bench = Exercise(
            id = "bench",
            name = "Bench press",
            kind = EquipmentKind.Barbell,
            muscle = Muscle.Chest,
            helpers = setOf(Muscle.Triceps),
            restSeconds = 150,
            cues = emptyList(),
        )
        exercises.exercises.value = listOf(bench)
        settings.settings.value = Settings(unit = WeightUnit.Pounds)
        val csv = """
            Date,Workout Name,Duration,Exercise Name,Set Order,Weight,Reps,Distance,Seconds,Notes,Workout Notes,RPE
            2026-12-20 10:00:00,Push,45m,Bench Press (Barbell),1,225,5,0,0,,,8
            2026-12-20 10:05:00,Push,45m,Bench Press (Dumbbell),1,70,10,0,0,,,8
        """.trimIndent()
        val model = viewModel()

        model.importCsv { csv.byteInputStream() }
        assertEquals(SettingsMessage.CsvImported(workouts = 1, skippedRows = 0), model.awaitIdle().message)
        val imported = workouts.imported.single()
        assertEquals("bench", imported.lifts[0].exercise.id)
        assertEquals(Weight.of(225.0, WeightUnit.Pounds), imported.lifts[0].sets.single().weight)
        assertEquals(EquipmentKind.Dumbbell, imported.lifts[1].exercise.kind)
        assertEquals(Weight.of(70.0, WeightUnit.Pounds), imported.lifts[1].sets.single().weight)
        assertEquals(1, exercises.saved.size)
        assertEquals("Bench Press (Dumbbell)", exercises.saved.single().name)
        assertTrue(exercises.saved.single().isOwn)

        model.messageShown()
        model.importCsv { csv.byteInputStream() }
        assertEquals(SettingsMessage.CsvImported(workouts = 0, skippedRows = 0), model.awaitIdle().message)
        assertEquals(1, workouts.imported.size)
        assertEquals(1, exercises.saved.size)
    }

    @Test
    fun `csv import reports unreadable or unknown files as not a csv`() = runTest {
        val model = viewModel()

        model.importCsv { "col1,col2\n1,2".byteInputStream() }
        assertEquals(SettingsMessage.NotACsv, model.awaitIdle().message)

        model.messageShown()
        model.importCsv { null }
        assertEquals(SettingsMessage.NotACsv, model.awaitIdle().message)

        model.messageShown()
        model.importCsv { throw IOException("unreadable") }
        assertEquals(SettingsMessage.NotACsv, model.awaitIdle().message)
    }
}
