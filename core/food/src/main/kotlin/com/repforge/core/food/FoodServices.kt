package com.repforge.core.food

import android.content.Context

class FoodServices(val catalog: FoodCatalog, val products: ProductLookup)

/** Call once per process: the request limit is counted by the lookup it returns. */
fun createFoodServices(context: Context, appVersion: String): FoodServices {
    val application = context.applicationContext
    return FoodServices(UsdaFoodCatalog(application), OpenFoodFactsLookup(application, appVersion))
}
