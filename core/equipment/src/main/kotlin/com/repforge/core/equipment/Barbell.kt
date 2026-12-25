package com.repforge.core.equipment

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.theme.SteelColors
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format

private val SleeveStart = 64.dp
private val CollarSpace = 50.dp
private const val MAX_PLATE_SCALE = 2.3f
private const val MIN_LABEL_WIDTH = 24f

/**
 * One end of a loaded bar, [perSide] from the inside out. Tapping a plate calls [onRemove] with its
 * position. A new plate slides on from the end of the sleeve.
 */
@Composable
fun Barbell(perSide: List<Weight>, unit: WeightUnit, onRemove: (index: Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val discs = perSide.map { discFor(it) }
        val room = (maxWidth - SleeveStart - CollarSpace).value.coerceAtLeast(1f)
        val scale = (room / totalWidth(discs)).coerceAtMost(MAX_PLATE_SCALE)
        Canvas(Modifier.fillMaxSize()) { drawBar(SleeveStart.toPx(), 1.5.dp.toPx(), knurled = true) }
        Row(
            modifier = Modifier
                .offset(x = SleeveStart)
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            perSide.forEachIndexed { index, weight ->
                Plate(
                    disc = discs[index],
                    label = weight.format(unit),
                    removeLabel = stringResource(R.string.remove_plate, weight.format(unit), unitName(unit)),
                    width = (discs[index].width * scale).dp,
                    onRemove = { onRemove(index) },
                )
            }
            if (perSide.isNotEmpty()) Collar(SteelColors.Dark)
        }
    }
}

@Composable
private fun Plate(disc: Disc, label: String, removeLabel: String, width: Dp, onRemove: () -> Unit) {
    val slide = remember { Animatable(1f) }
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(Unit) { slide.animateTo(0f, spec) }
    val shape = RoundedCornerShape((width * 0.28f).coerceAtMost(12.dp))
    val isWhite = disc.color == SteelColors.DiscWhite
    val outline = if (isWhite) Modifier.border(1.dp, disc.ink.copy(alpha = 0.35f), shape) else Modifier
    Box(
        modifier = Modifier
            .graphicsLayer { translationX = slide.value * PlateTravel.toPx() }
            .width(width)
            .fillMaxHeight(disc.height)
            .padding(horizontal = 0.8.dp)
            .clip(shape)
            .background(disc.color)
            .then(outline)
            .clickable(role = Role.Button, onClick = onRemove)
            .semantics { contentDescription = removeLabel },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) { drawEdges(isWhite) }
        if (width.value > MIN_LABEL_WIDTH) {
            // The recess the number is cast in.
            Box(
                Modifier
                    .fillMaxWidth(0.46f)
                    .height(56.dp)
                    .background(Color.Black.copy(alpha = 0.14f), RoundedCornerShape(6.dp)),
            )
            Text(
                text = label,
                modifier = Modifier
                    .clearAndSetSemantics {}
                    .wrapContentSize(unbounded = true)
                    .rotate(-90f),
                color = disc.ink,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = (width.value * 0.46f).coerceAtMost(26f).sp),
                maxLines = 1,
            )
        }
    }
}

private val PlateTravel = 140.dp

private fun DrawScope.drawEdges(isWhite: Boolean) {
    val band = size.width * 0.15f
    val inset = 7.dp.toPx()
    val corner = CornerRadius(band / 2)
    if (!isWhite) {
        drawRoundRect(
            color = Color.White.copy(alpha = 0.28f),
            topLeft = Offset(band * 0.5f, inset),
            size = Size(band, size.height - 2 * inset),
            cornerRadius = corner,
        )
    }
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.16f),
        topLeft = Offset(size.width - band * 1.4f, inset),
        size = Size(band, size.height - 2 * inset),
        cornerRadius = corner,
    )
}

@Composable
private fun Collar(color: Color) {
    Canvas(
        Modifier
            .clearAndSetSemantics {}
            .padding(start = 2.dp)
            .width(26.dp)
            .fillMaxHeight(0.3f),
    ) {
        val top = size.height * 0.25f
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, top),
            size = Size(13.dp.toPx(), size.height * 0.5f),
            cornerRadius = CornerRadius(4.dp.toPx()),
        )
        drawLine(
            color = color,
            start = Offset(8.dp.toPx(), top + 2.dp.toPx()),
            end = Offset(18.dp.toPx(), top - 12.dp.toPx()),
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

/** The shaft up to [sleeveStart], the shoulder, and the sleeve that plates sit on. */
private fun DrawScope.drawBar(sleeveStart: Float, thickness: Float, knurled: Boolean) {
    val middle = size.height / 2
    fun rod(color: Color, x: Float, width: Float, half: Float, share: Float = 1f) = drawRoundRect(
        color = color,
        topLeft = Offset(x, middle - half),
        size = Size(width, half * 2 * share),
        cornerRadius = CornerRadius(1.6f * thickness),
    )
    rod(SteelColors.Shaft, 0f, sleeveStart, 3.4f * thickness)
    rod(SteelColors.Shine, 0f, sleeveStart, 3.4f * thickness, share = 0.3f)
    if (knurled) {
        val step = 4.dp.toPx()
        var x = step
        while (x < sleeveStart - 4 * step) {
            val reach = 3 * thickness
            drawLine(SteelColors.Dark, Offset(x, middle - reach), Offset(x, middle + reach), 1.dp.toPx())
            x += step
        }
    }
    val sleeve = size.width - sleeveStart - 4 * thickness
    rod(SteelColors.Sleeve, sleeveStart, sleeve, 5.4f * thickness)
    rod(SteelColors.Shine, sleeveStart, sleeve, 5.4f * thickness, share = 0.32f)
    rod(SteelColors.Dark, sleeveStart - 6 * thickness, 6 * thickness, 9 * thickness)
}

private fun totalWidth(discs: List<Disc>): Float =
    discs.fold(0f) { total, disc -> total + disc.width }.coerceAtLeast(1f)

internal fun DrawScope.drawSmallBarbell(perSide: List<Weight>) {
    val discs = perSide.map { discFor(it) }
    val start = 20.dp.toPx()
    val thickness = size.height / 104
    drawBar(start, thickness, knurled = false)
    val scale = ((size.width - start * 1.4f) / totalWidth(discs)).coerceAtMost(thickness)
    var x = start
    discs.forEach { disc ->
        val width = disc.width * scale
        val height = size.height * 0.96f * disc.height
        drawRoundRect(
            color = disc.color,
            topLeft = Offset(x, (size.height - height) / 2),
            size = Size(width - 1.dp.toPx(), height),
            cornerRadius = CornerRadius(width * 0.28f),
        )
        x += width
    }
}
