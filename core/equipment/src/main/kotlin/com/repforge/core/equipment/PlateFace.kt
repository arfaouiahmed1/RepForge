package com.repforge.core.equipment

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import com.repforge.core.designsystem.theme.SteelColors
import com.repforge.core.designsystem.theme.numberStyle
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format

/** Shares of the plate's radius. */
private const val RIM = 0.92f
private const val NUMBER_RING = 0.63f
private const val HUB = 0.3f
private const val HOLE = 0.14f

/**
 * A plate seen from the front. [size] is for the largest one; smaller plates come out smaller, though less
 * than in life so that the number stays readable. Says nothing to a screen reader.
 */
@Composable
fun PlateFace(plate: Weight, unit: WeightUnit, size: Dp, modifier: Modifier = Modifier) {
    val disc = discFor(plate)
    val measurer = rememberTextMeasurer()
    Canvas(
        modifier
            .clearAndSetSemantics {}
            .size(size * (0.5f + 0.5f * disc.height)),
    ) {
        val radius = this.size.minDimension / 2
        val text = plate.format(unit)
        // Room between the hub and the rim; long numbers such as 1.25 have to be smaller.
        val textSize = radius * if (text.length > 2) 0.4f else 0.46f
        drawPlate(disc, radius)
        val number = measurer.measure(text, numberStyle(textSize.toSp()), maxLines = 1, softWrap = false)
        drawNumber(number, disc.ink, radius)
        if (disc.isLarge) rotate(180f) { drawNumber(number, disc.ink, radius) }
    }
}

private fun DrawScope.drawPlate(disc: Disc, radius: Float) {
    drawCircle(disc.color, radius)
    drawCircle(Color.Black.copy(alpha = 0.2f), radius)
    drawCircle(disc.color, radius * RIM)
    drawArc(Color.White.copy(alpha = 0.45f), 195f, 60f, radius * 0.82f, radius * 0.06f)
    if (disc.isLarge) {
        listOf(0f, 180f).forEach { side ->
            drawArc(Color.Black.copy(alpha = 0.36f), side - 27f, 54f, radius * 0.58f, radius * 0.17f)
        }
    }
    drawCircle(Color.Black.copy(alpha = 0.16f), radius * 0.4f)
    drawCircle(SteelColors.Shaft, radius * HUB)
    drawCircle(SteelColors.Shine, radius * HUB * 0.86f)
    drawCircle(Color.Black.copy(alpha = 0.88f), radius * HOLE)
}

private fun DrawScope.drawArc(color: Color, start: Float, sweep: Float, radius: Float, width: Float) = drawArc(
    color = color,
    startAngle = start,
    sweepAngle = sweep,
    useCenter = false,
    topLeft = center - Offset(radius, radius),
    size = Size(radius * 2, radius * 2),
    style = Stroke(width, cap = StrokeCap.Round),
)

/** At twelve o'clock, halfway between hub and rim. */
private fun DrawScope.drawNumber(number: TextLayoutResult, ink: Color, radius: Float) = drawText(
    textLayoutResult = number,
    color = ink,
    topLeft = Offset(
        x = center.x - number.size.width / 2f,
        y = center.y - radius * NUMBER_RING - number.size.height / 2f,
    ),
)
