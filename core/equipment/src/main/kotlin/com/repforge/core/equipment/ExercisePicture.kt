package com.repforge.core.equipment

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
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
import kotlinx.coroutines.delay

private const val POSE_HOLD_MILLIS = 1_400L

/** The drawn artwork for an exercise, with an optional [startPose] to alternate with [pose]. */
internal data class FigureArt(@DrawableRes val pose: Int, @DrawableRes val startPose: Int? = null)

/**
 * A person doing the exercise on a block of [ground], or the equipment for one the lifter added.
 * When [animate] is true and the exercise has a start pose, the figure alternates between poses.
 */
@Composable
fun ExercisePicture(
    exerciseId: String,
    kind: EquipmentKind,
    modifier: Modifier = Modifier,
    ground: Color = RepForgeTheme.colors.hero,
    animate: Boolean = false,
) {
    val art = figureFor(exerciseId)
    if (art != null) {
        val startPose = art.startPose
        if (animate && startPose != null) {
            var showsEnd by remember(art) { mutableStateOf(true) }
            LaunchedEffect(art) {
                if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
                while (true) {
                    delay(POSE_HOLD_MILLIS)
                    showsEnd = !showsEnd
                }
            }
            Crossfade(
                targetState = if (showsEnd) art.pose else startPose,
                modifier = modifier
                    .carriedOver(figureKey(exerciseId))
                    .fillMaxWidth(),
                animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
                label = "pose",
            ) { pose ->
                Figure(pose, ground, Modifier.fillMaxWidth())
            }
        } else {
            Figure(
                figure = art.pose,
                ground = ground,
                modifier = modifier
                    .carriedOver(figureKey(exerciseId))
                    .fillMaxWidth(),
            )
        }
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
    val art = figureFor(exerciseId)
    if (art != null) {
        Box(
            modifier = modifier
                .size(width = width, height = height)
                .background(ground, RoundedCornerShape(16.dp))
                .padding(horizontal = 4.dp, vertical = 3.dp),
        ) { Figure(art.pose, ground, Modifier.carriedOver(figureKey(exerciseId)).fillMaxSize()) }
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

internal fun figureFor(exerciseId: String): FigureArt? = when (exerciseId) {
    "squat", "front-squat", "goblet-squat" ->
        FigureArt(R.drawable.figure_back_squat, startPose = R.drawable.figure_back_squat_start)

    "bb-lunge", "db-lunge", "split-squat", "step-up" ->
        FigureArt(R.drawable.figure_lunge)

    "dead", "rdl", "sumo-dead", "db-rdl", "good-morning", "pull-through", "bb-shrug", "db-shrug", "back-extension" ->
        FigureArt(R.drawable.figure_deadlift)

    "hip-thrust", "glute-bridge" ->
        FigureArt(R.drawable.figure_hip_thrust)

    "bench", "close-bench", "db-bench", "chest-press", "db-fly", "cable-fly", "pec-deck", "db-pullover" ->
        FigureArt(R.drawable.figure_bench_press)

    "incline", "incline-bench" ->
        FigureArt(R.drawable.figure_incline_press)

    "dip", "push-up" ->
        FigureArt(R.drawable.figure_dip)

    "ohp", "push-press", "db-press", "arnold-press", "machine-press" ->
        FigureArt(R.drawable.figure_overhead_press)

    "raise", "db-raise", "front-raise", "rear-fly" ->
        FigureArt(R.drawable.figure_lateral_raise)

    "push", "db-extension", "cable-extension", "skull-crusher" ->
        FigureArt(R.drawable.figure_triceps_pushdown)

    "pullup", "chin-up", "pulldown", "straight-pulldown" ->
        FigureArt(R.drawable.figure_pull_up)

    "bb-row", "pendlay-row", "tbar-row", "db-row", "chest-row", "inverted-row" ->
        FigureArt(R.drawable.figure_barbell_row)

    "cable-row", "face-pull" ->
        FigureArt(R.drawable.figure_cable_row)

    "curl", "bb-curl", "reverse-curl", "hammer-curl", "incline-curl", "concentration-curl",
    "cable-curl", "preacher-curl", "wrist-curl",
    ->
        FigureArt(R.drawable.figure_dumbbell_curl)

    "legcurl", "seated-leg-curl", "nordic-curl", "leg-extension", "leg-press",
    "calf-raise", "hip-abduction", "glute-kickback",
    ->
        FigureArt(R.drawable.figure_leg_curl)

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
