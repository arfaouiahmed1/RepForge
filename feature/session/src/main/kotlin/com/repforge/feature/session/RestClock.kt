package com.repforge.feature.session

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.repforge.core.designsystem.component.BigNumber

private const val LAST_SECONDS = 3L
private const val PULSE = 1.12f
private const val FULL_TURN = 360f
private const val TURN_MILLIS = 60_000

/** How much of the shape's width the digits may take, so that they stay inside its points. */
private const val TEXT_SHARE = 0.66f

/**
 * The time left, on a shape that says how urgent it is: a calm circle when the rest begins, sharp points
 * as it runs out, and a beat for each of the last seconds. [progress] runs from 0 to 1.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RestClock(
    time: String,
    secondsLeft: Long,
    progress: () -> Float,
    ticks: Boolean,
    shapeColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    val stages = remember {
        listOf(
            Morph(MaterialShapes.Circle, MaterialShapes.Cookie12Sided),
            Morph(MaterialShapes.Cookie12Sided, MaterialShapes.SoftBurst),
        )
    }
    val path = remember { Path() }
    val turn by rememberInfiniteTransition(label = "turn").animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(TURN_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "turn",
    )
    val pulse = remember { Animatable(1f) }
    val beat = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(secondsLeft) {
        if (secondsLeft in 1..LAST_SECONDS) {
            if (ticks) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            pulse.snapTo(PULSE)
            pulse.animateTo(1f, beat)
        }
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = min(maxWidth, maxHeight)
        Box(Modifier.size(side), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val at = progress().coerceIn(0f, 1f) * stages.size
                val stage = at.toInt().coerceAtMost(stages.lastIndex)
                stages[stage].into(path, at - stage, size.minDimension)
                // Room for the beat, which grows past the resting size.
                scale(pulse.value / PULSE) {
                    rotate(turn) {
                        translate((size.width - size.minDimension) / 2, (size.height - size.minDimension) / 2) {
                            drawPath(path, shapeColor)
                        }
                    }
                }
            }
            BigNumber(
                text = time,
                maxSize = 160.sp,
                modifier = Modifier.width(side * TEXT_SHARE),
                color = textColor,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Writes the outline at [progress] into [path]. Material's shapes fit a square of 1 by 1. */
private fun Morph.into(path: Path, progress: Float, side: Float) {
    path.rewind()
    asCubics(progress).forEachIndexed { index, cubic ->
        if (index == 0) path.moveTo(cubic.anchor0X * side, cubic.anchor0Y * side)
        path.cubicTo(
            cubic.control0X * side,
            cubic.control0Y * side,
            cubic.control1X * side,
            cubic.control1Y * side,
            cubic.anchor1X * side,
            cubic.anchor1Y * side,
        )
    }
    path.close()
}
