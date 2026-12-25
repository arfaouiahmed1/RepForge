package com.repforge.core.equipment

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.describedAs
import com.repforge.core.designsystem.theme.RepForgeColors
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.designsystem.theme.SteelColors
import com.repforge.core.designsystem.theme.numberStyle
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format

private const val KG_FOR_FULL_SIZE = 75f

/** A hex dumbbell with its weight on both heads. It grows as the weight goes up. */
@Composable
fun Dumbbell(weight: Weight, unit: WeightUnit, contentDescription: String, modifier: Modifier = Modifier) {
    val colors = RepForgeTheme.colors
    val measurer = rememberTextMeasurer()
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val growth by animateFloatAsState(growthFor(weight), spec, label = "growth")
    Canvas(modifier.describedAs(contentDescription)) {
        drawDumbbell(growth, colors)
        val head = headSize(growth)
        listOf(-1, 1).forEach { side -> drawLabel(weight.format(unit), head, side, measurer) }
    }
}

private fun growthFor(weight: Weight) = (0.42f + weight.grams / 1000f / KG_FOR_FULL_SIZE).coerceAtMost(1f)

private fun DrawScope.headSize(growth: Float) =
    Size(size.width * 0.27f * (0.62f + growth * 0.4f), size.height * 0.92f * growth)

private fun DrawScope.headLeft(side: Int, head: Size): Float {
    val gap = size.width * 0.3f
    return if (side < 0) center.x - gap / 2 - head.width else center.x + gap / 2
}

private fun DrawScope.drawLabel(text: String, head: Size, side: Int, measurer: TextMeasurer) {
    val base = numberStyle((head.width * 0.5f).toSp())
    val wide = measurer.measure(text, base, maxLines = 1, softWrap = false)
    val fit = (head.width * 0.84f / wide.size.width).coerceAtMost(1f)
    val label = if (fit < 1f) measurer.measure(text, base.copy(fontSize = base.fontSize * fit), maxLines = 1) else wide
    drawText(
        textLayoutResult = label,
        color = Color.White,
        topLeft = Offset(
            headLeft(side, head) + (head.width - label.size.width) / 2,
            center.y - label.size.height / 2,
        ),
    )
}

internal fun DrawScope.drawSmallDumbbell(weight: Weight, colors: RepForgeColors) =
    drawDumbbell(growthFor(weight), colors)

private fun DrawScope.drawDumbbell(growth: Float, colors: RepForgeColors) {
    val head = headSize(growth)
    val grip = (size.height * 0.11f).coerceAtLeast(5.dp.toPx())
    val left = headLeft(-1, head) + head.width
    val right = headLeft(1, head)
    drawRect(SteelColors.Sleeve, Offset(left, center.y - grip / 2), Size(right - left, grip))
    drawRect(SteelColors.Shine, Offset(left, center.y - grip / 2), Size(right - left, grip * 0.34f))
    val ring = Size(size.width * 0.025f, grip * 1.6f)
    listOf(left, right - ring.width).forEach { x ->
        drawRoundRect(SteelColors.Dark, Offset(x, center.y - ring.height / 2), ring, CornerRadius(2.dp.toPx()))
    }
    listOf(-1, 1).forEach { side ->
        val area = Rect(Offset(headLeft(side, head), center.y - head.height / 2), head)
        val outline = Path().apply { addRoundRect(RoundRect(area, CornerRadius(head.height * 0.07f))) }
        val facet = Size(head.width, head.height * 0.24f)
        clipPath(outline) {
            drawRect(colors.iron, area.topLeft, area.size)
            drawRect(colors.ironHigh, area.topLeft, facet)
            drawRect(colors.ironLow, Offset(area.left, area.bottom - facet.height), facet)
        }
    }
}
