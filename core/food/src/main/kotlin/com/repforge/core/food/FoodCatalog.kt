package com.repforge.core.food

import com.repforge.core.model.Food

/** Generic foods from USDA FoodData Central and Tunisian estimates, shipped with the app. Works offline. */
interface FoodCatalog {
    /** Best matches first. Every word must match the start of a word in the name. */
    suspend fun search(query: String, limit: Int): List<Food>
}

sealed interface BarcodeResult {
    /** The numbers may be incomplete; see [com.repforge.core.model.Nutrients.isComplete]. */
    data class Found(val food: Food) : BarcodeResult

    data object NotFound : BarcodeResult

    /** No connection, a server problem, or too many requests. Worth trying again. */
    data object Unavailable : BarcodeResult
}

/** Packaged products from Open Food Facts. A product seen once is answered from the phone. */
interface ProductLookup {
    suspend fun byBarcode(barcode: String): BarcodeResult

    /** Removes every stored product. */
    suspend fun clear()
}
