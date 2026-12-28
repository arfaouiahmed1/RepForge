package com.repforge.core.equipment

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.theme.RepForgeColors
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.designsystem.theme.SteelColors
import com.repforge.core.model.Gym
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import kotlin.math.roundToInt

private val TopSpace = 48.dp
private val PinGap = 12.dp

/**
 * A cable stack. Tap a plate or drag to move the pin; [onPin] gets the weight of the plates above
 * it, without the add-on. The selected plates sit lifted off the rest.
 */
@Composable
fun WeightStack(
    weight: Weight,
    gym: Gym,
    unit: WeightUnit,
    contentDescription: String,
    onPin: (Weight) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RepForgeTheme.colors
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelSmall
    val count = gym.stackMax.grams / gym.stackStep.grams
    val pinned = weight.grams / gym.stackStep.grams
    val animatedPinned by animateFloatAsState(
        targetValue = pinned.toFloat(),
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "pin",
    )
    val current by rememberUpdatedState(pinned)
    val movePin by rememberUpdatedState { plate: Int ->
        val target = plate.coerceIn(1, count)
        if (target != current) onPin(gym.stackStep * target)
    }
    Canvas(
        modifier
            .semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(pinned.toFloat(), 1f..count.toFloat(), count - 2)
                setProgress { value ->
                    movePin(value.roundToInt())
                    true
                }
            }
            .pointerInput(count) {
                detectTapGestures { movePin(plateAt(it.y, size.height.toFloat(), TopSpace.toPx(), count)) }
            }
            .pointerInput(count) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    movePin(plateAt(change.position.y, size.height.toFloat(), TopSpace.toPx(), count))
                }
            },
    ) {
        val stack = StackGeometry(
            count = count,
            pinned = pinned,
            top = TopSpace.toPx(),
            gap = PinGap.toPx(),
            left = size.width * 0.12f,
            width = size.width * 0.54f,
            animatedPinned = animatedPinned,
        )
        val addOn = Weight(weight.grams % gym.stackStep.grams)
        drawRails(stack, 7.dp.toPx(), 5.dp.toPx(), colors)
        drawPlates(stack, 2.5.dp.toPx(), 5.dp.toPx(), colors)
        drawPlateLabels(stack, gym, unit, measurer, label, colors)
        drawPin(stack, colors)
        if (addOn > Weight.Zero) drawAddOn(stack, "+" + addOn.format(unit), measurer, label, colors)
    }
}

private fun plateAt(y: Float, height: Float, top: Float, count: Int): Int =
    ((y - top) / ((height - top) / count)).toInt() + 1

private class StackGeometry(
    val count: Int,
    val pinned: Int,
    val top: Float,
    val gap: Float,
    val left: Float,
    val width: Float,
    val animatedPinned: Float = pinned.toFloat(),
) {
    val middle = left + width / 2
}

private fun DrawScope.plateHeight(stack: StackGeometry) = (size.height - stack.top - stack.gap) / stack.count

private fun DrawScope.plateTop(stack: StackGeometry, plate: Int) =
    stack.top + (plate - 1) * plateHeight(stack) + stack.gap * (plate - stack.animatedPinned).coerceIn(0f, 1f)

private fun DrawScope.drawRails(stack: StackGeometry, rail: Float, cable: Float, colors: RepForgeColors) {
    listOf(0.16f, 0.84f).forEach { share ->
        drawRect(SteelColors.Sleeve, Offset(stack.left + stack.width * share - rail / 2, 0f), Size(rail, size.height))
    }
    drawLine(colors.iron, Offset(stack.middle, 0f), Offset(stack.middle, stack.top), cable)
}

private fun DrawScope.drawPlates(stack: StackGeometry, gap: Float, corner: Float, colors: RepForgeColors) {
    for (plate in 1..stack.count) {
        drawRoundRect(
            color = if (plate <= stack.pinned) colors.accent else colors.iron,
            topLeft = Offset(stack.left, plateTop(stack, plate)),
            size = Size(stack.width, plateHeight(stack) - gap),
            cornerRadius = CornerRadius(corner),
        )
    }
}

private fun DrawScope.drawPlateLabels(
    stack: StackGeometry,
    gym: Gym,
    unit: WeightUnit,
    measurer: TextMeasurer,
    style: TextStyle,
    colors: RepForgeColors,
) {
    val height = plateHeight(stack) - 2.5.dp.toPx()
    val sized = style.copy(fontSize = (height * 0.74f).coerceAtMost(15.dp.toPx()).toSp(), lineHeight = style.fontSize)
    for (plate in 1..stack.count) {
        val lifted = plate <= stack.pinned
        val text = measurer.measure((gym.stackStep * plate).format(unit), sized, maxLines = 1)
        val top = plateTop(stack, plate)
        drawText(
            textLayoutResult = text,
            color = if (lifted) colors.onBlock else SteelColors.Shine,
            topLeft = Offset(stack.left + 10.dp.toPx(), top + (height - text.size.height) / 2),
        )
        drawCircle(
            color = if (lifted) colors.onBlock else colors.ironLow,
            radius = (height * 0.2f).coerceAtMost(3.5.dp.toPx()),
            center = Offset(stack.middle, top + height / 2),
        )
    }
}

private fun DrawScope.drawPin(stack: StackGeometry, colors: RepForgeColors) {
    if (stack.pinned !in 1..stack.count) return
    val y = stack.top + (stack.animatedPinned - 1f) * plateHeight(stack) + plateHeight(stack) / 2 - 1.dp.toPx()
    val end = stack.left + stack.width + 34.dp.toPx()
    drawLine(colors.second, Offset(stack.middle, y), Offset(end, y), 6.dp.toPx(), StrokeCap.Round)
    drawCircle(colors.second, 13.dp.toPx(), Offset(end, y))
}

private fun DrawScope.drawAddOn(
    stack: StackGeometry,
    label: String,
    measurer: TextMeasurer,
    style: TextStyle,
    colors: RepForgeColors,
) {
    val box = Size(stack.width * 0.44f, 18.dp.toPx())
    val corner = Offset(stack.middle - box.width / 2, stack.top - box.height - 2.dp.toPx())
    val text = measurer.measure(label, style, maxLines = 1)
    drawRoundRect(colors.second, corner, box, CornerRadius(5.dp.toPx()))
    drawText(
        textLayoutResult = text,
        color = colors.onBlock,
        topLeft = Offset(stack.middle - text.size.width / 2, corner.y + (box.height - text.size.height) / 2),
    )
}

internal fun DrawScope.drawSmallStack(weight: Weight, gym: Gym, colors: RepForgeColors) {
    // Few, thick plates: the full stack would turn to stripes at this size.
    val count = 8
    val share = weight.grams.toFloat() / gym.stackMax.grams
    val pinned = (share * count).roundToInt().coerceIn(1, count)
    val unit = size.height / 48
    val stack = StackGeometry(count, pinned, 6 * unit, 3 * unit, size.width * 0.25f, size.width * 0.5f)
    drawRails(stack, 2 * unit, 2 * unit, colors)
    drawPlates(stack, unit, unit, colors)
}
