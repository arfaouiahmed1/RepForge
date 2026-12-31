package com.repforge.feature.setup

import com.repforge.core.data.BodyWeightRepository
import com.repforge.core.data.ExerciseRepository
import com.repforge.core.data.GymRepository
import com.repforge.core.data.PlanRepository
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Goal
import com.repforge.core.model.Gym
import com.repforge.core.model.Muscle
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.WorkoutSet
import java.time.DayOfWeek
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GymViewModelTest {
    private val catalog = listOf(
        lift("bench", "Bench press", EquipmentKind.Barbell, Muscle.Chest),
        lift("ohp", "Overhead press", EquipmentKind.Barbell, Muscle.Shoulders),
        lift("incline", "Incline dumbbell press", EquipmentKind.Dumbbell, Muscle.UpperChest),
        lift("db-bench", "Dumbbell bench press", EquipmentKind.Dumbbell, Muscle.Chest),
        lift("db-press", "Dumbbell shoulder press", EquipmentKind.Dumbbell, Muscle.Shoulders),
        lift("db-row", "One-arm dumbbell row", EquipmentKind.Dumbbell, Muscle.Lats),
        lift("db-raise", "Lateral raise", EquipmentKind.Dumbbell, Muscle.SideDelts),
        lift("db-extension", "Overhead triceps extension", EquipmentKind.Dumbbell, Muscle.Triceps),
        lift("curl", "Dumbbell curl", EquipmentKind.Dumbbell, Muscle.Biceps),
        lift("goblet-squat", "Goblet squat", EquipmentKind.Dumbbell, Muscle.Quads),
        lift("db-rdl", "Dumbbell Romanian deadlift", EquipmentKind.Dumbbell, Muscle.Hamstrings),
        lift("db-lunge", "Dumbbell lunge", EquipmentKind.Dumbbell, Muscle.Quads),
        lift("pullup", "Pull-up", EquipmentKind.BodyWeight, Muscle.Lats),
        lift("glute-bridge", "Glute bridge", EquipmentKind.BodyWeight, Muscle.Glutes),
        lift("squat", "Back squat", EquipmentKind.Barbell, Muscle.Quads),
        lift("dead", "Deadlift", EquipmentKind.Barbell, Muscle.Back),
        lift("bb-row", "Barbell row", EquipmentKind.Barbell, Muscle.Back),
        lift("push", "Triceps pushdown", EquipmentKind.Stack, Muscle.Triceps),
        lift("raise", "Cable lateral raise", EquipmentKind.Stack, Muscle.SideDelts),
        lift("legcurl", "Leg curl", EquipmentKind.Stack, Muscle.Hamstrings),
    )

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun `first-run wizard steps forward and back while keeping edits and applies matched plan`() = runTest {
        val gyms = FakeGymRepository(GymPreset.Kilograms.gym())
        val settings = FakeSettingsRepository(Settings(onboarded = false))
        val bodyWeights = FakeBodyWeightRepository()
        val plan = FakePlanRepository(listOf(PlanDay("seed", "Old Seed", DayOfWeek.MONDAY, emptyList())))
        val exercises = FakeExerciseRepository(catalog)
        val workouts = FakeWorkoutRepository()

        val model = GymViewModel(gyms, settings, bodyWeights, plan, exercises, workouts)
        val initial = checkNotNull(model.state.value)
        assertTrue(initial.isFirstRun)
        assertEquals(SetupStep.Goal, initial.step)

        model.setUnit(WeightUnit.Pounds)
        model.setGoal(Goal.Muscle)
        model.setDaysPerWeek(4)
        model.nextStep(from = SetupStep.Goal)
        model.nextStep(from = SetupStep.Goal)
        assertEquals(SetupStep.Gym, checkNotNull(model.state.value).step)

        model.setProfile(GymProfile.DumbbellsOnly)
        model.setBodyWeight("180")
        model.nextStep(from = SetupStep.Gym)
        assertEquals(SetupStep.Plan, checkNotNull(model.state.value).step)

        assertTrue(model.previousStep())
        assertEquals(SetupStep.Gym, checkNotNull(model.state.value).step)
        assertEquals("180", checkNotNull(model.state.value).bodyWeight)
        assertEquals(GymProfile.DumbbellsOnly, checkNotNull(model.state.value).profile)

        model.nextStep(from = SetupStep.Gym)
        var saved = false
        model.save { saved = true }

        assertTrue(saved)
        assertTrue(settings.settings.value.onboarded)
        assertEquals(WeightUnit.Pounds, settings.settings.value.unit)
        assertEquals(Goal.Muscle, settings.settings.value.goal)
        assertEquals(4, settings.settings.value.daysPerWeek)
        assertEquals(1, bodyWeights.logged.size)
        assertEquals(4, plan.days.value.size)
        val kinds = plan.days.value.flatMap { it.exercises }.map { it.exercise.kind }.toSet()
        assertFalse(EquipmentKind.Barbell in kinds)
        assertFalse(EquipmentKind.Stack in kinds)
        assertTrue(EquipmentKind.Dumbbell in kinds)
    }

    @Test
    fun `editing gym after onboarding preserves existing user plan`() = runTest {
        val existingDay = PlanDay("custom", "My Split", DayOfWeek.TUESDAY, emptyList())
        val gyms = FakeGymRepository(GymPreset.Kilograms.gym())
        val settings = FakeSettingsRepository(Settings(onboarded = true, daysPerWeek = 4))
        val bodyWeights = FakeBodyWeightRepository()
        val plan = FakePlanRepository(listOf(existingDay))
        val exercises = FakeExerciseRepository(catalog)
        val workouts = FakeWorkoutRepository()

        val model = GymViewModel(gyms, settings, bodyWeights, plan, exercises, workouts)
        val state = checkNotNull(model.state.value)
        assertFalse(state.isFirstRun)
        assertFalse(model.previousStep())

        model.setProfile(GymProfile.HomeBarbell)
        model.save {}

        assertEquals(listOf(existingDay), plan.days.value)
        assertTrue(gyms.gym.value.dumbbells.isEmpty())
    }

    @Test
    fun `first-run save does not overwrite existing plan if logged workouts already exist`() = runTest {
        val existingDay = PlanDay("existing", "Imported Plan", DayOfWeek.WEDNESDAY, emptyList())
        val gyms = FakeGymRepository(GymPreset.Kilograms.gym())
        val settings = FakeSettingsRepository(Settings(onboarded = false))
        val bodyWeights = FakeBodyWeightRepository()
        val plan = FakePlanRepository(listOf(existingDay))
        val exercises = FakeExerciseRepository(catalog)
        val workouts = FakeWorkoutRepository()
        workouts.history.value = listOf(
            Workout("w1", "Push", null, Instant.EPOCH, Instant.EPOCH, null, "", emptyList()),
        )

        val model = GymViewModel(gyms, settings, bodyWeights, plan, exercises, workouts)
        model.setDaysPerWeek(5)
        assertTrue(checkNotNull(model.state.value).keepsPlan)
        assertTrue(checkNotNull(model.state.value).starterPlan.isEmpty())
        model.save {}

        assertEquals(listOf(existingDay), plan.days.value)
        assertTrue(settings.settings.value.onboarded)
    }

    @Test
    fun `choosing the same equipment setup again keeps its fine-tuning`() = runTest {
        val model = GymViewModel(
            FakeGymRepository(GymPreset.Kilograms.gym()),
            FakeSettingsRepository(Settings(onboarded = false)),
            FakeBodyWeightRepository(),
            FakePlanRepository(emptyList()),
            FakeExerciseRepository(catalog),
            FakeWorkoutRepository(),
        )
        model.setHeaviestDumbbell(Weight.kg(20.0))

        model.setProfile(GymProfile.Commercial)

        assertEquals(Weight.kg(20.0), checkNotNull(model.state.value).gym.dumbbells.max())
    }

    @Test
    fun `quick start marks onboarded without overwriting seeded plan`() = runTest {
        val settings = FakeSettingsRepository(Settings(onboarded = false))
        val model = WelcomeViewModel(settings)
        var started = false

        model.quickStart { started = true }

        assertTrue(started)
        assertTrue(settings.settings.value.onboarded)
    }

    private fun lift(id: String, name: String, kind: EquipmentKind, muscle: Muscle) = Exercise(
        id = id,
        name = name,
        kind = kind,
        muscle = muscle,
        helpers = emptySet(),
        restSeconds = 90,
        cues = emptyList(),
    )
}

private class FakeGymRepository(initial: Gym) : GymRepository {
    override val gym = MutableStateFlow(initial)

    override suspend fun save(gym: Gym) {
        this.gym.value = gym
    }
}

private class FakeSettingsRepository(initial: Settings) : SettingsRepository {
    override val settings = MutableStateFlow(initial)

    override suspend fun update(transform: (Settings) -> Settings) {
        settings.update(transform)
    }
}

private class FakeBodyWeightRepository : BodyWeightRepository {
    override val entries = MutableStateFlow<List<BodyWeightEntry>>(emptyList())
    val logged = mutableListOf<Weight>()

    override suspend fun log(weight: Weight) {
        logged += weight
    }

    override suspend fun remove(entryId: String) = Unit

    override suspend fun restore(entry: BodyWeightEntry) = Unit
}

private class FakeExerciseRepository(initial: List<Exercise>) : ExerciseRepository {
    override val exercises = MutableStateFlow(initial)

    override suspend fun save(exercise: Exercise) = Unit

    override suspend fun delete(exerciseId: String) = Unit
}

private class FakePlanRepository(initial: List<PlanDay>) : PlanRepository {
    override val days = MutableStateFlow(initial)
    private var nextId = 1

    override suspend fun save(dayId: String, exercise: PlannedExercise) {
        days.update { list ->
            list.map { day -> if (day.id == dayId) day.copy(exercises = day.exercises + exercise) else day }
        }
    }

    override suspend fun remove(plannedExerciseId: String) = Unit

    override suspend fun reorder(dayId: String, plannedExerciseIds: List<String>) = Unit

    override suspend fun addDay(name: String, weekday: DayOfWeek?): String {
        val id = "day-${nextId++}"
        days.update { it + PlanDay(id, name, weekday, emptyList()) }
        return id
    }

    override suspend fun updateDay(dayId: String, name: String, weekday: DayOfWeek?) = Unit

    override suspend fun removeDay(dayId: String) {
        days.update { list -> list.filterNot { it.id == dayId } }
    }
}

private class FakeWorkoutRepository : WorkoutRepository {
    override val active = MutableStateFlow<Workout?>(null)
    override val history = MutableStateFlow<List<Workout>>(emptyList())

    override suspend fun start(day: PlanDay): Workout = error("unused")

    override suspend fun startUnplanned(name: String): Workout = error("unused")

    override suspend fun addLift(workoutId: String, lift: PlannedExercise): String = error("unused")

    override suspend fun addPlannedSet(liftId: String) = error("unused")

    override suspend fun setGoal(liftId: String, reps: IntRange, repsLeft: IntRange) = error("unused")

    override suspend fun saveSet(liftId: String, set: WorkoutSet) = error("unused")

    override suspend fun removeSet(setId: String) = error("unused")

    override suspend fun setLiftNote(liftId: String, note: String) = error("unused")

    override suspend fun swapExercise(liftId: String, exercise: Exercise) = error("unused")

    override suspend fun finish(workoutId: String, note: String, condition: WorkoutCondition?) = error("unused")

    override suspend fun discard(workoutId: String) = error("unused")

    override suspend fun import(workout: Workout) = error("unused")

    override suspend fun delete(workoutId: String) = error("unused")
}
