package com.repforge.core.designsystem.icon

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp

/** Destinations that have a drawn navigation icon. */
enum class RepForgeNavIcon { TODAY, PLAN, PROGRESS, LAB, PROFILE }

/**
 * Navigation icons drawn on a Canvas so they can be tinted and can change shape when selected
 * (thicker stroke, extra detail, a slow idle scale). Only the selected icon animates.
 */
// Repeating ambient motion needs a duration-based spec; springs cannot reverse-repeat.
private val AmbientEasing = CubicBezierEasing(0.34f, 0.80f, 0.34f, 1.0f)

@Composable
fun RepForgeNavIconView(icon: RepForgeNavIcon, selected: Boolean, color: Color, modifier: Modifier = Modifier) {
    val idle = if (selected) {
        rememberInfiniteTransition(label = "iconIdle").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(1600, easing = AmbientEasing),
                RepeatMode.Reverse,
            ),
            label = "idle",
        )
    } else {
        null
    }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "iconScale",
    )
    Canvas(modifier = modifier.size(24.dp)) {
        val s = scale + (idle?.value ?: 0f) * 0.04f
        withTransform({ scale(s, s, center) }) {
            val stroke = (if (selected) 2.6f else 2f).dp.toPx()
            when (icon) {
                RepForgeNavIcon.TODAY -> drawToday(color, selected, stroke)
                RepForgeNavIcon.PLAN -> drawPlan(color, selected, stroke)
                RepForgeNavIcon.PROGRESS -> drawProgress(color, stroke)
                RepForgeNavIcon.LAB -> drawLab(color, selected, stroke)
                RepForgeNavIcon.PROFILE -> drawProfile(color, selected, stroke)
            }
        }
    }
}

private fun DrawScope.at(x: Float, y: Float) = Offset(size.width * x, size.height * y)

private fun DrawScope.drawToday(color: Color, selected: Boolean, stroke: Float) {
    val w = size.width
    drawRoundRect(
        color = color,
        topLeft = at(0.15f, 0.22f),
        size = Size(w * 0.70f, size.height * 0.62f),
        cornerRadius = CornerRadius(w * 0.12f),
        style = Stroke(stroke),
    )
    drawLine(color, at(0.15f, 0.38f), at(0.85f, 0.38f), strokeWidth = stroke)
    drawCircle(color, radius = 1.5.dp.toPx(), center = at(0.33f, 0.20f))
    drawCircle(color, radius = 1.5.dp.toPx(), center = at(0.67f, 0.20f))
    if (selected) {
        drawCircle(color, radius = w * 0.10f, center = at(0.5f, 0.60f), style = Stroke(stroke))
        drawLine(color, at(0.5f, 0.46f), at(0.5f, 0.40f), strokeWidth = stroke)
    }
}

private fun DrawScope.drawPlan(color: Color, selected: Boolean, stroke: Float) {
    val w = size.width
    val h = size.height
    val corner = CornerRadius(w * 0.08f)
    drawRoundRect(color, at(0.20f, 0.18f), Size(w * 0.60f, h * 0.18f), corner, style = Stroke(stroke))
    drawRoundRect(color, at(0.15f, 0.40f), Size(w * 0.70f, h * 0.18f), corner, style = Stroke(stroke))
    drawRoundRect(color, at(0.20f, 0.62f), Size(w * 0.60f, h * 0.18f), corner, style = Stroke(stroke))
    if (selected) {
        val check = Path().apply {
            moveTo(w * 0.38f, h * 0.50f)
            lineTo(w * 0.46f, h * 0.56f)
            lineTo(w * 0.64f, h * 0.44f)
        }
        drawPath(check, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawProgress(color: Color, stroke: Float) {
    drawLine(color, at(0.12f, 0.78f), at(0.88f, 0.78f), strokeWidth = stroke)
    drawLine(color, at(0.12f, 0.78f), at(0.12f, 0.18f), strokeWidth = stroke)
    val points = listOf(
        at(0.18f, 0.62f),
        at(0.32f, 0.52f),
        at(0.46f, 0.58f),
        at(0.60f, 0.36f),
        at(0.74f, 0.42f),
        at(0.86f, 0.28f),
    )
    val line = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(line, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    listOf(points[0], points[2], points[4], points[5]).forEach { drawCircle(color, 1.25.dp.toPx(), it) }
}

private fun DrawScope.drawLab(color: Color, selected: Boolean, stroke: Float) {
    val w = size.width
    val h = size.height
    val beaker = Path().apply {
        moveTo(w * 0.28f, h * 0.18f)
        lineTo(w * 0.72f, h * 0.18f)
        lineTo(w * 0.80f, h * 0.82f)
        lineTo(w * 0.20f, h * 0.82f)
        close()
    }
    drawPath(beaker, color, style = Stroke(stroke))
    drawLine(color, at(0.20f, 0.18f), at(0.80f, 0.18f), strokeWidth = stroke)
    drawRoundRect(
        color = color.copy(alpha = 0.28f),
        topLeft = at(0.26f, 0.55f),
        size = Size(w * 0.48f, h * 0.20f),
        cornerRadius = CornerRadius(2.dp.toPx()),
    )
    if (selected) {
        drawCircle(color, 1.1.dp.toPx(), at(0.48f, 0.48f))
        drawCircle(color, 0.9.dp.toPx(), at(0.58f, 0.40f))
        drawCircle(color, 0.75.dp.toPx(), at(0.42f, 0.36f))
    }
}

private fun DrawScope.drawProfile(color: Color, selected: Boolean, stroke: Float) {
    val w = size.width
    val h = size.height
    drawCircle(color, radius = w * 0.18f, center = at(0.5f, 0.34f), style = Stroke(stroke))
    val shoulders = Path().apply {
        moveTo(w * 0.18f, h * 0.84f)
        cubicTo(w * 0.18f, h * 0.60f, w * 0.30f, h * 0.52f, w * 0.50f, h * 0.52f)
        cubicTo(w * 0.70f, h * 0.52f, w * 0.82f, h * 0.60f, w * 0.82f, h * 0.84f)
    }
    drawPath(shoulders, color, style = Stroke(stroke, cap = StrokeCap.Round))
    if (selected) drawCircle(color, 1.6.dp.toPx(), at(0.70f, 0.22f))
}
