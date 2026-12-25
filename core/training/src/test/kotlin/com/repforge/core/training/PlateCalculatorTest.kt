package com.repforge.core.training

import org.junit.Assert.assertEquals
import org.junit.Test

class PlateCalculatorTest {
    private fun exact(vararg plates: Double) = LoadResult.Exact(Loadout(kg(20.0), plates.map { kg(it) }))

    @Test
    fun usesTheFewestPlates() {
        assertEquals(exact(25.0, 15.0), loadBar(kg(100.0), gym()))
    }

    @Test
    fun prefersTheHeavierPlateWhenTheCountTies() {
        val plates = listOf(pairs(15.0, 1), pairs(20.0, 1), pairs(10.0, 1), pairs(25.0, 1))

        assertEquals(exact(25.0, 10.0), loadBar(kg(90.0), gym(plates = plates)))
    }

    @Test
    fun findsALoadTheHeaviestPlateFirstWouldMiss() {
        val plates = listOf(pairs(20.0, 1), pairs(15.0, 2))

        assertEquals(exact(15.0, 15.0), loadBar(kg(80.0), gym(plates = plates)))
    }

    @Test
    fun stopsAtThePairsOwned() {
        val plates = listOf(pairs(25.0, 1), pairs(10.0, 2))

        val result = loadBar(kg(120.0), gym(plates = plates))

        val heaviest = Loadout(kg(20.0), listOf(kg(25.0), kg(10.0), kg(10.0)))
        assertEquals(LoadResult.Between(below = heaviest, above = null), result)
    }

    @Test
    fun offersTheNeighboursOfAnUnloadableTarget() {
        val result = loadBar(kg(21.0), gym())

        val below = Loadout(kg(20.0), emptyList())
        val above = Loadout(kg(20.0), listOf(kg(1.25)))
        assertEquals(LoadResult.Between(below, above), result)
    }

    @Test
    fun offersTheEmptyBarForATargetBelowIt() {
        val result = loadBar(kg(15.0), gym())

        assertEquals(LoadResult.Between(below = null, above = Loadout(kg(20.0), emptyList())), result)
    }

    @Test
    fun treatsRoundedPoundGramsAsExact() {
        val pounds = gym(bar = lb(45.0), plates = listOf(pairs(20.412, 4), pairs(11.34, 1)))

        val result = loadBar(lb(135.0), pounds)

        assertEquals(LoadResult.Exact(Loadout(lb(45.0), listOf(lb(45.0)))), result)
    }
}
