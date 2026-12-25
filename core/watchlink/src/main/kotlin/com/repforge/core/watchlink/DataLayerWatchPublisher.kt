package com.repforge.core.watchlink

import android.content.Context
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.wearable.Wearable

class DataLayerWatchPublisher(context: Context) : WatchPublisher {
    private val client = Wearable.getDataClient(context.applicationContext)

    override suspend fun publish(plan: WatchPlan) {
        try {
            client.put(PLAN_PATH, encodePlan(plan))
        } catch (_: ApiException) {
            // No Play services or no Wearable API on this phone, so there is no watch to tell.
        }
    }
}
