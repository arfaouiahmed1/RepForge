package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Goal
import com.repforge.core.model.Gym
import com.repforge.core.model.Muscle
import com.repforge.core.model.PlatePair
import com.repforge.core.model.Weight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterPlanTest {
    private val catalogue = listOf(
        lift("bench", "Bench press", EquipmentKind.Barbell, Muscle.Chest),
        lift("ohp", "Overhead press", EquipmentKind.Barbell, Muscle.Shoulders),
        lift("incline", "Incline dumbbell press", EquipmentKind.Dumbbell, Muscle.UpperChest),
        lift("incline-bench", "Incline bench press", EquipmentKind.Barbell, Muscle.UpperChest),
        lift("raise", "Cable lateral raise", EquipmentKind.Stack, Muscle.SideDelts),
        lift("db-raise", "Lateral raise", EquipmentKind.Dumbbell, Muscle.SideDelts),
        lift("push", "Triceps pushdown", EquipmentKind.Stack, Muscle.Triceps),
        lift("db-extension", "Overhead triceps extension", EquipmentKind.Dumbbell, Muscle.Triceps),
        lift("skull-crusher", "Lying triceps extension", EquipmentKind.Barbell, Muscle.Triceps),
        lift("dead", "Deadlift", EquipmentKind.Barbell, Muscle.Back),
        lift("bb-row", "Barbell row", EquipmentKind.Barbell, Muscle.Back),
        lift("cable-row", "Seated cable row", EquipmentKind.Stack, Muscle.Back),
        lift("db-row", "One-arm dumbbell row", EquipmentKind.Dumbbell, Muscle.Lats),
        lift("pullup", "Pull-up", EquipmentKind.BodyWeight, Muscle.Lats),
        lift("curl", "Dumbbell curl", EquipmentKind.Dumbbell, Muscle.Biceps),
        lift("bb-curl", "Barbell curl", EquipmentKind.Barbell, Muscle.Biceps),
        lift("squat", "Back squat", EquipmentKind.Barbell, Muscle.Quads),
        lift("goblet-squat", "Goblet squat", EquipmentKind.Dumbbell, Muscle.Quads),
        lift("legcurl", "Leg curl", EquipmentKind.Stack, Muscle.Hamstrings),
        lift("db-rdl", "Dumbbell Romanian deadlift", EquipmentKind.Dumbbell, Muscle.Hamstrings),
        lift("db-lunge", "Dumbbell lunge", EquipmentKind.Dumbbell, Muscle.Quads),
        lift("bb-lunge", "Barbell lunge", EquipmentKind.Barbell, Muscle.Quads),
        lift("calf-raise", "Machine calf raise", EquipmentKind.Stack, Muscle.Calves),
        lift("glute-bridge", "Glute bridge", EquipmentKind.BodyWeight, Muscle.Glutes),
        lift("db-bench", "Dumbbell bench press", EquipmentKind.Dumbbell, Muscle.Chest),
        lift("db-press", "Dumbbell shoulder press", EquipmentKind.Dumbbell, Muscle.Shoulders),
        lift("push-up", "Push-up", EquipmentKind.BodyWeight, Muscle.Chest),
        lift("dip", "Dip", EquipmentKind.BodyWeight, Muscle.Triceps),
    )

    private val commercialGym = Gym(
        bar = Weight.kg(20.0),
        plates = listOf(PlatePair(Weight.kg(20.0), 2), PlatePair(Weight.kg(10.0), 1)),
        dumbbells = listOf(10.0, 20.0, 30.0).map { Weight.kg(it) },
        stackStep = Weight.kg(5.0),
        stackMax = Weight.kg(100.0),
        stackAddOn = Weight.kg(2.5),
    )

    private val homeBarbellGym = Gym(
        bar = Weight.kg(20.0),
        plates = listOf(PlatePair(Weight.kg(20.0), 2), PlatePair(Weight.kg(10.0), 1)),
        dumbbells = emptyList(),
        stackStep = Weight.kg(5.0),
        stackMax = Weight.Zero,
        stackAddOn = null,
    )

    private val dumbbellsOnlyGym = Gym(
        bar = Weight.Zero,
        plates = emptyList(),
        dumbbells = listOf(8.0, 12.0, 16.0, 20.0).map { Weight.kg(it) },
        stackStep = Weight.kg(5.0),
        stackMax = Weight.Zero,
        stackAddOn = null,
    )

    @Test
    fun `dumbbells-only gym never assigns barbell or cable exercises`() {
        val plan = buildStarterPlan(Goal.Muscle, daysPerWeek = 3, gym = dumbbellsOnlyGym, exercises = catalogue)

        assertEquals(3, plan.size)
        val kinds = plan.flatMap { it.exercises }.map { it.exercise.kind }.toSet()
        assertFalse(EquipmentKind.Barbell in kinds)
        assertFalse(EquipmentKind.Stack in kinds)
        assertTrue(EquipmentKind.Dumbbell in kinds)
        assertTrue(plan.all { it.exercises.isNotEmpty() })
        assertTrue(plan.flatMap { it.exercises }.all { it.sets == 3 && it.reps == 8..12 })
    }

    @Test
    fun `home barbell gym excludes dumbbells and cable stacks`() {
        val plan = buildStarterPlan(Goal.Strength, daysPerWeek = 4, gym = homeBarbellGym, exercises = catalogue)

        assertEquals(4, plan.size)
        val kinds = plan.flatMap { it.exercises }.map { it.exercise.kind }.toSet()
        assertFalse(EquipmentKind.Dumbbell in kinds)
        assertFalse(EquipmentKind.Stack in kinds)
        assertTrue(EquipmentKind.Barbell in kinds)
        assertTrue(plan.flatMap { it.exercises }.all { it.sets == 4 && it.reps == 4..6 })
    }

    @Test
    fun `lifts that need a station are only planned for a gym that has one`() {
        val station = setOf("pullup", "dip")
        fun ids(gym: Gym) = (1..7).flatMap { days ->
            buildStarterPlan(Goal.Strength, days, gym, catalogue).flatMap { it.exercises }.map { it.exercise.id }
        }

        assertTrue("pullup" in ids(commercialGym))
        assertEquals(emptySet<String>(), ids(homeBarbellGym).intersect(station))
        assertEquals(emptySet<String>(), ids(dumbbellsOnlyGym).intersect(station))
    }

    @Test
    fun `a movement without a matching lift is left out, not replaced by another`() {
        val push = buildStarterPlan(Goal.Strength, daysPerWeek = 3, gym = homeBarbellGym, exercises = catalogue).first()

        assertEquals(listOf("bench", "ohp", "incline-bench", "skull-crusher"), push.exercises.map { it.exercise.id })
    }

    @Test
    fun `without any equipment no day is empty`() {
        val nothing = dumbbellsOnlyGym.copy(dumbbells = emptyList())

        for (days in 1..7) {
            val plan = buildStarterPlan(Goal.Fitness, days, nothing, catalogue)
            assertTrue(plan.isNotEmpty())
            assertTrue(plan.all { it.exercises.isNotEmpty() })
        }
    }

    @Test
    fun `builds distinct balanced schedules for 2, 3, 4 and 5 days per week`() {
        for (days in listOf(2, 3, 4, 5)) {
            val plan = buildStarterPlan(Goal.Fitness, daysPerWeek = days, gym = commercialGym, exercises = catalogue)
            assertEquals(days, plan.size)
            assertEquals(days, plan.mapNotNull { it.weekday }.toSet().size)
            assertTrue(plan.all { it.exercises.size >= 3 })
            assertTrue(plan.flatMap { it.exercises }.all { it.sets == 3 && it.reps == 10..15 })
            plan.forEach { day ->
                val uniqueIds = day.exercises.map { it.exercise.id }.toSet()
                assertEquals("Duplicate exercise on ${day.name}", day.exercises.size, uniqueIds.size)
            }
        }
    }

    @Test
    fun `starter plan generation is deterministic and clamps out-of-range days`() {
        val first = buildStarterPlan(Goal.Strength, daysPerWeek = 0, gym = commercialGym, exercises = catalogue)
        val second = buildStarterPlan(Goal.Strength, daysPerWeek = 1, gym = commercialGym, exercises = catalogue)
        val maxed = buildStarterPlan(Goal.Strength, daysPerWeek = 9, gym = commercialGym, exercises = catalogue)

        assertEquals(1, first.size)
        assertEquals(first, second)
        assertEquals(7, maxed.size)
    }

    @Test
    fun `availableEquipment detects each loadable kind accurately`() {
        assertEquals(
            setOf(EquipmentKind.Barbell, EquipmentKind.Dumbbell, EquipmentKind.Stack, EquipmentKind.BodyWeight),
            availableEquipment(commercialGym),
        )
        assertEquals(
            setOf(EquipmentKind.Barbell, EquipmentKind.BodyWeight),
            availableEquipment(homeBarbellGym),
        )
        assertEquals(
            setOf(EquipmentKind.Dumbbell, EquipmentKind.BodyWeight),
            availableEquipment(dumbbellsOnlyGym),
        )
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
