package com.repforge.core.food

import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class UsdaFoodCatalogTest {
    private val context = RuntimeEnvironment.getApplication()
    private val catalog = UsdaFoodCatalog(context)

    private suspend fun names(query: String, limit: Int = 10) = catalog.search(query, limit).map { it.name }

    @Test
    fun queryWordsBecomePrefixesWithoutOperators() {
        assertEquals("chicken* brea*", matchExpression("  Chicken, BREA"))
        assertEquals("egg* or* near* 2*", matchExpression("\"egg\" OR -NEAR/2*"))
        assertNull(matchExpression(" \"*-() "))
    }

    @Test
    fun typedPunctuationNeverBreaksTheSearch() = runTest {
        for (query in listOf("\"", "egg\"", "-egg", "egg AND", "(egg", "name:egg", "e*g", "^egg", "'; --")) {
            catalog.search(query, 5)
        }
        assertEquals(emptyList<String>(), names(""))
        assertEquals(emptyList<String>(), names("  *-\" "))
    }

    @Test
    fun everyWordHasToStartAWordOfTheName() = runTest {
        val found = names("chick brea")

        assertTrue(found.isNotEmpty())
        assertTrue(found.all { it.contains("chick", ignoreCase = true) && it.contains("brea", ignoreCase = true) })
        assertEquals(emptyList<String>(), names("hicken"))
    }

    @Test
    fun namesBeginningWithTheQueryComeFirst() = runTest {
        val eggs = names("egg")

        assertEquals("Egg, whole, raw, fresh", eggs.first())
        assertFalse(eggs.any { it.startsWith("Eggplant") })
        assertEquals("Bananas, raw", names("banana").first())
    }

    @Test
    fun tunisianDishesAreFoundAndCalledEstimates() = runTest {
        val dish = catalog.search("lablabi", 5).single()

        assertTrue(dish.name.endsWith("(Tunisian estimate)"))
        assertTrue(dish.per100g.kcal!! > 0)
        assertTrue(dish.servingGrams!! > 0)
    }

    @Test
    fun limitCutsTheList() = runTest {
        assertEquals(3, names("bread", limit = 3).size)
        assertEquals(emptyList<String>(), names("bread", limit = 0))
    }

    @Test
    fun valuesTheSourceLacksStayNull() = runTest {
        val oil = catalog.search("oil olive salad", 1).single()
        assertEquals(884.0, oil.per100g.kcal!!, 0.0)
        assertEquals(100.0, oil.per100g.fat!!, 0.0)

        val foods = listOf("a", "b", "c", "s").flatMap { catalog.search(it, 10_000) }
        assertTrue(foods.any { it.servingGrams == null })
        assertTrue(foods.none { it.servingGrams == 0 })
    }

    @Test
    fun copiesOfOlderVersionsAreDeleted() = runTest {
        val old = File(context.noBackupFilesDir, "food_usda_0.db").apply { writeText("old copy") }

        names("egg")

        assertFalse(old.exists())
        assertTrue(File(context.noBackupFilesDir, "food_usda_$FOOD_DATABASE_VERSION.db").exists())
    }
}
