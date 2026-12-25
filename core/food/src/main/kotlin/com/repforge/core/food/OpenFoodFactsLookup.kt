package com.repforge.core.food

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.repforge.core.model.Food
import com.repforge.core.model.FoodSource
import com.repforge.core.model.Nutrients
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.net.ssl.HttpsURLConnection
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private const val PRODUCT_URL = "https://world.openfoodfacts.org/api/v2/product/"
private const val FIELDS = "product_name,brands,serving_quantity,nutriments"
private const val CACHE_FILE = "off_cache.db"
private const val KJ_PER_KCAL = 4.184
private const val TIMEOUT_MILLIS = 10_000
private const val MAX_RESPONSE_BYTES = 1 shl 20

/** Open Food Facts allows each user this many product reads a minute. */
private const val REQUESTS_PER_WINDOW = 15
private val RATE_WINDOW = Duration.ofMinutes(1)
private val FRESH_FOR = Duration.ofDays(30)

internal class HttpReply(val status: Int, val body: String?)

class OpenFoodFactsLookup internal constructor(
    context: Context,
    private val clock: Clock,
    private val get: (url: String) -> HttpReply,
) : ProductLookup {
    constructor(context: Context, appVersion: String) : this(
        context,
        Clock.systemUTC(),
        { url -> httpGet(url, "RepForge/$appVersion (Android)") },
    )

    private val lock = Mutex()
    private val requests = ArrayDeque<Instant>()

    // Its own file: the data is under the ODbL and stays apart from everything else.
    private val cache = object : SQLiteOpenHelper(context, File(context.noBackupFilesDir, CACHE_FILE).path, null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE product(barcode TEXT PRIMARY KEY, name TEXT NOT NULL, brand TEXT, kcal REAL, " +
                    "protein REAL, carbs REAL, fat REAL, serving_grams INTEGER, fetched_at INTEGER NOT NULL)",
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    override suspend fun byBarcode(barcode: String): BarcodeResult = withContext(Dispatchers.IO) {
        if (!isValidBarcode(barcode)) return@withContext BarcodeResult.NotFound
        lock.withLock {
            val stored = read(barcode)
            if (stored != null && stored.fetchedAt > clock.instant() - FRESH_FOR) {
                return@withLock BarcodeResult.Found(stored.food)
            }
            val result = if (takeRequestSlot()) request(barcode) else BarcodeResult.Unavailable
            when {
                result is BarcodeResult.Found -> result.also { store(it.food) }
                stored != null -> BarcodeResult.Found(stored.food)
                else -> result
            }
        }
    }

    override suspend fun clear() {
        withContext(Dispatchers.IO) {
            lock.withLock { cache.writableDatabase.delete("product", null, null) }
        }
    }

    private fun takeRequestSlot(): Boolean {
        val now = clock.instant()
        requests.removeAll { it <= now - RATE_WINDOW }
        if (requests.size >= REQUESTS_PER_WINDOW) return false
        requests.add(now)
        return true
    }

    private fun request(barcode: String): BarcodeResult {
        val reply = try {
            get("$PRODUCT_URL$barcode?fields=$FIELDS")
        } catch (e: IOException) {
            return BarcodeResult.Unavailable
        }
        return when {
            reply.status == HttpURLConnection.HTTP_NOT_FOUND -> BarcodeResult.NotFound
            reply.status != HttpURLConnection.HTTP_OK || reply.body == null -> BarcodeResult.Unavailable
            else -> parse(barcode, reply.body)
        }
    }

    private fun read(barcode: String): StoredProduct? = cache.readableDatabase.rawQuery(
        "SELECT name, brand, kcal, protein, carbs, fat, serving_grams, fetched_at FROM product WHERE barcode = ?",
        arrayOf(barcode),
    ).use { cursor ->
        if (!cursor.moveToFirst()) return@use null
        val food = Food(
            id = barcode,
            source = FoodSource.OpenFoodFacts,
            name = cursor.getString(0),
            brand = cursor.getString(1),
            per100g = Nutrients(
                cursor.doubleOrNull(2),
                cursor.doubleOrNull(3),
                cursor.doubleOrNull(4),
                cursor.doubleOrNull(5),
            ),
            servingGrams = cursor.intOrNull(6),
        )
        StoredProduct(food, Instant.ofEpochMilli(cursor.getLong(7)))
    }

    private fun store(food: Food) {
        val values = ContentValues().apply {
            put("barcode", food.id)
            put("name", food.name)
            put("brand", food.brand)
            put("kcal", food.per100g.kcal)
            put("protein", food.per100g.protein)
            put("carbs", food.per100g.carbs)
            put("fat", food.per100g.fat)
            put("serving_grams", food.servingGrams)
            put("fetched_at", clock.millis())
        }
        cache.writableDatabase.replaceOrThrow("product", null, values)
    }
}

private class StoredProduct(val food: Food, val fetchedAt: Instant)

/** 8 to 14 digits ending in the GS1 check digit. */
internal fun isValidBarcode(barcode: String): Boolean {
    if (barcode.length !in 8..14 || barcode.any { it !in '0'..'9' }) return false
    val sum = barcode.dropLast(1).reversed()
        .mapIndexed { index, digit -> digit.digitToInt() * if (index % 2 == 0) 3 else 1 }
        .sum()
    return (10 - sum % 10) % 10 == barcode.last().digitToInt()
}

private fun parse(barcode: String, body: String): BarcodeResult {
    val root = try {
        Json.parseToJsonElement(body) as? JsonObject
    } catch (e: SerializationException) {
        null
    } ?: return BarcodeResult.Unavailable
    if (number(root["status"]) == 0.0) return BarcodeResult.NotFound
    val product = root["product"] as? JsonObject ?: return BarcodeResult.NotFound
    val name = text(product["product_name"]) ?: return BarcodeResult.NotFound
    val nutriments = product["nutriments"] as? JsonObject
    return BarcodeResult.Found(
        Food(
            id = barcode,
            source = FoodSource.OpenFoodFacts,
            name = name,
            brand = text(product["brands"]),
            per100g = Nutrients(
                kcal = number(nutriments?.get("energy-kcal_100g"))
                    ?: number(nutriments?.get("energy-kj_100g"))?.let { it / KJ_PER_KCAL },
                protein = number(nutriments?.get("proteins_100g")),
                carbs = number(nutriments?.get("carbohydrates_100g")),
                fat = number(nutriments?.get("fat_100g")),
            ),
            servingGrams = number(product["serving_quantity"])?.roundToInt()?.takeIf { it > 0 },
        ),
    )
}

private fun text(element: JsonElement?): String? =
    (element as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.takeIf { it.isNotEmpty() }

/** Accepts a number written as a string. Anything negative or unreadable counts as unknown. */
private fun number(element: JsonElement?): Double? =
    (element as? JsonPrimitive)?.content?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }

private fun httpGet(url: String, userAgent: String): HttpReply {
    val connection = URI(url).toURL().openConnection() as HttpsURLConnection
    try {
        connection.connectTimeout = TIMEOUT_MILLIS
        connection.readTimeout = TIMEOUT_MILLIS
        connection.setRequestProperty("User-Agent", userAgent)
        connection.setRequestProperty("Accept", "application/json")
        val status = connection.responseCode
        val body = if (status == HttpURLConnection.HTTP_OK) connection.inputStream.use(::readCapped) else null
        return HttpReply(status, body)
    } finally {
        connection.disconnect()
    }
}

private fun readCapped(input: InputStream): String {
    val bytes = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val count = input.read(buffer)
        if (count < 0) return bytes.toString(Charsets.UTF_8.name())
        if (bytes.size() + count > MAX_RESPONSE_BYTES) throw IOException("Response too large")
        bytes.write(buffer, 0, count)
    }
}
