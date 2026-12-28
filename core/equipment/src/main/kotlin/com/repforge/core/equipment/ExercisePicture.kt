package com.repforge.core.equipment

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.motion.carriedOver
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Gym
import com.repforge.core.model.PlatePair
import com.repforge.core.model.Weight

/** A person doing the exercise on a block of [ground], or the equipment for one the lifter added. */
@Composable
fun ExercisePicture(
    exerciseId: String,
    kind: EquipmentKind,
    modifier: Modifier = Modifier,
    ground: Color = RepForgeTheme.colors.hero,
) {
    val figure = figureFor(exerciseId)
    if (figure != null) {
        Figure(figure, ground, modifier.carriedOver(figureKey(exerciseId)).fillMaxWidth())
    } else {
        EquipmentThumbnail(
            kind = kind,
            weight = sampleWeight(kind),
            perSide = SamplePlates,
            gym = SampleGym,
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(2f)
                .padding(vertical = 12.dp),
        )
    }
}

/** [ExercisePicture] for the end of a list row. */
@Composable
fun ExerciseThumbnail(
    exerciseId: String,
    kind: EquipmentKind,
    modifier: Modifier = Modifier,
    width: Dp = 92.dp,
    height: Dp = 60.dp,
) {
    val ground = RepForgeTheme.colors.hero
    val figure = figureFor(exerciseId)
    if (figure != null) {
        Box(
            modifier = modifier
                .size(width = width, height = height)
                .background(ground, RoundedCornerShape(16.dp))
                .padding(horizontal = 4.dp, vertical = 3.dp),
        ) { Figure(figure, ground, Modifier.carriedOver(figureKey(exerciseId)).fillMaxSize()) }
    } else {
        EquipmentThumbnail(kind, sampleWeight(kind), SamplePlates, SampleGym, modifier.size(width, height))
    }
}

private fun figureKey(exerciseId: String) = "figure-$exerciseId"

@Composable
private fun Figure(@DrawableRes figure: Int, ground: Color, modifier: Modifier = Modifier) {
    val drawn = ImageVector.vectorResource(figure)
    val colors = RepForgeTheme.colors
    val coloured = remember(drawn, colors, ground) { drawn.recoloured(figureColors(colors, ground)) }
    Image(painter = rememberVectorPainter(coloured), contentDescription = null, modifier = modifier)
}

private fun figureFor(exerciseId: String): Int? = when (exerciseId) {
    "bench" -> R.drawable.figure_bench_press
    "ohp" -> R.drawable.figure_overhead_press
    "incline" -> R.drawable.figure_incline_press
    "raise" -> R.drawable.figure_lateral_raise
    "push" -> R.drawable.figure_triceps_pushdown
    "dead" -> R.drawable.figure_deadlift
    "pullup" -> R.drawable.figure_pull_up
    "curl" -> R.drawable.figure_dumbbell_curl
    "squat" -> R.drawable.figure_back_squat
    "legcurl" -> R.drawable.figure_leg_curl
    else -> null
}

/** Shapes the drawings where no real weight is meant; nothing prints these numbers. */
fun sampleWeight(kind: EquipmentKind): Weight = when (kind) {
    EquipmentKind.Barbell -> Weight.kg(100.0)
    EquipmentKind.Dumbbell -> Weight.kg(30.0)
    EquipmentKind.Stack -> Weight.kg(40.0)
    EquipmentKind.BodyWeight -> Weight.kg(10.0)
}

val SamplePlates: List<Weight> = listOf(Weight.kg(25.0), Weight.kg(15.0))

val SampleGym = Gym(
    bar = Weight.kg(20.0),
    plates = listOf(PlatePair(Weight.kg(25.0), 1), PlatePair(Weight.kg(15.0), 1)),
    dumbbells = listOf(Weight.kg(30.0)),
    stackStep = Weight.kg(5.0),
    stackMax = Weight.kg(100.0),
    stackAddOn = null,
)
