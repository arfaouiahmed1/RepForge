package com.repforge.core.food

import com.repforge.core.model.Food
import com.repforge.core.model.FoodSource
import com.repforge.core.model.Nutrients
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

private const val BARCODE = "4006381333931"

private const val TEST_PRODUCT = """
{
  "status": 1,
  "product": {
    "product_name": "Test oat bar",
    "brands": "Test brand",
    "serving_quantity": "40",
    "unused_field": [1, 2],
    "nutriments": {
      "energy-kcal_100g": 410,
      "proteins_100g": "9.5",
      "carbohydrates_100g": 60.2,
      "fat_100g": 14
    }
  }
}
"""

private const val TEST_PRODUCT_WITH_GAPS = """
{"status": 1, "product": {"product_name": "Test drink", "brands": "", "serving_quantity": "a glass",
 "nutriments": {"energy-kj_100g": "418.4", "proteins_100g": "", "fat_100g": 0}}}
"""

private class MovingClock : Clock() {
    var now: Instant = Instant.parse("2026-01-01T00:00:00Z")

    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}

@RunWith(RobolectricTestRunner::class)
class OpenFoodFactsLookupTest {
    private val clock = MovingClock()
    private val urls = mutableListOf<String>()
    private var reply: () -> HttpReply = { HttpReply(200, TEST_PRODUCT) }
    private val lookup = newLookup()

    private fun newLookup() = OpenFoodFactsLookup(RuntimeEnvironment.getApplication(), clock) { url ->
        urls += url
        reply()
    }

    private val oatBar = Food(
        id = BARCODE,
        source = FoodSource.OpenFoodFacts,
        name = "Test oat bar",
        brand = "Test brand",
        per100g = Nutrients(410.0, 9.5, 60.2, 14.0),
        servingGrams = 40,
    )

    @Test
    fun readsAProductAndAsksOnlyForTheFieldsItUses() = runTest {
        assertEquals(BarcodeResult.Found(oatBar), lookup.byBarcode(BARCODE))
        assertEquals(
            "https://world.openfoodfacts.org/api/v2/product/$BARCODE" +
                "?fields=product_name,brands,serving_quantity,nutriments",
            urls.single(),
        )
    }

    @Test
    fun missingNumbersStayUnknownAndEnergyComesFromKilojoules() = runTest {
        reply = { HttpReply(200, TEST_PRODUCT_WITH_GAPS) }

        val food = (lookup.byBarcode(BARCODE) as BarcodeResult.Found).food

        assertEquals(100.0, food.per100g.kcal!!, 0.001)
        assertNull(food.per100g.protein)
        assertNull(food.per100g.carbs)
        assertEquals(0.0, food.per100g.fat!!, 0.0)
        assertFalse(food.per100g.isComplete)
        assertNull(food.brand)
        assertNull(food.servingGrams)
    }

    @Test
    fun unknownProductsAreNotFound() = runTest {
        val replies = listOf(
            HttpReply(404, null),
            HttpReply(200, """{"status": 0}"""),
            HttpReply(200, """{"status": 1, "product": {"product_name": "  "}}"""),
            HttpReply(200, """{"status": 1, "product": {"brands": "Test brand"}}"""),
        )
        for (next in replies) {
            reply = { next }
            assertEquals(BarcodeResult.NotFound, lookup.byBarcode(BARCODE))
        }
    }

    @Test
    fun serverAndConnectionTroubleIsUnavailable() = runTest {
        val replies = listOf<() -> HttpReply>(
            { HttpReply(429, null) },
            { HttpReply(503, null) },
            { HttpReply(200, "<html>busy</html>") },
            { throw IOException("offline") },
        )
        for (next in replies) {
            reply = next
            assertEquals(BarcodeResult.Unavailable, lookup.byBarcode(BARCODE))
        }
    }

    @Test
    fun checkDigitsOfEveryLengthAreVerified() {
        for (barcode in listOf("96385074", "036000291452", BARCODE, "10036000291459")) {
            assertTrue(barcode, isValidBarcode(barcode))
        }
        for (barcode in listOf("", "96385075", "4006381333932", "1234567", "100360002914590", "40063813339a1")) {
            assertFalse(barcode, isValidBarcode(barcode))
        }
    }

    @Test
    fun aBadBarcodeIsNeverSent() = runTest {
        assertEquals(BarcodeResult.NotFound, lookup.byBarcode("4006381333932"))
        assertEquals(BarcodeResult.NotFound, lookup.byBarcode("../search?x=1"))
        assertTrue(urls.isEmpty())
    }

    @Test
    fun stopsAtFifteenRequestsAMinute() = runTest {
        reply = { HttpReply(404, null) }
        repeat(15) { assertEquals(BarcodeResult.NotFound, lookup.byBarcode(BARCODE)) }

        assertEquals(BarcodeResult.Unavailable, lookup.byBarcode(BARCODE))
        assertEquals(15, urls.size)

        clock.now += Duration.ofMinutes(1)
        assertEquals(BarcodeResult.NotFound, lookup.byBarcode(BARCODE))
    }

    @Test
    fun aProductSeenOnceIsAnsweredFromThePhone() = runTest {
        lookup.byBarcode(BARCODE)
        reply = { throw IOException("offline") }
        clock.now += Duration.ofDays(29)

        assertEquals(BarcodeResult.Found(oatBar), newLookup().byBarcode(BARCODE))
        assertEquals(1, urls.size)
    }

    @Test
    fun anOldProductIsRefreshed() = runTest {
        lookup.byBarcode(BARCODE)
        clock.now += Duration.ofDays(31)
        reply = { HttpReply(200, TEST_PRODUCT.replace("Test oat bar", "Test oat bar, new recipe")) }

        val food = (lookup.byBarcode(BARCODE) as BarcodeResult.Found).food

        assertEquals("Test oat bar, new recipe", food.name)
        assertEquals(2, urls.size)
    }

    @Test
    fun anOldProductStillAnswersWhenTheRefreshFails() = runTest {
        lookup.byBarcode(BARCODE)
        clock.now += Duration.ofDays(31)
        reply = { throw IOException("offline") }

        assertEquals(BarcodeResult.Found(oatBar), lookup.byBarcode(BARCODE))
        assertEquals(2, urls.size)
    }

    @Test
    fun clearForgetsStoredProducts() = runTest {
        lookup.byBarcode(BARCODE)
        lookup.clear()
        reply = { throw IOException("offline") }

        assertEquals(BarcodeResult.Unavailable, lookup.byBarcode(BARCODE))
    }
}
