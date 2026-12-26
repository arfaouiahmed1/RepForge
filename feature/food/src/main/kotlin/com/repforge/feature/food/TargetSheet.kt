package com.repforge.feature.food

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.NumberStepper
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.designsystem.component.SwitchRow
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.component.describedAs
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.FoodTarget
import com.repforge.core.model.Weight
import java.text.NumberFormat
import java.time.LocalDate
import kotlin.math.abs

private const val KCAL_STEP = 50
private const val GRAM_STEP = 5
private const val START_KCAL = 2_000

// Common starting points for people who lift. The lifter sees them only after pressing plus.
private const val START_PROTEIN_PER_KG = 1.6
private const val START_FAT_PER_KG = 0.8

private val KcalRange = 0..9_999
private val GramRange = 0..999
private val Bands = listOf(3, FoodTarget.DEFAULT_BAND_PERCENT, 10)

/** Calories first, then what they are made of. Carbs take what protein and fat leave until they are typed. */
@Composable
internal fun TargetSheet(
    target: FoodTarget?,
    bodyWeight: Weight?,
    today: LocalDate,
    onSave: (FoodTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    var kcalText by rememberSaveable { mutableStateOf(target?.kcal?.toString().orEmpty()) }
    var proteinText by rememberSaveable { mutableStateOf(target?.protein?.toString().orEmpty()) }
    var fatText by rememberSaveable { mutableStateOf(target?.fat?.toString().orEmpty()) }
    var ownCarbs by rememberSaveable { mutableStateOf(target?.ownCarbs()?.toString()) }
    var tracksAll by rememberSaveable { mutableStateOf(target == null || target.carbs != null || target.fat != null) }
    var band by rememberSaveable { mutableIntStateOf(target?.bandPercent ?: FoodTarget.DEFAULT_BAND_PERCENT) }

    val kcal = kcalText.toIntOrNull() ?: 0
    val protein = proteinText.toIntOrNull() ?: 0
    val fat = fatText.toIntOrNull()
    val carbsText = ownCarbs ?: carbsFor(kcal, protein, fat ?: 0).toString().takeIf { kcal > 0 }.orEmpty()
    val carbs = carbsText.toIntOrNull()
    val edited = FoodTarget(
        validFrom = today,
        kcal = kcal,
        protein = protein,
        // Without fat, the rest is not all carbs.
        carbs = carbs.takeIf { tracksAll && (fat != null || ownCarbs != null) },
        fat = fat.takeIf { tracksAll },
        bandPercent = band,
    )
    Sheet(
        title = stringResource(R.string.food_target),
        onDismiss = onDismiss,
        action = { close ->
            ActionButton(
                text = stringResource(R.string.food_save),
                onClick = {
                    onSave(edited)
                    close()
                },
                height = 64.dp,
                enabled = kcal > 0,
            )
        },
    ) {
        Calories(kcalText, onChange = { kcalText = it })
        if (tracksAll) MacroBar(kcal, MacroGrams(protein, carbs ?: 0, fat ?: 0))
        SegmentedColumn {
            val count = if (tracksAll) 4 else 2
            GramRow(
                index = 0,
                count = count,
                name = stringResource(R.string.food_protein),
                supporting = perKgText(protein, bodyWeight) ?: stringResource(R.string.food_at_least),
                color = RepForgeTheme.colors.protein,
                text = proteinText,
                onChange = { proteinText = it },
                startAt = startingGrams(START_PROTEIN_PER_KG, bodyWeight, GRAM_STEP),
            )
            if (tracksAll) {
                GramRow(
                    index = 1,
                    count = count,
                    name = stringResource(R.string.food_fat),
                    supporting = perKgText(fat ?: 0, bodyWeight) ?: stringResource(R.string.food_at_least),
                    color = RepForgeTheme.colors.fat,
                    text = fatText,
                    onChange = { fatText = it },
                    startAt = startingGrams(START_FAT_PER_KG, bodyWeight, GRAM_STEP),
                )
                GramRow(
                    index = 2,
                    count = count,
                    name = stringResource(R.string.food_carbs),
                    supporting = stringResource(
                        if (ownCarbs == null) R.string.food_carbs_fill else R.string.food_carbs_own,
                    ),
                    color = RepForgeTheme.colors.carbs,
                    text = carbsText,
                    onChange = { ownCarbs = it },
                    startAt = 0,
                    below = {
                        if (ownCarbs != null) {
                            TextAction(stringResource(R.string.food_carbs_refill), onClick = { ownCarbs = null })
                        }
                    },
                )
            }
            SwitchRow(
                index = count - 1,
                count = count,
                title = stringResource(R.string.food_track_all),
                checked = tracksAll,
                onCheckedChange = { tracksAll = it },
                supporting = stringResource(R.string.food_track_all_detail),
            )
        }
        Text(stringResource(R.string.food_band), style = MaterialTheme.typography.titleMedium)
        ChoiceRow(
            options = Bands,
            selected = band,
            onSelect = { band = it },
            label = { stringResource(R.string.food_band_percent, it) },
        )
        if (kcal > 0) {
            Text(stringResource(R.string.food_band_range, edited.kcalRange.first, edited.kcalRange.last))
        }
        Text(text = stringResource(R.string.food_target_hint), style = MaterialTheme.typography.bodySmall)
    }
}

/** Null when the carbs are just what the rest leaves. */
private fun FoodTarget.ownCarbs(): Int? =
    carbs?.takeIf { it != carbsFor(kcal, protein, fat ?: 0) || fat == null }

@Composable
private fun Calories(text: String, onChange: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        NumberStepper(
            text = text,
            onTextChange = onChange,
            label = stringResource(R.string.food_calories),
            lessLabel = stringResource(R.string.food_fewer_kcal, KCAL_STEP),
            moreLabel = stringResource(R.string.food_more_kcal, KCAL_STEP),
            step = KCAL_STEP,
            range = KcalRange,
            style = MaterialTheme.typography.displayMedium,
            startAt = START_KCAL,
        )
        Text(text = stringResource(R.string.food_kcal_a_day), style = MaterialTheme.typography.titleMedium)
    }
}

/** What the calories are made of, and in words how that compares with [kcal]. */
@Composable
private fun MacroBar(kcal: Int, macros: MacroGrams) {
    if (kcal == 0 || macros.kcal == 0) return
    val colors = RepForgeTheme.colors
    val parts = listOf(
        macros.proteinKcal to colors.protein,
        macros.fatKcal to colors.fat,
        macros.carbsKcal to colors.carbs,
    )
    val open = kcal - macros.kcal
    val summary = when {
        isFilledBy(kcal, macros) -> stringResource(R.string.food_sum_exact, macros.kcal)
        open > 0 -> stringResource(R.string.food_sum_under, macros.kcal, open)
        else -> stringResource(R.string.food_sum_over, macros.kcal, abs(open))
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .describedAs(summary),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            parts.filter { (share, _) -> share > 0 }.forEach { (share, color) ->
                Box(
                    Modifier
                        .weight(share.toFloat())
                        .fillMaxHeight()
                        .background(color),
                )
            }
            if (open > 0) Box(Modifier.weight(open.toFloat()))
        }
        Text(text = summary, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun GramRow(
    index: Int,
    count: Int,
    name: String,
    supporting: String,
    color: Color,
    text: String,
    onChange: (String) -> Unit,
    startAt: Int,
    below: @Composable () -> Unit = {},
) {
    SegmentedRow(
        index = index,
        count = count,
        title = name,
        supporting = supporting,
        leading = {
            Box(
                Modifier
                    .size(14.dp)
                    .background(color, CircleShape),
            )
        },
        trailing = {
            NumberStepper(
                text = text,
                onTextChange = onChange,
                label = name,
                lessLabel = stringResource(R.string.food_less_of, name),
                moreLabel = stringResource(R.string.food_more_of, name),
                step = GRAM_STEP,
                range = GramRange,
                unit = stringResource(R.string.food_gram_unit),
                startAt = startAt,
            )
        },
        below = below,
    )
}

@Composable
private fun perKgText(grams: Int, bodyWeight: Weight?): String? {
    if (bodyWeight == null || grams == 0) return null
    val format = NumberFormat.getNumberInstance(LocalLocale.current.platformLocale).apply { maximumFractionDigits = 1 }
    return stringResource(R.string.food_per_kg, format.format(perKilogram(grams, bodyWeight)))
}
