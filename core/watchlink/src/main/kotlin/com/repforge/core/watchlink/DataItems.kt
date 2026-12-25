package com.repforge.core.watchlink

import android.net.Uri
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.PutDataRequest
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

internal const val PLAN_PATH = "/plan"

/** Followed by the workout's id. The phone's manifest filters on the same prefix. */
internal const val WORKOUT_PATH = "/workout/"

private const val PAYLOAD = "payload"

/** Matches the path on every device, whichever one wrote the item. */
internal fun dataUri(path: String): Uri = Uri.Builder().scheme(PutDataRequest.WEAR_URI_SCHEME).path(path).build()

/** The payload is always an asset: a long plan or workout would pass the 100 KB limit of a data item. */
internal suspend fun DataClient.put(path: String, payload: ByteArray) {
    val request = PutDataRequest.create(path).putAsset(PAYLOAD, Asset.createFromBytes(payload)).setUrgent()
    putDataItem(request).await()
}

internal suspend fun DataClient.items(path: String, filter: Int): List<DataItem> {
    val buffer = getDataItems(dataUri(path), filter).await()
    return try {
        buffer.map { it.freeze() }
    } finally {
        buffer.release()
    }
}

/** Null if the item carries no payload or it cannot be read right now. */
internal suspend fun DataClient.payload(item: DataItem): ByteArray? {
    val asset = item.assets[PAYLOAD] ?: return null
    val response = getFdForAsset(asset).await()
    return withContext(Dispatchers.IO) {
        try {
            response.inputStream?.use { it.readBytes() }
        } catch (_: IOException) {
            null
        }
    }
}
