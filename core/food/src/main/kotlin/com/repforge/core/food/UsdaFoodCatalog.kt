package com.repforge.core.food

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.repforge.core.model.Food
import com.repforge.core.model.FoodSource
import com.repforge.core.model.Nutrients
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Equals DATABASE_VERSION in tools/make_foods.py. A new number replaces the copy on the phone. */
internal const val FOOD_DATABASE_VERSION = 2

private const val ASSET = "foods.db"
private const val COPY_PREFIX = "food_usda_"

private val WORD = Regex("[\\p{L}\\p{M}\\p{N}]+")

class UsdaFoodCatalog(private val context: Context) : FoodCatalog {
    private val opening = Mutex()
    private var opened: SQLiteDatabase? = null

    override suspend fun search(query: String, limit: Int): List<Food> = withContext(Dispatchers.IO) {
        val match = matchExpression(query)
        if (match == null || limit <= 0) return@withContext emptyList()
        val words = words(query)
        database().rawQuery(
            "SELECT food.id, food.name, food.kcal, food.protein, food.carbs, food.fat, food.serving_grams " +
                "FROM food_search JOIN food ON food.id = food_search.docid WHERE food_search MATCH ?",
            arrayOf(match),
        ).use { cursor ->
            val matches = generateSequence { if (cursor.moveToNext()) cursor.toFood() else null }.toList()
            val bestFirst = compareBy<Food>(
                { tier(it.name, words) },
                { isProcessed(it.name) },
                { !isPlain(it.name) },
                { it.name.length },
                { it.name },
                { it.id },
            )
            matches.sortedWith(bestFirst).take(limit)
        }
    }

    private suspend fun database(): SQLiteDatabase = opening.withLock {
        opened ?: SQLiteDatabase.openDatabase(
            install().path,
            null,
            SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
        ).also { opened = it }
    }

    /** SQLite cannot read an asset in place, so it is copied out once per version. */
    private fun install(): File {
        val folder = context.noBackupFilesDir
        val target = File(folder, "$COPY_PREFIX$FOOD_DATABASE_VERSION.db")
        if (!target.exists()) {
            // Renaming the finished file means a killed app never leaves half a database behind.
            val partial = File(folder, "${target.name}.tmp")
            context.assets.open(ASSET).use { input -> partial.outputStream().use { input.copyTo(it) } }
            check(partial.renameTo(target)) { "Could not install the food database" }
        }
        folder.listFiles { file -> file.name.startsWith(COPY_PREFIX) && file.name != target.name }
            ?.forEach { it.delete() }
        return target
    }
}

private fun words(text: String): List<String> = WORD.findAll(text.lowercase(Locale.ROOT)).map { it.value }.toList()

/**
 * An FTS query in which every word is a prefix. Only letters and digits survive [words], and in lower case
 * none of them is an operator, so nothing typed can change the meaning of the query.
 */
internal fun matchExpression(query: String): String? =
    words(query).takeIf { it.isNotEmpty() }?.joinToString(" ") { "$it*" }

/** Powders and preserved forms have short names, but someone who types "egg" means the egg. */
private val PROCESSED = setOf("dried", "powder", "powdered", "dehydrated", "pickled")

private fun isProcessed(name: String): Boolean = words(name).any { it in PROCESSED }

/** What follows the food itself in "Egg, whole, raw" or "Rice, cooked" when nothing was done to it. */
private val PLAIN = setOf("", "raw", "whole", "cooked")

private fun isPlain(name: String): Boolean =
    name.substringAfter(',', "").substringBefore(',').trim().lowercase(Locale.ROOT) in PLAIN

/**
 * 0: the typed words are all that stands before the first comma, plurals included ("Bananas, raw" for
 * "banana"). 1: the name begins with them ("Banana chips"). 2: it begins with them mid-word. 3: the rest.
 */
private fun tier(name: String, typed: List<String>): Int {
    val words = words(name)
    val whole = words.size >= typed.size &&
        typed.indices.all { words[it] == typed[it] || words[it] == "${typed[it]}s" || words[it] == "${typed[it]}es" }
    return when {
        whole && words(name.substringBefore(',')).size == typed.size -> 0
        whole -> 1
        words.joinToString(" ").startsWith(typed.joinToString(" ")) -> 2
        else -> 3
    }
}

private fun Cursor.toFood() = Food(
    id = getLong(0).toString(),
    source = FoodSource.Usda,
    name = getString(1),
    brand = null,
    per100g = Nutrients(doubleOrNull(2), doubleOrNull(3), doubleOrNull(4), doubleOrNull(5)),
    servingGrams = intOrNull(6),
)

internal fun Cursor.doubleOrNull(column: Int): Double? = if (isNull(column)) null else getDouble(column)

internal fun Cursor.intOrNull(column: Int): Int? = if (isNull(column)) null else getInt(column)
