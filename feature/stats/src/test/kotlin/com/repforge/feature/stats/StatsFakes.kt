package com.repforge.feature.stats

import com.repforge.core.data.BodyWeightRepository
import com.repforge.core.data.FoodDiaryRepository
import com.repforge.core.data.PlanRepository
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Food
import com.repforge.core.model.FoodSource
import com.repforge.core.model.FoodTarget
import com.repforge.core.model.Meal
import com.repforge.core.model.MealEntry
import com.repforge.core.model.Muscle
import com.repforge.core.model.Nutrients
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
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

internal val TODAY: LocalDate = LocalDate.of(2026, 3, 25)
internal val TODAY_TIME: Instant = Instant.parse("2026-03-25T12:00:00Z")

internal val BENCH = exercise("bench", "Bench press", EquipmentKind.Barbell, Muscle.Chest, setOf(Muscle.Triceps))
internal val CURL = exercise("curl", "Dumbbell curl", EquipmentKind.Dumbbell, Muscle.Biceps, setOf(Muscle.Forearms))
internal val SQUAT = exercise("squat", "Back squat", EquipmentKind.Barbell, Muscle.Quads, setOf(Muscle.Glutes))

internal fun exercise(id: String, name: String, kind: EquipmentKind, muscle: Muscle, helpers: Set<Muscle>) =
    Exercise(id, name, kind, muscle, helpers, restSeconds = 90, cues = emptyList())

internal fun planned(exercise: Exercise, id: String = "planned-${exercise.id}") =
    PlannedExercise(id, exercise, sets = 3, reps = 5..8, restSeconds = exercise.restSeconds, targetRepsLeft = 1..2)

internal fun planDay(id: String, name: String, weekday: DayOfWeek?, vararg exercises: PlannedExercise) =
    PlanDay(id, name, weekday, exercises.toList())

internal fun workoutSet(
    id: String,
    kilograms: Double,
    reps: Int,
    at: Instant = TODAY_TIME,
    type: SetType = SetType.Working,
) = WorkoutSet(id, type, Weight.kg(kilograms), reps, repsLeft = 2, completedAt = at)

internal fun workoutLift(exercise: Exercise, vararg sets: WorkoutSet) = WorkoutLift(
    id = "lift-${exercise.id}",
    exercise = exercise,
    plannedSets = 3,
    reps = 5..8,
    targetRepsLeft = 1..2,
    restSeconds = exercise.restSeconds,
    note = "",
    sets = sets.toList(),
)

internal fun workout(
    id: String,
    name: String,
    startedAt: Instant,
    vararg lifts: WorkoutLift,
    endedAt: Instant? = startedAt.plusSeconds(3_600),
) = Workout(id, name, planDayId = null, startedAt, endedAt, bodyWeight = null, note = "", lifts = lifts.toList())

internal fun mealEntry(id: String, date: LocalDate, kcal: Double?, protein: Double?) = MealEntry(
    id = id,
    date = date,
    meal = Meal.Lunch,
    foodId = "food-$id",
    source = FoodSource.Custom,
    name = "Food $id",
    grams = 100,
    nutrients = Nutrients(kcal = kcal, protein = protein, carbs = null, fat = null),
)

internal fun foodTarget(validFrom: LocalDate, kcal: Int, protein: Int) =
    FoodTarget(validFrom, kcal, protein, carbs = 250, fat = 70)

internal fun bodyWeight(id: String, measuredAt: Instant, kilograms: Double) =
    BodyWeightEntry(id, measuredAt, Weight.kg(kilograms))

internal class TestClock(var now: Instant = TODAY_TIME, private val zone: ZoneId = ZoneOffset.UTC) : Clock() {
    override fun instant(): Instant = now

    override fun getZone(): ZoneId = zone

    override fun withZone(zone: ZoneId): Clock = TestClock(now, zone)
}

internal class FakePlan(initial: List<PlanDay> = emptyList()) : PlanRepository {
    override val days = MutableStateFlow(initial)

    override suspend fun save(dayId: String, exercise: PlannedExercise) = error("Not used by Stats")

    override suspend fun remove(plannedExerciseId: String) = error("Not used by Stats")

    override suspend fun reorder(dayId: String, plannedExerciseIds: List<String>) = error("Not used by Stats")

    override suspend fun addDay(name: String, weekday: DayOfWeek?): String = error("Not used by Stats")

    override suspend fun updateDay(dayId: String, name: String, weekday: DayOfWeek?) = error("Not used by Stats")

    override suspend fun removeDay(dayId: String) = error("Not used by Stats")
}

internal class FakeWorkouts(initial: List<Workout> = emptyList()) : WorkoutRepository {
    override val active = MutableStateFlow<Workout?>(null)
    override val history = MutableStateFlow(initial)

    override suspend fun start(day: PlanDay): Workout = error("Not used by Stats")

    override suspend fun startUnplanned(name: String): Workout = error("Not used by Stats")

    override suspend fun addLift(workoutId: String, lift: PlannedExercise): String = error("Not used by Stats")

    override suspend fun addPlannedSet(liftId: String) = error("Not used by Stats")

    override suspend fun setGoal(liftId: String, reps: IntRange, repsLeft: IntRange) = error("Not used by Stats")

    /** In the order the sets were done, as the database keeps them. */
    override suspend fun saveSet(liftId: String, set: WorkoutSet) = changeLifts { lift ->
        if (lift.id != liftId) return@changeLifts lift
        lift.copy(sets = (lift.sets.filterNot { it.id == set.id } + set).sortedBy { it.completedAt })
    }

    override suspend fun removeSet(setId: String) = changeLifts { lift ->
        lift.copy(sets = lift.sets.filterNot { it.id == setId })
    }

    private fun changeLifts(change: (WorkoutLift) -> WorkoutLift) {
        history.update { all -> all.map { it.copy(lifts = it.lifts.map(change)) } }
    }

    override suspend fun setLiftNote(liftId: String, note: String) = error("Not used by Stats")

    override suspend fun swapExercise(liftId: String, exercise: Exercise) = error("Not used by Stats")

    override suspend fun finish(workoutId: String, note: String, condition: WorkoutCondition?) =
        error("Not used by Stats")

    override suspend fun discard(workoutId: String) = error("Not used by Stats")

    override suspend fun import(workout: Workout) = error("Not used by Stats")

    override suspend fun delete(workoutId: String) {
        history.update { all -> all.filterNot { it.id == workoutId } }
    }
}

internal class FakeBodyWeights(initial: List<BodyWeightEntry> = emptyList()) : BodyWeightRepository {
    override val entries = MutableStateFlow(initial)

    override suspend fun log(weight: Weight) = error("Not used by Stats")

    override suspend fun remove(entryId: String) = error("Not used by Stats")

    override suspend fun restore(entry: BodyWeightEntry) = error("Not used by Stats")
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

    override suspend fun setComplete(date: LocalDate, isComplete: Boolean) = error("Not used by Stats")

    override suspend fun log(date: LocalDate, meal: Meal, food: Food, grams: Int) = error("Not used by Stats")

    override suspend fun setGrams(entryId: String, grams: Int) = error("Not used by Stats")

    override suspend fun remove(entryId: String) = error("Not used by Stats")

    override suspend fun copyMeal(meal: Meal, from: LocalDate, to: LocalDate) = error("Not used by Stats")

    override suspend fun saveOwnFood(food: Food) = error("Not used by Stats")

    override suspend fun deleteOwnFood(foodId: String) = error("Not used by Stats")

    override suspend fun setTarget(target: FoodTarget) = error("Not used by Stats")
}
