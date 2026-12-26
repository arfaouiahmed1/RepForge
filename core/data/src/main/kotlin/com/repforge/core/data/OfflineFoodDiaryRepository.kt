package com.repforge.core.data

import androidx.room3.withWriteTransaction
import com.repforge.core.database.FoodCustomRow
import com.repforge.core.database.FoodDayRow
import com.repforge.core.database.FoodTargetRow
import com.repforge.core.database.MealEntryRow
import com.repforge.core.database.UserDatabase
import com.repforge.core.model.Food
import com.repforge.core.model.FoodSource
import com.repforge.core.model.FoodTarget
import com.repforge.core.model.Meal
import com.repforge.core.model.MealEntry
import com.repforge.core.model.Nutrients
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class OfflineFoodDiaryRepository(private val database: UserDatabase, private val clock: Clock) :
    FoodDiaryRepository {
    private val dao = database.foodDao()

    override val ownFoods: Flow<List<Food>> = database.observe("food_custom") {
        dao.ownFoods().map { it.toModel() }
    }

    override val targets: Flow<List<FoodTarget>> = database.observe("food_target") {
        dao.targets().map { it.toModel() }
    }

    override val target: Flow<FoodTarget?> = targets
        .map { all ->
            val today = LocalDate.now(clock)
            all.lastOrNull { !it.validFrom.isAfter(today) }
        }
        .distinctUntilChanged()

    override val completeDays: Flow<Set<LocalDate>> = database.observe("food_day") {
        dao.completeDays().map { LocalDate.parse(it) }.toSet()
    }

    override fun entries(from: LocalDate, to: LocalDate): Flow<List<MealEntry>> = database.observe("meal_entry") {
        dao.entries(from.toString(), to.toString()).map { it.toEntry() }
    }

    override fun recent(limit: Int): Flow<List<Food>> = database.observe("meal_entry") {
        dao.recent(limit).map { it.toFood() }
    }

    override suspend fun log(date: LocalDate, meal: Meal, food: Food, grams: Int) {
        require(grams > 0) { "An entry needs a weight" }
        requireValid(food)
        val now = clock.millis()
        dao.upsertEntries(
            listOf(
                MealEntryRow(
                    id = UUID.randomUUID().toString(),
                    date = date.toString(),
                    meal = meal.name,
                    foodId = food.id,
                    source = food.source.name,
                    name = food.name,
                    brand = food.brand,
                    grams = grams,
                    kcalPer100g = food.per100g.kcal,
                    proteinPer100g = food.per100g.protein,
                    carbsPer100g = food.per100g.carbs,
                    fatPer100g = food.per100g.fat,
                    servingGrams = food.servingGrams,
                    loggedAt = now,
                    updatedAt = now,
                    deletedAt = null,
                ),
            ),
        )
    }

    override suspend fun setGrams(entryId: String, grams: Int) {
        require(grams > 0) { "An entry needs a weight" }
        database.withWriteTransaction {
            val entry = dao.entry(entryId) ?: return@withWriteTransaction
            dao.upsertEntries(listOf(entry.copy(grams = grams, updatedAt = clock.millis())))
        }
    }

    override suspend fun remove(entryId: String) {
        dao.deleteEntry(entryId, clock.millis())
    }

    override suspend fun copyMeal(meal: Meal, from: LocalDate, to: LocalDate) {
        database.withWriteTransaction {
            val now = clock.millis()
            val copies = dao.entriesOf(from.toString(), meal.name).map {
                it.copy(id = UUID.randomUUID().toString(), date = to.toString(), loggedAt = now, updatedAt = now)
            }
            dao.upsertEntries(copies)
        }
    }

    override suspend fun saveOwnFood(food: Food) {
        require(food.source == FoodSource.Custom) { "Only own foods can be written" }
        requireValid(food)
        dao.upsertOwnFood(
            FoodCustomRow(
                id = food.id,
                name = food.name,
                brand = food.brand,
                kcal = food.per100g.kcal,
                protein = food.per100g.protein,
                carbs = food.per100g.carbs,
                fat = food.per100g.fat,
                servingGrams = food.servingGrams,
                updatedAt = clock.millis(),
                deletedAt = null,
            ),
        )
    }

    override suspend fun deleteOwnFood(foodId: String) {
        dao.deleteOwnFood(foodId, clock.millis())
    }

    override suspend fun setTarget(target: FoodTarget) {
        val numbers = listOfNotNull(target.kcal, target.protein, target.carbs, target.fat, target.bandPercent)
        require(numbers.all { it >= 0 }) {
            "A target cannot be negative"
        }
        database.withWriteTransaction {
            val validFrom = target.validFrom.toString()
            dao.upsertTarget(
                FoodTargetRow(
                    id = dao.targetFrom(validFrom)?.id ?: UUID.randomUUID().toString(),
                    validFrom = validFrom,
                    kcal = target.kcal,
                    protein = target.protein,
                    carbs = target.carbs,
                    fat = target.fat,
                    bandPercent = target.bandPercent,
                    updatedAt = clock.millis(),
                    deletedAt = null,
                ),
            )
        }
    }

    override suspend fun setComplete(date: LocalDate, isComplete: Boolean) {
        val now = clock.millis()
        dao.upsertDay(FoodDayRow(date.toString(), updatedAt = now, deletedAt = if (isComplete) null else now))
    }

    // A value the backup check would refuse must never get into the diary.
    private fun requireValid(food: Food) {
        val numbers = with(food.per100g) { listOfNotNull(kcal, protein, carbs, fat) }
        require(numbers.all { it.isFinite() && it >= 0 }) { "Nutrients cannot be negative" }
        require((food.servingGrams ?: 0) >= 0) { "A serving cannot be negative" }
    }

    private fun FoodCustomRow.toModel() = Food(
        id = id,
        source = FoodSource.Custom,
        name = name,
        brand = brand,
        per100g = Nutrients(kcal, protein, carbs, fat),
        servingGrams = servingGrams,
    )

    private fun MealEntryRow.toFood() = Food(
        id = foodId,
        source = FoodSource.valueOf(source),
        name = name,
        brand = brand,
        per100g = Nutrients(kcalPer100g, proteinPer100g, carbsPer100g, fatPer100g),
        servingGrams = servingGrams,
    )

    private fun MealEntryRow.toEntry(): MealEntry {
        fun scaled(per100g: Double?) = per100g?.let { it * grams / 100 }
        return MealEntry(
            id = id,
            date = LocalDate.parse(date),
            meal = Meal.valueOf(meal),
            foodId = foodId,
            source = FoodSource.valueOf(source),
            name = name,
            grams = grams,
            nutrients = Nutrients(
                scaled(kcalPer100g),
                scaled(proteinPer100g),
                scaled(carbsPer100g),
                scaled(fatPer100g),
            ),
        )
    }

    private fun FoodTargetRow.toModel() =
        FoodTarget(LocalDate.parse(validFrom), kcal, protein, carbs, fat, bandPercent)
}
