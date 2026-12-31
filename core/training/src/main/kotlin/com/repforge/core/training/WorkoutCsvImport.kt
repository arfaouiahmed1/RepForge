package com.repforge.core.training

import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/** One row imported from a Strong or Hevy CSV export. */
data class ImportedSet(
    val date: LocalDate,
    val workoutName: String,
    val exerciseName: String,
    val setOrder: Int,
    val type: SetType,
    val weight: Weight,
    val unit: WeightUnit,
    val reps: Int,
    val rpe: Double?,
)

enum class CsvSource { Strong, Hevy }

data class CsvImportResult(val source: CsvSource, val sets: List<ImportedSet>, val skippedRows: List<String>)

private val IsoDateTime = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
private val HevyDateTime = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")
private val WeightColumns = listOf(
    "weight",
    "weight_kg",
    "weight (kg)",
    "weight_lbs",
    "weight_lb",
    "weight (lbs)",
    "weight (lb)",
)
private val WeightUnitSuffix = Regex("""\s*(?:kgs?|lbs?)\s*$""", RegexOption.IGNORE_CASE)

/**
 * Parses a Strong or Hevy workout export CSV into plain [ImportedSet] rows.
 * Malformed rows are recorded in [CsvImportResult.skippedRows] instead of aborting the whole import.
 * [defaultUnit] applies when a bare `Weight` column has no explicit unit in the header or cell.
 */
fun parseWorkoutCsv(csv: String, defaultUnit: WeightUnit = WeightUnit.Kilograms): CsvImportResult? {
    val lines = csv.removePrefix("\uFEFF").lineSequence().map { it.trimEnd('\r') }.filter { it.isNotBlank() }.toList()
    if (lines.isEmpty()) return null
    val header = splitCsvLine(lines.first()).map { it.trim().lowercase() }
    val source = detectSource(header) ?: return null
    val weightColumn = WeightColumns.firstOrNull { it in header }
    val sets = mutableListOf<ImportedSet>()
    val skipped = mutableListOf<String>()

    fun column(row: List<String>, vararg names: String): String {
        val index = names.firstNotNullOfOrNull { name -> header.indexOf(name).takeIf { it >= 0 } } ?: return ""
        return row.getOrNull(index)?.trim().orEmpty()
    }

    for ((index, line) in lines.drop(1).withIndex()) {
        val row = splitCsvLine(line)
        val rawDate = column(row, "date", "start_time")
        val date = parseDate(rawDate)
        val exercise = column(row, "exercise name", "exercise_title")
        val rawReps = column(row, "reps")
        val reps = rawReps.toDoubleOrNull()?.toInt()
        val rawWeight = if (weightColumn != null) column(row, weightColumn) else ""
        val weightValue = parseWeightValue(rawWeight)
        val unit = detectUnit(weightColumn, rawWeight, defaultUnit)

        if (date == null || exercise.isBlank() || reps == null || reps <= 0 || weightValue == null || weightValue < 0) {
            skipped.add("Row ${index + 2}: could not read '$exercise' on '$rawDate'")
            continue
        }
        val workoutName = column(row, "workout name", "title").ifBlank { "Workout" }
        val order = column(row, "set order", "set_index").toIntOrNull() ?: (sets.size + 1)
        val setType = parseSetType(column(row, "set type", "set_type"), column(row, "set order"))
        val rpe = column(row, "rpe").toDoubleOrNull()

        sets.add(
            ImportedSet(
                date = date,
                workoutName = workoutName,
                exerciseName = exercise,
                setOrder = order,
                type = setType,
                weight = Weight.of(weightValue, unit),
                unit = unit,
                reps = reps,
                rpe = rpe,
            ),
        )
    }
    return CsvImportResult(source, sets, skipped)
}

private fun detectSource(header: List<String>): CsvSource? = when {
    "exercise_title" in header && "start_time" in header -> CsvSource.Hevy
    "exercise name" in header && "workout name" in header -> CsvSource.Strong
    else -> null
}

private fun parseWeightValue(rawWeight: String): Double? =
    rawWeight.trim().replace(WeightUnitSuffix, "").toDoubleOrNull()?.takeIf { it.isFinite() }

private fun detectUnit(weightColumn: String?, rawWeight: String, defaultUnit: WeightUnit): WeightUnit = when {
    weightColumn != null && "lb" in weightColumn -> WeightUnit.Pounds
    weightColumn != null && "kg" in weightColumn -> WeightUnit.Kilograms
    rawWeight.contains("lb", ignoreCase = true) -> WeightUnit.Pounds
    rawWeight.contains("kg", ignoreCase = true) -> WeightUnit.Kilograms
    else -> defaultUnit
}

private fun parseDate(raw: String): LocalDate? {
    val clean = raw.trim()
    if (clean.isEmpty()) return null
    return try {
        LocalDateTime.parse(clean, IsoDateTime).toLocalDate()
    } catch (_: DateTimeParseException) {
        try {
            LocalDateTime.parse(clean, HevyDateTime).toLocalDate()
        } catch (_: DateTimeParseException) {
            try {
                LocalDate.parse(clean.take(10))
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }
}

private fun parseSetType(rawType: String, rawOrder: String): SetType {
    val token = rawType.ifBlank { rawOrder }.trim().lowercase()
    return when {
        token == "w" || token.contains("warm") -> SetType.WarmUp
        token == "d" || token.contains("drop") -> SetType.Drop
        token == "f" || token.contains("fail") -> SetType.Failure
        else -> SetType.Working
    }
}

/** Handles quoted commas and escaped double quotes (""). */
internal fun splitCsvLine(line: String): List<String> {
    val cells = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < line.length) {
        val ch = line[i]
        when {
            ch == '"' && inQuotes && line.getOrNull(i + 1) == '"' -> {
                current.append('"')
                i++
            }

            ch == '"' -> inQuotes = !inQuotes

            ch == ',' && !inQuotes -> {
                cells.add(current.toString())
                current.setLength(0)
            }

            else -> current.append(ch)
        }
        i++
    }
    cells.add(current.toString())
    return cells
}
