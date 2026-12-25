package com.repforge.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val FULL_TURN = 360f
private const val GAP = 10f

/** Shares of the ball's width. */
private const val RING = 0.46f
private const val BODY = 0.35f
private const val BUMP = 0.036f
private const val RING_WIDTH = 0.05f

/** How far the ball rolls for one rep more. */
private const val ROLL = 24f

/**
 * A set at a glance: one bump and one count per rep, and around it one arc per set, filled once done. It
 * rolls a little when the reps change. [description] is what a screen reader says for all of it.
 */
@Composable
fun RepBall(
    reps: Int,
    sets: Int,
    setsDone: Int,
    description: String,
    numberSize: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val roll by animateFloatAsState(reps * ROLL, spec, label = "roll")
    Box(
        modifier = modifier
            .describedAs(description)
            .aspectRatio(1f)
            .drawBehind {
                drawBall(reps, sets, setsDone, color, roll)
            },
        contentAlignment = Alignment.Center,
    ) {
        BigNumber(
            text = reps.toString(),
            maxSize = numberSize,
            modifier = Modifier.fillMaxWidth(BODY * 1.6f),
            color = contentColor,
            textAlign = TextAlign.Center,
        )
    }
}

internal fun DrawScope.drawBall(reps: Int, sets: Int, setsDone: Int, color: Color, roll: Float = reps * ROLL) {
    drawSets(sets, setsDone, color)
    rotate(roll) { drawPath(ballPath(reps), color) }
}

private fun DrawScope.drawSets(sets: Int, done: Int, color: Color) {
    if (sets < 1) return
    val radius = size.width * RING
    val share = FULL_TURN / sets
    val gap = if (sets == 1) 0f else GAP
    repeat(sets) { index ->
        drawArc(
            color = if (index < done) color else color.copy(alpha = 0.28f),
            startAngle = -90f + index * share + gap / 2,
            sweepAngle = share - gap,
            useCenter = false,
            topLeft = center - Offset(radius, radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(size.width * RING_WIDTH, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.ballPath(bumps: Int) = Path().apply {
    for (degrees in 0 until FULL_TURN.toInt() step 3) {
        val angle = degrees * PI.toFloat() / 180
        val radius = size.width * (BODY + BUMP * cos(bumps * angle))
        val x = center.x + radius * cos(angle)
        val y = center.y + radius * sin(angle)
        if (degrees == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
