package com.repforge.feature.you

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ForgeNumberField
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.designsystem.component.parseAmount
import com.repforge.core.equipment.mediumText
import com.repforge.core.equipment.unitName
import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

private const val MAX_BODY_WEIGHT = 1000.0

/** Starts from the [last] weigh-in, and asks once more when the new one is far from it. */
@Composable
internal fun WeighInSheet(unit: WeightUnit, last: BodyWeightEntry?, onSave: (Weight) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(last?.weight?.format(unit).orEmpty()) }
    var isAsking by rememberSaveable { mutableStateOf(false) }
    val weight = parseAmount(text)?.takeIf { it > 0 && it < MAX_BODY_WEIGHT }?.let { Weight.of(it, unit) }
    val lastText = last?.let {
        stringResource(
            R.string.you_last_weight,
            it.weight.format(unit),
            unitName(unit),
            it.measuredAt.atZone(ZoneId.systemDefault()).toLocalDate().mediumText(),
        )
    }
    Sheet(
        title = stringResource(R.string.you_log_weight),
        onDismiss = onDismiss,
        action = { close ->
            ActionButton(
                text = stringResource(if (isAsking) R.string.you_save_anyway else R.string.you_save),
                onClick = {
                    if (weight != null) {
                        if (!isAsking && last != null && isBigJump(last, weight, Instant.now())) {
                            isAsking = true
                        } else {
                            onSave(weight)
                            close()
                        }
                    }
                },
                height = 64.dp,
                enabled = weight != null,
            )
        },
    ) {
        ForgeNumberField(
            text = text,
            onTextChange = {
                text = it
                isAsking = false
            },
            label = stringResource(R.string.you_body_weight),
            unit = unitName(unit),
            supporting = lastText,
            problem = stringResource(R.string.you_weight_wrong).takeIf { text.isNotBlank() && weight == null },
        )
        if (isAsking) {
            Text(
                text = stringResource(R.string.you_big_jump),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

/** True when nobody changes that much in the time since [last], so a digit is probably wrong. */
internal fun isBigJump(last: BodyWeightEntry, weight: Weight, at: Instant): Boolean {
    val weeks = Duration.between(last.measuredAt, at).toDays().coerceAtLeast(0) / 7.0
    val share = (USUAL_SWING + weeks * FASTEST_WEEKLY_CHANGE).coerceAtMost(LARGEST_CHANGE)
    return abs(weight.grams - last.weight.grams) > last.weight.grams * share
}

/** Water and food alone move the scale by a few percent. */
private const val USUAL_SWING = 0.04
private const val FASTEST_WEEKLY_CHANGE = 0.015
private const val LARGEST_CHANGE = 0.25
