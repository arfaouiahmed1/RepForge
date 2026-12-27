package com.repforge.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.repforge.core.database.UserDatabase
import com.repforge.core.database.createUserDatabase
import com.repforge.core.model.AppIcon
import com.repforge.core.model.BackgroundChoice
import com.repforge.core.model.ColorChoice
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Food
import com.repforge.core.model.FoodSource
import com.repforge.core.model.FoodTarget
import com.repforge.core.model.LiveSession
import com.repforge.core.model.Look
import com.repforge.core.model.Meal
import com.repforge.core.model.Muscle
import com.repforge.core.model.Nutrients
import com.repforge.core.model.SetType
import com.repforge.core.model.Settings
import com.repforge.core.model.SuggestedSet
import com.repforge.core.model.TypeWidth
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.WorkoutSet
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class BackupRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = TestClock()
    private val today = LocalDate.now(clock)
    private lateinit var database: UserDatabase

    @Before
    fun open() {
        database = createUserDatabase(RuntimeEnvironment.getApplication(), SeedCallback(clock), "test.db")
    }

    @After
    fun close() {
        database.close()
    }

    private fun TestScope.repositories(): Repositories {
        val file = File(folder.root, "settings.preferences_pb")
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        val settings = DataStoreSettingsRepository(store)
        return Repositories(
            exercises = OfflineExerciseRepository(database, clock),
            gym = OfflineGymRepository(database, clock),
            plan = OfflinePlanRepository(database, clock),
            workouts = OfflineWorkoutRepository(database, clock),
            liveSession = OfflineLiveSessionRepository(database),
            bodyWeight = OfflineBodyWeightRepository(database, clock),
            settings = settings,
            foodDiary = OfflineFoodDiaryRepository(database, clock),
            backup = OfflineBackupRepository(database, settings, clock),
        )
    }

    private suspend fun Repositories.fill(exerciseName: String = "Zercher squat", note: String = "") {
        val own = Exercise(
            id = "own",
            name = exerciseName,
            kind = EquipmentKind.Barbell,
            muscle = Muscle.Quads,
            helpers = setOf(Muscle.Glutes),
            restSeconds = 120,
            cues = emptyList(),
            isOwn = true,
        )
        exercises.save(own)
        val push = plan.days.first().first()
        plan.save(push.id, push.exercises.first().copy(id = "planned", exercise = own, minRestSeconds = 60))
        bodyWeight.log(Weight.kg(80.0))
        val workout = workouts.start(plan.days.first().first())
        val lift = workout.lifts.last()
        val suggested = SuggestedSet(Weight.kg(60.0), 6)
        workouts.saveSet(
            lift.id,
            WorkoutSet("a", SetType.Working, Weight(62_500), 5, 2, clock.instant(), clock.instant(), suggested),
        )
        workouts.saveSet(lift.id, WorkoutSet("b", SetType.Drop, Weight.kg(40.0), 8, null, clock.instant()))
        workouts.setLiftNote(lift.id, note)
        workouts.finish(workout.id, "good", WorkoutCondition.Deload)
        exercises.delete("own")
        val food = Food("own", FoodSource.Custom, "Skyr", null, Nutrients(64.0, 11.0, null, null), 150)
        foodDiary.saveOwnFood(food)
        foodDiary.log(today, Meal.Lunch, food, 150)
        foodDiary.setTarget(FoodTarget(today, 2200, 140, null, null, bandPercent = 10))
        foodDiary.setComplete(today, true)
        settings.update { it.copy(onboarded = true, unit = WeightUnit.Pounds) }
    }

    private suspend fun Repositories.contents(): List<Any?> = listOf(
        exercises.exercises.first(),
        gym.gym.first(),
        plan.days.first(),
        workouts.active.first(),
        workouts.history.first(),
        bodyWeight.entries.first(),
        foodDiary.entries(today, today).first(),
        foodDiary.ownFoods.first(),
        foodDiary.targets.first(),
        foodDiary.completeDays.first(),
        settings.settings.first(),
    )

    private suspend fun Repositories.exported(): String =
        ByteArrayOutputStream().also { backup.export(it) }.toString(Charsets.UTF_8.name())

    private suspend fun Repositories.restore(text: String) = backup.restore(text.byteInputStream())

    @Test
    fun restoringAnExportBringsEverythingBack() = runTest {
        val app = repositories()
        app.fill()
        val contents = app.contents()
        val file = app.exported()
        app.backup.deleteEverything()

        val result = app.restore(file)

        assertEquals(RestoreResult.Restored(workouts = 1), result)
        assertEquals(contents, app.contents())
        assertEquals(file, app.exported())
    }

    @Test
    fun deleteEverythingLeavesAFirstStart() = runTest {
        val app = repositories()
        app.fill()

        app.liveSession.update { LiveSession("gone") }

        app.backup.deleteEverything()

        assertEquals(STARTER_LIFTS + CATALOGUE.size, app.exercises.exercises.first().size)
        assertEquals(listOf(5, 3, 2), app.plan.days.first().map { it.exercises.size })
        assertEquals(25, app.gym.gym.first().dumbbells.size)
        assertEquals(emptyList<Any>(), app.workouts.history.first())
        assertEquals(emptyList<Any>(), app.bodyWeight.entries.first())
        assertEquals(emptyList<Any>(), app.foodDiary.ownFoods.first())
        assertEquals(emptyList<Any>(), app.foodDiary.targets.first())
        assertEquals(emptySet<Any>(), app.foodDiary.completeDays.first())
        val reopened = OfflineLiveSessionRepository(database).also { it.load() }
        assertNull(reopened.session.value)
        assertEquals(Settings(), app.settings.settings.first())
    }

    @Test
    fun badFilesChangeNothing() = runTest {
        val app = repositories()
        app.fill()
        val file = app.exported()
        app.bodyWeight.log(Weight.kg(90.0))
        val before = app.exported()
        val bad = listOf(
            "",
            file.dropLast(20),
            file.replace("repforge-backup", "other-backup"),
            file.replace("\"exerciseId\":\"bench\"", "\"exerciseId\":\"gone\""),
            file.replace("\"reps\":5", "\"reps\":-5"),
            file.replace("\"type\":\"Drop\"", "\"type\":\"Sideways\""),
            file.replace("\"condition\":\"Deload\"", "\"condition\":\"Bored\""),
            file.replace("\"suggestedReps\":6,", ""),
            file.replace("\"suggestedGrams\":60000", "\"suggestedGrams\":-1"),
            file.replace("\"id\":\"b\"", "\"id\":\"a\""),
        )

        bad.forEach { text ->
            assertEquals(RestoreResult.Unreadable, app.restore(text))
        }

        assertEquals(before, app.exported())
    }

    @Test
    fun newerVersionIsRefused() = runTest {
        val app = repositories()
        val before = app.exported()

        val result = app.restore(before.replace("\"version\":3", "\"version\":4"))

        assertEquals(RestoreResult.TooNew, result)
        assertEquals(before, app.exported())
    }

    @Test
    fun backupFromBeforeTheNewFieldsRestores() = runTest {
        val app = repositories()
        app.fill()
        val current = app.exported()
        val old = current
            .replace("\"version\":3", "\"version\":1")
            .replace(Regex("\"foodDays\":\\[.*?],"), "")
            .replace(Regex("\"(condition|suggestedGrams|suggestedReps)\":[^,]*,"), "")
            .replace(Regex("\"(targetRepsLeftMax|restMinSeconds|bandPercent)\":[^,]*,"), "")
            .replace(Regex("(\"repsLeft\":[^,]*),\"startedAt\":[^,]*"), "$1")
        val newer = listOf("suggested", "condition", "foodDays", "LeftMax", "restMin", "bandPercent")
        assertFalse(newer.any { it in old })

        val result = app.restore(old)

        assertEquals(RestoreResult.Restored(workouts = 1), result)
        val workout = app.workouts.history.first().single()
        assertNull(workout.condition)
        val sets = workout.lifts.last().sets
        assertEquals(listOf(5, 8), sets.map { it.reps })
        assertEquals(listOf(null, null), sets.map { it.startedAt })
        assertEquals(emptySet<Any>(), app.foodDiary.completeDays.first())
    }

    @Test
    fun csvQuotesTextAndDisarmsFormulas() = runTest {
        val app = repositories()
        app.fill(exerciseName = "=SUM(A1)", note = "slow, \"paused\"")

        val csv = ByteArrayOutputStream().also { app.backup.exportCsv(it) }.toString(Charsets.UTF_8.name())

        assertEquals(
            "date,workout,exercise,set,type,weight_kg,reps,reps_left,note\r\n" +
                "2026-01-05,Push,'=SUM(A1),1,Working,62.5,5,2,\"slow, \"\"paused\"\"\"\r\n" +
                "2026-01-05,Push,'=SUM(A1),2,Drop,40,8,,\"slow, \"\"paused\"\"\"\r\n",
            csv,
        )
    }

    @Test
    fun backupCarriesTheLook() = runTest {
        val app = repositories()
        val look = Look(
            colors = ColorChoice.Ember,
            background = BackgroundChoice.Plates,
            typeWidth = TypeWidth.Wide,
            icon = AppIcon.Orange,
        )
        app.settings.update { it.copy(look = look) }
        val file = app.exported()
        app.backup.deleteEverything()

        val result = app.restore(file)

        assertEquals(RestoreResult.Restored(workouts = 0), result)
        assertEquals(look, app.settings.settings.first().look)
    }

    @Test
    fun oldBackupWithoutLookRestoresWithDefaultLook() = runTest {
        val app = repositories()
        app.fill()
        val lookJson = "\"look\":{\"colors\":\"Forge\",\"background\":\"Dots\"," +
            "\"typeWidth\":\"Normal\",\"icon\":\"Forest\"},"
        val withoutLook = app.exported().replace(lookJson, "")
        assertFalse(withoutLook.contains("\"look\":"))
        app.settings.update {
            it.copy(
                look = Look(
                    colors = ColorChoice.Cobalt,
                    background = BackgroundChoice.Knurl,
                    typeWidth = TypeWidth.Narrow,
                    icon = AppIcon.Black,
                ),
            )
        }

        val result = app.restore(withoutLook)

        assertEquals(RestoreResult.Restored(workouts = 1), result)
        assertEquals(Look(), app.settings.settings.first().look)
        assertEquals(WeightUnit.Pounds, app.settings.settings.first().unit)
    }

    @Test
    fun unknownLookValueInBackupChangesNothing() = runTest {
        val app = repositories()
        app.settings.update {
            it.copy(
                look = Look(
                    colors = ColorChoice.Ember,
                    background = BackgroundChoice.Lines,
                    typeWidth = TypeWidth.Wide,
                    icon = AppIcon.Lime,
                ),
            )
        }
        val file = app.exported()
        val current = Look(
            colors = ColorChoice.Cobalt,
            background = BackgroundChoice.Knurl,
            typeWidth = TypeWidth.Narrow,
            icon = AppIcon.Black,
        )
        app.settings.update { it.copy(look = current) }
        val before = app.exported()
        val bad = listOf(
            file.replace("\"colors\":\"Ember\"", "\"colors\":\"Neon\""),
            file.replace("\"background\":\"Lines\"", "\"background\":\"Stripes\""),
            file.replace("\"typeWidth\":\"Wide\"", "\"typeWidth\":\"Ultra\""),
            file.replace("\"icon\":\"Lime\"", "\"icon\":\"Gold\""),
        )

        bad.forEach { text ->
            assertEquals(RestoreResult.Unreadable, app.restore(text))
        }

        assertEquals(before, app.exported())
        assertEquals(current, app.settings.settings.first().look)
    }
}
