package com.repforge.core.sound

import android.content.Intent
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit

private const val EXERCISE = "exercise"
private const val GRAMS = "grams"
private const val UNIT = "unit"
private const val REPS = "reps"
private const val SETS_DONE = "sets_done"
private const val SETS = "sets"

internal fun Intent.putCard(card: SetCard): Intent = putExtra(EXERCISE, card.exercise)
    .putExtra(GRAMS, card.weight.grams)
    .putExtra(UNIT, card.unit.name)
    .putExtra(REPS, card.reps)
    .putExtra(SETS_DONE, card.setsDone)
    .putExtra(SETS, card.sets)

internal fun Intent.setCard(): SetCard? {
    val exercise = getStringExtra(EXERCISE) ?: return null
    val unit = WeightUnit.entries.find { it.name == getStringExtra(UNIT) } ?: return null
    return SetCard(
        exercise = exercise,
        weight = Weight(getIntExtra(GRAMS, 0)),
        unit = unit,
        reps = getIntExtra(REPS, 0),
        setsDone = getIntExtra(SETS_DONE, 0),
        sets = getIntExtra(SETS, 0),
    )
}
