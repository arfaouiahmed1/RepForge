package com.repforge.feature.today

import com.repforge.core.data.FoodDiaryRepository
import com.repforge.core.data.GymRepository
import com.repforge.core.data.PlanRepository
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Food
import com.repforge.core.model.FoodSource
import com.repforge.core.model.FoodTarget
import com.repforge.core.model.Gym
import com.repforge.core.model.Meal
import com.repforge.core.model.MealEntry
import com.repforge.core.model.Muscle
import com.repforge.core.model.Nutrients
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.PlatePair
import com.repforge.core.model.SetType
import com.repforge.core.model.Settings
import com.repforge.core.model.Weight
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal val TODAY_TIME: Instant = Instant.parse("2026-03-18T10:00:00Z")
internal val TODAY: LocalDate = LocalDate.of(2026, 3, 18)

internal val GYM = Gym(
    bar = Weight.kg(20.0),
    plates = listOf(
        PlatePair(Weight.kg(20.0), 2),
        PlatePair(Weight.kg(10.0), 2),
        PlatePair(Weight.kg(5.0), 2),
        PlatePair(Weight.kg(2.5), 2),
        PlatePair(Weight.kg(1.25), 2),
    ),
    dumbbells = listOf(10.0, 12.0, 14.0, 16.0).map { Weight.kg(it) },
    stackStep = Weight.kg(5.0),
    stackMax = Weight.kg(100.0),
    stackAddOn = Weight.kg(2.5),
)

internal val BENCH = exercise("bench", "Bench press", EquipmentKind.Barbell, Muscle.Chest, setOf(Muscle.Triceps))
internal val CURL = exercise("curl", "Dumbbell curl", EquipmentKind.Dumbbell, Muscle.Biceps, setOf(Muscle.Forearms))
internal val SQUAT = exercise("squat", "Back squat", EquipmentKind.Barbell, Muscle.Quads, setOf(Muscle.Glutes))

internal fun exercise(id: String, name: String, kind: EquipmentKind, muscle: Muscle, helpers: Set<Muscle>) =
    Exercise(id, name, kind, muscle, helpers, restSeconds = 90, cues = emptyList())

internal fun planned(
    exercise: Exercise,
    sets: Int = 3,
    reps: IntRange = 5..8,
    targetRepsLeft: IntRange = 1..2,
    id: String = "planned-${exercise.id}",
) = PlannedExercise(id, exercise, sets, reps, restSeconds = exercise.restSeconds, targetRepsLeft = targetRepsLeft)

internal fun planDay(id: String, name: String, weekday: DayOfWeek?, vararg exercises: PlannedExercise) =
    PlanDay(id, name, weekday, exercises.toList())

internal fun workingSet(
    id: String,
    kilograms: Double,
    reps: Int,
    repsLeft: Int? = 2,
    at: Instant = TODAY_TIME,
    type: SetType = SetType.Working,
) = WorkoutSet(id, type, Weight.kg(kilograms), reps, repsLeft, at)

internal fun workoutLift(exercise: Exercise, vararg sets: WorkoutSet, plannedSets: Int = 3, reps: IntRange = 5..8) =
    WorkoutLift(
        id = "lift-${exercise.id}",
        exercise = exercise,
        plannedSets = plannedSets,
        reps = reps,
        targetRepsLeft = 1..2,
        restSeconds = exercise.restSeconds,
        note = "",
        sets = sets.toList(),
    )

internal fun workout(
    id: String,
    name: String,
    planDayId: String?,
    startedAt: Instant,
    endedAt: Instant? = startedAt.plusSeconds(3_600),
    vararg lifts: WorkoutLift,
) = Workout(id, name, planDayId, startedAt, endedAt, bodyWeight = null, note = "", lifts = lifts.toList())

internal fun mealEntry(id: String, date: LocalDate, kcal: Double?) = MealEntry(
    id = id,
    date = date,
    meal = Meal.Lunch,
    foodId = "food-$id",
    source = FoodSource.Custom,
    name = "Food $id",
    grams = 100,
    nutrients = Nutrients(kcal = kcal, protein = null, carbs = null, fat = null),
)

internal class TestClock(var now: Instant = TODAY_TIME) : Clock() {
    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}

internal class FakePlan(initial: List<PlanDay> = emptyList()) : PlanRepository {
    override val days = MutableStateFlow(initial)

    override suspend fun save(dayId: String, exercise: PlannedExercise) = error("Not used by Today")

    override suspend fun remove(plannedExerciseId: String) = error("Not used by Today")

    override suspend fun reorder(dayId: String, plannedExerciseIds: List<String>) = error("Not used by Today")

    override suspend fun addDay(name: String, weekday: DayOfWeek?): String = error("Not used by Today")

    override suspend fun updateDay(dayId: String, name: String, weekday: DayOfWeek?) = error("Not used by Today")

    override suspend fun removeDay(dayId: String) = error("Not used by Today")
}

internal class FakeWorkouts : WorkoutRepository {
    override val active = MutableStateFlow<Workout?>(null)
    override val history = MutableStateFlow<List<Workout>>(emptyList())
    val startedDays = mutableListOf<PlanDay>()

    override suspend fun start(day: PlanDay): Workout {
        active.value?.let { return it }
        startedDays += day
        val started = Workout(
            id = "active-${day.id}",
            name = day.name,
            planDayId = day.id,
            startedAt = TODAY_TIME,
            endedAt = null,
            bodyWeight = null,
            note = "",
            lifts = emptyList(),
        )
        active.value = started
        return started
    }

    override suspend fun startUnplanned(name: String): Workout =
        start(PlanDay(id = "unplanned", name = name, weekday = null, exercises = emptyList()))

    override suspend fun addLift(workoutId: String, lift: PlannedExercise): String = error("Not used by Today")

    override suspend fun addPlannedSet(liftId: String) = error("Not used by Today")

    override suspend fun setGoal(liftId: String, reps: IntRange, repsLeft: IntRange) = error("Not used by Today")

    override suspend fun saveSet(liftId: String, set: WorkoutSet) = error("Not used by Today")

    override suspend fun removeSet(setId: String) = error("Not used by Today")

    override suspend fun setLiftNote(liftId: String, note: String) = error("Not used by Today")

    override suspend fun swapExercise(liftId: String, exercise: Exercise) = error("Not used by Today")

    override suspend fun finish(workoutId: String, note: String, condition: WorkoutCondition?) =
        error("Not used by Today")

    override suspend fun discard(workoutId: String) = error("Not used by Today")

    override suspend fun import(workout: Workout) = error("Not used by Today")

    override suspend fun delete(workoutId: String) = error("Not used by Today")
}

internal class FakeGym(initial: Gym = GYM) : GymRepository {
    override val gym = MutableStateFlow(initial)

    override suspend fun save(gym: Gym) {
        this.gym.value = gym
    }
}

internal class FakeSettings(initial: Settings = Settings()) : SettingsRepository {
    override val settings = MutableStateFlow(initial)

    override suspend fun update(transform: (Settings) -> Settings) {
        settings.update(transform)
    }
}

internal class FakeFoodDiary : FoodDiaryRepository {
    val logged = MutableStateFlow<List<MealEntry>>(emptyList())
    override val ownFoods = MutableStateFlow<List<Food>>(emptyList())
    override val target = MutableStateFlow<FoodTarget?>(null)
    override val targets = MutableStateFlow<List<FoodTarget>>(emptyList())

    override fun entries(from: LocalDate, to: LocalDate): Flow<List<MealEntry>> =
        logged.map { all -> all.filter { it.date in from..to } }

    override fun recent(limit: Int): Flow<List<Food>> = MutableStateFlow(emptyList())

    override val completeDays = MutableStateFlow<Set<LocalDate>>(emptySet())

    override suspend fun setComplete(date: LocalDate, isComplete: Boolean) = error("Not used by Today")

    override suspend fun log(date: LocalDate, meal: Meal, food: Food, grams: Int) = error("Not used by Today")

    override suspend fun setGrams(entryId: String, grams: Int) = error("Not used by Today")

    override suspend fun remove(entryId: String) = error("Not used by Today")

    override suspend fun copyMeal(meal: Meal, from: LocalDate, to: LocalDate) = error("Not used by Today")

    override suspend fun saveOwnFood(food: Food) = error("Not used by Today")

    override suspend fun deleteOwnFood(foodId: String) = error("Not used by Today")

    override suspend fun setTarget(target: FoodTarget) {
        this.target.value = target
    }
}
