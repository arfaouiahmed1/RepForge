package com.repforge.core.data

import com.repforge.core.database.UserDatabase
import com.repforge.core.database.createUserDatabase
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.LoadType
import com.repforge.core.model.Muscle
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlatePair
import com.repforge.core.model.SetType
import com.repforge.core.model.SuggestedSet
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import java.time.DayOfWeek
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** The lifts of the starter plan; the rest of the list comes from [CATALOGUE]. */
internal const val STARTER_LIFTS = 10

@RunWith(RobolectricTestRunner::class)
class RepositoriesTest {
    private val clock = TestClock()
    private lateinit var database: UserDatabase

    private val exercises get() = OfflineExerciseRepository(database, clock)
    private val gym get() = OfflineGymRepository(database, clock)
    private val plan get() = OfflinePlanRepository(database, clock)
    private val workouts get() = OfflineWorkoutRepository(database, clock)
    private val bodyWeight get() = OfflineBodyWeightRepository(database, clock)

    @Before
    fun open() {
        database = createUserDatabase(RuntimeEnvironment.getApplication(), SeedCallback(clock), "test.db")
    }

    @After
    fun close() {
        database.close()
    }

    private fun reopen() {
        close()
        open()
    }

    private suspend fun day(name: String): PlanDay = plan.days.first().single { it.name == name }

    private fun set(id: String, reps: Int = 5) = WorkoutSet(
        id = id,
        type = SetType.Working,
        weight = Weight.kg(60.0),
        reps = reps,
        repsLeft = null,
        completedAt = clock.instant(),
    )

    private suspend fun activeWorkout(): Workout = checkNotNull(workouts.active.first())

    @Test
    fun seedIsComplete() = runTest {
        assertEquals(STARTER_LIFTS + CATALOGUE.size, exercises.exercises.first().size)
        val days = plan.days.first()
        assertEquals(listOf("Push", "Pull", "Legs"), days.map { it.name })
        assertEquals(listOf(DayOfWeek.FRIDAY, DayOfWeek.WEDNESDAY, DayOfWeek.MONDAY), days.map { it.weekday })
        assertEquals(listOf(5, 3, 2), days.map { it.exercises.size })
        assertEquals(listOf(4, 3, 3, 3, 3), days.first().exercises.map { it.sets })
        assertEquals(3, days.first().exercises.first().exercise.cues.size)

        val seeded = gym.gym.first()
        assertEquals(Weight.kg(20.0), seeded.bar)
        assertEquals(listOf(2, 2, 1, 1, 1, 1, 1), seeded.plates.map { it.pairs })
        assertEquals(25, seeded.dumbbells.size)
        assertEquals(Weight.kg(2.5), seeded.stackAddOn)

        assertEquals(emptyList<Workout>(), workouts.history.first())
        assertNull(workouts.active.first())
        assertTrue(bodyWeight.entries.first().isEmpty())
    }

    @Test
    fun catalogueLiftsKnowHowTheirWeightCounts() = runTest {
        val lifts = exercises.exercises.first().associateBy { it.id }

        assertTrue(lifts.getValue("goblet-squat").isOneDumbbell)
        assertEquals(LoadType.Single, lifts.getValue("push-up").loadType)
        assertEquals(LoadType.Added, lifts.getValue("chin-up").loadType)
        assertEquals(LoadType.Pair, lifts.getValue("db-bench").loadType)
    }

    @Test
    fun seedRunsOnlyOnce() = runTest {
        val before = plan.days.first()

        reopen()

        assertEquals(before, plan.days.first())
        assertEquals(STARTER_LIFTS + CATALOGUE.size, exercises.exercises.first().size)
    }

    @Test
    fun startingTwiceKeepsTheFirstWorkout() = runTest {
        bodyWeight.log(Weight.kg(80.0))

        val first = workouts.start(day("Push"))
        val second = workouts.start(day("Pull"))

        assertEquals(first.id, second.id)
        assertEquals(Weight.kg(80.0), second.bodyWeight)
    }

    @Test
    fun savedSetIsThereAfterReopening() = runTest {
        val lift = workouts.start(day("Push")).lifts.first()
        workouts.saveSet(lift.id, set("a"))

        reopen()

        assertEquals(listOf(set("a")), activeWorkout().lifts.first().sets)
    }

    @Test
    fun savingTheSameIdReplacesTheSet() = runTest {
        val lift = workouts.start(day("Push")).lifts.first()
        workouts.saveSet(lift.id, set("a"))
        workouts.saveSet(lift.id, set("b"))

        workouts.saveSet(lift.id, set("a", reps = 8))

        assertEquals(listOf(set("a", reps = 8), set("b")), activeWorkout().lifts.first().sets)
    }

    @Test
    fun removedSetsAndDiscardedWorkoutsDisappear() = runTest {
        val workout = workouts.start(day("Push"))
        val lift = workout.lifts.first()
        workouts.saveSet(lift.id, set("a"))

        workouts.removeSet("a")
        assertTrue(activeWorkout().lifts.first().sets.isEmpty())

        workouts.discard(workout.id)
        assertNull(workouts.active.first())
        assertTrue(workouts.history.first().isEmpty())
    }

    @Test
    fun aRemovedSetComesBackWhereItWas() = runTest {
        val lift = workouts.start(day("Push")).lifts.first()
        listOf("a", "b", "c").forEach { workouts.saveSet(lift.id, set(it)) }

        workouts.removeSet("b")
        workouts.saveSet(lift.id, set("b"))

        assertEquals(listOf("a", "b", "c"), activeWorkout().lifts.first().sets.map { it.id })
    }

    @Test
    fun aSetKeepsItsStartAndWhatWasSuggested() = runTest {
        val lift = workouts.start(day("Push")).lifts.first()
        val logged = set("a").copy(
            startedAt = clock.instant().minusSeconds(40),
            suggested = SuggestedSet(Weight.kg(57.5), 6),
        )

        workouts.saveSet(lift.id, logged)

        assertEquals(logged, activeWorkout().lifts.first().sets.single())
    }

    @Test
    fun setsOfAFinishedWorkoutCanBeCorrected() = runTest {
        val workout = workouts.start(day("Push"))
        val lift = workout.lifts.first()
        workouts.saveSet(lift.id, set("a"))
        workouts.saveSet(lift.id, set("b"))
        workouts.finish(workout.id, "", null)

        workouts.saveSet(lift.id, set("a", reps = 8))
        workouts.removeSet("b")

        assertEquals(listOf(8), workouts.history.first().single().lifts.first().sets.map { it.reps })
    }

    @Test
    fun aPastWorkoutWithoutSetsIsHiddenUntilTheSetIsBack() = runTest {
        val workout = workouts.start(day("Push"))
        val lift = workout.lifts.first()
        workouts.saveSet(lift.id, set("a"))
        workouts.finish(workout.id, "", null)

        workouts.removeSet("a")
        assertTrue(workouts.history.first().isEmpty())

        workouts.saveSet(lift.id, set("a"))
        assertEquals(listOf(workout.id), workouts.history.first().map { it.id })
    }

    @Test
    fun anExtraSetComesOnTopOfWhatIsDone() = runTest {
        val lift = workouts.start(day("Push")).lifts.first()
        assertEquals(4, lift.plannedSets)
        listOf("a", "b", "c", "d", "e").forEach { workouts.saveSet(lift.id, set(it)) }
        workouts.saveSet(lift.id, set("warm").copy(type = SetType.WarmUp))

        workouts.addPlannedSet(lift.id)

        assertEquals(6, activeWorkout().lifts.first().plannedSets)
    }

    @Test
    fun anUnplannedWorkoutGrowsLiftByLift() = runTest {
        val workout = workouts.startUnplanned("Open")
        assertEquals(emptyList<WorkoutLift>(), workout.lifts)
        assertNull(workout.planDayId)
        val planned = day("Legs").exercises

        val first = workouts.addLift(workout.id, planned.last())
        val second = workouts.addLift(workout.id, planned.first())

        assertEquals(listOf(first, second), activeWorkout().lifts.map { it.id })
        assertEquals(planned.last().exercise, activeWorkout().lifts.first().exercise)
        assertEquals(workout.id, workouts.start(day("Push")).id)
    }

    @Test
    fun aFinishedWorkoutGetsNoMoreLifts() = runTest {
        val workout = workouts.startUnplanned("Open")
        workouts.saveSet(workouts.addLift(workout.id, day("Push").exercises.first()), set("a"))
        workouts.finish(workout.id, "", WorkoutCondition.Illness)

        val failure = runCatching { workouts.addLift(workout.id, day("Legs").exercises.first()) }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(WorkoutCondition.Illness, workouts.history.first().single().condition)
    }

    @Test
    fun editingThePlanLeavesTheRunningWorkoutAlone() = runTest {
        val push = day("Push")
        val before = workouts.start(push)
        val planned = push.exercises.first()

        plan.save(push.id, planned.copy(sets = 9, reps = 1..2))
        plan.remove(push.exercises.last().id)

        assertEquals(before, activeWorkout())
        assertEquals(9, day("Push").exercises.first().sets)
        assertEquals(push.exercises.size - 1, day("Push").exercises.size)
    }

    @Test
    fun aGoalIsChangedForThisWorkoutOnly() = runTest {
        val push = day("Push")
        val planned = push.exercises.first()
        plan.save(push.id, planned.copy(targetRepsLeft = 0..1, minRestSeconds = 90))
        val lift = workouts.start(day("Push")).lifts.first()

        workouts.setGoal(lift.id, reps = 10..15, repsLeft = 2..3)

        assertEquals(0..1, lift.targetRepsLeft)
        assertEquals(90, lift.minRestSeconds)
        assertEquals(lift.copy(reps = 10..15, targetRepsLeft = 2..3), activeWorkout().lifts.first())
        assertEquals(planned.reps, day("Push").exercises.first().reps)
    }

    @Test
    fun reorderIgnoresIdsFromOtherDays() = runTest {
        val push = day("Push")
        val reversed = push.exercises.map { it.id }.reversed()

        plan.reorder(push.id, listOf(day("Pull").exercises.first().id) + reversed)

        assertEquals(reversed, day("Push").exercises.map { it.id })
        assertEquals(3, day("Pull").exercises.size)
    }

    @Test
    fun exerciseCanOnlyBeSwappedBeforeTheFirstSet() = runTest {
        val lift = workouts.start(day("Push")).lifts.first()
        val squat = exercises.exercises.first().single { it.id == "squat" }
        workouts.swapExercise(lift.id, squat)
        assertEquals(squat, activeWorkout().lifts.first().exercise)

        workouts.saveSet(lift.id, set("a"))
        val failure = runCatching { workouts.swapExercise(lift.id, lift.exercise) }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(squat, activeWorkout().lifts.first().exercise)
    }

    @Test
    fun historyIsNewestFirstWithoutTheRunningWorkout() = runTest {
        val older = workouts.start(day("Push"))
        workouts.saveSet(older.lifts.first().id, set("a"))
        workouts.finish(older.id, "heavy", null)
        clock.advance(Duration.ofDays(2))
        val newer = workouts.start(day("Pull"))
        workouts.saveSet(newer.lifts.first().id, set("b"))
        workouts.finish(newer.id, "", null)
        clock.advance(Duration.ofDays(2))
        workouts.start(day("Legs"))

        val history = workouts.history.first()

        assertEquals(listOf(newer.id, older.id), history.map { it.id })
        assertEquals("heavy", history.last().note)
    }

    @Test
    fun savedGymReplacesTheEquipment() = runTest {
        val seeded = gym.gym.first()
        val smaller = seeded.copy(plates = listOf(PlatePair(Weight.kg(10.0), 3)), stackAddOn = null)

        gym.save(smaller)
        assertEquals(smaller, gym.gym.first())

        gym.save(seeded)
        assertEquals(seeded, gym.gym.first())
    }

    private val ownExercise = Exercise(
        id = "own",
        name = "Zercher squat",
        kind = EquipmentKind.Barbell,
        muscle = Muscle.Quads,
        helpers = setOf(Muscle.Glutes, Muscle.Back),
        restSeconds = 120,
        cues = listOf("Hold the bar in your elbows."),
        isOwn = true,
    )

    private suspend fun exercise(id: String): Exercise? = exercises.exercises.first().singleOrNull { it.id == id }

    @Test
    fun ownExerciseIsSavedAndReplacedWithItsMuscles() = runTest {
        exercises.save(ownExercise)
        assertEquals(ownExercise, exercise("own"))

        val changed = ownExercise.copy(muscle = Muscle.Glutes, helpers = setOf(Muscle.Quads))
        exercises.save(changed)

        assertEquals(changed, exercise("own"))
    }

    @Test
    fun deletedExerciseLeavesThePlanButStaysInHistory() = runTest {
        exercises.save(ownExercise)
        val push = day("Push")
        plan.save(push.id, push.exercises.first().copy(id = "planned", exercise = ownExercise))
        val workout = workouts.start(day("Push"))
        workouts.saveSet(workout.lifts.first().id, set("a"))
        workouts.finish(workout.id, "", null)

        exercises.delete("own")

        assertNull(exercise("own"))
        assertEquals(push.exercises, day("Push").exercises)
        assertEquals(ownExercise, workouts.history.first().single().lifts.last().exercise)
    }

    @Test
    fun builtInExerciseCannotBeWrittenOrDeleted() = runTest {
        val bench = checkNotNull(exercise("bench"))

        val deleted = runCatching { exercises.delete("bench") }.exceptionOrNull()
        val saved = runCatching { exercises.save(bench.copy(isOwn = true, name = "Mine")) }.exceptionOrNull()

        assertTrue(deleted is IllegalArgumentException)
        assertTrue(saved is IllegalArgumentException)
        assertEquals(bench, exercise("bench"))
    }

    @Test
    fun dayIsAddedAtTheEndThenChangedAndRemoved() = runTest {
        val id = plan.addDay("Arms", DayOfWeek.SATURDAY)
        assertEquals(PlanDay(id, "Arms", DayOfWeek.SATURDAY, emptyList()), plan.days.first().last())

        plan.updateDay(id, "Upper", null)
        assertEquals(PlanDay(id, "Upper", null, emptyList()), plan.days.first().last())

        plan.removeDay(id)
        assertEquals(listOf("Push", "Pull", "Legs"), plan.days.first().map { it.name })
    }

    @Test
    fun removedDayKeepsItsLoggedWorkouts() = runTest {
        val push = day("Push")
        val workout = workouts.start(push)
        workouts.saveSet(workout.lifts.first().id, set("a"))
        workouts.finish(workout.id, "", null)

        plan.removeDay(push.id)

        assertEquals(listOf("Pull", "Legs"), plan.days.first().map { it.name })
        assertEquals(push.exercises.size, workouts.history.first().single().lifts.size)
    }

    @Test
    fun onlyAFinishedWorkoutCanBeDeleted() = runTest {
        val workout = workouts.start(day("Push"))
        workouts.saveSet(workout.lifts.first().id, set("a"))

        workouts.delete(workout.id)
        assertEquals(listOf(set("a")), activeWorkout().lifts.first().sets)

        workouts.finish(workout.id, "", null)
        workouts.delete(workout.id)
        assertTrue(workouts.history.first().isEmpty())
    }

    private suspend fun watchWorkout(lifted: Exercise? = null, planDayId: String? = null): Workout {
        val start = clock.instant()
        return Workout(
            id = "watch",
            name = "Push",
            planDayId = planDayId,
            startedAt = start,
            endedAt = start.plus(Duration.ofHours(1)),
            bodyWeight = Weight.kg(80.0),
            note = "from the wrist",
            lifts = listOf(
                WorkoutLift(
                    id = "lift",
                    exercise = lifted ?: checkNotNull(exercise("bench")),
                    plannedSets = 4,
                    reps = 4..6,
                    targetRepsLeft = 1..2,
                    restSeconds = 150,
                    note = "slow",
                    sets = listOf(set("z"), set("a", reps = 4)),
                ),
            ),
        )
    }

    @Test
    fun importedWorkoutKeepsEverything() = runTest {
        val workout = watchWorkout(planDayId = day("Push").id)

        workouts.import(workout)

        assertEquals(listOf(workout), workouts.history.first())
    }

    @Test
    fun importingAgainChangesNothingEvenAfterDeleting() = runTest {
        val workout = watchWorkout()
        workouts.import(workout)

        workouts.import(workout.copy(note = "again"))
        assertEquals(listOf(workout), workouts.history.first())

        workouts.delete(workout.id)
        workouts.import(workout)
        assertTrue(workouts.history.first().isEmpty())
    }

    @Test
    fun importForgetsAPlanDayThatDoesNotExist() = runTest {
        workouts.import(watchWorkout(planDayId = "gone"))

        assertNull(workouts.history.first().single().planDayId)
    }

    @Test
    fun importedUnknownExerciseIsNamedInHistoryOnly() = runTest {
        workouts.import(watchWorkout(lifted = ownExercise))

        assertEquals(ownExercise, workouts.history.first().single().lifts.single().exercise)
        assertNull(exercise("own"))
    }

    @Test
    fun unfinishedWorkoutIsNotImported() = runTest {
        val workout = watchWorkout().copy(endedAt = null)

        val failure = runCatching { workouts.import(workout) }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
        assertNull(workouts.active.first())
    }

    @Test
    fun restoredBodyWeightKeepsItsDate() = runTest {
        bodyWeight.log(Weight.kg(80.0))
        val entry = bodyWeight.entries.first().single()
        bodyWeight.remove(entry.id)

        bodyWeight.restore(entry)

        assertEquals(listOf(entry), bodyWeight.entries.first())
    }

    @Test
    fun removedBodyWeightDisappears() = runTest {
        bodyWeight.log(Weight.kg(80.0))
        clock.advance(Duration.ofDays(1))
        bodyWeight.log(Weight.kg(81.0))

        bodyWeight.remove(bodyWeight.entries.first().first().id)

        assertEquals(listOf(Weight.kg(81.0)), bodyWeight.entries.first().map { it.weight })
    }
}
