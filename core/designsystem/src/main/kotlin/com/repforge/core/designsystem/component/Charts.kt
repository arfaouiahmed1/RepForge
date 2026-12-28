package com.repforge.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.theme.RepForgeTheme
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** [position] runs from 0 to 1 along the time axis, so days without a value leave a longer line. */
data class ChartPoint(val position: Float, val value: Float)

/** A value that has not happened yet, on the same axis as [ChartPoint], and where it could land. */
data class ChartRange(val position: Float, val value: Float, val low: Float, val high: Float)

private val SidePadding = 18.dp
private val TopPadding = 40.dp
private val BottomPadding = 14.dp

/** 0 when a chart appears, 1 once it has drawn itself in. */
@Composable
private fun rememberDrawIn(spec: FiniteAnimationSpec<Float>): State<Float> {
    val drawn = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drawn.animateTo(1f, spec) }
    return drawn.asState()
}

/**
 * A line through [points] with the [selected] one marked and labelled. Tapping picks the nearest, and a screen
 * reader steps through them like a slider. [ahead] continues it as a dashed line inside a widening band, from its
 * first range on.
 */
@Composable
fun LineChart(
    points: List<ChartPoint>,
    selected: Int,
    onSelect: (Int) -> Unit,
    label: String,
    contentDescription: String,
    color: Color,
    modifier: Modifier = Modifier,
    ahead: List<ChartRange> = emptyList(),
) {
    val measurer = rememberTextMeasurer()
    val ink = LocalContentColor.current
    val style = MaterialTheme.typography.titleMedium
    val currentOnSelect by rememberUpdatedState(onSelect)
    val drawn by rememberDrawIn(MaterialTheme.motionScheme.slowEffectsSpec())
    Canvas(
        modifier
            .clearAndSetSemantics {
                this.contentDescription = contentDescription
                stateDescription = label
                if (points.size > 1) {
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = selected.toFloat(),
                        range = 0f..points.lastIndex.toFloat(),
                        steps = points.size - 2,
                    )
                    setProgress { target ->
                        currentOnSelect(target.roundToInt().coerceIn(points.indices))
                        true
                    }
                }
            }
            .pointerInput(points) {
                detectTapGestures { tap ->
                    val side = SidePadding.toPx()
                    val position = (tap.x - side) / (size.width - 2 * side)
                    points.indices.minByOrNull { abs(points[it].position - position) }?.let { currentOnSelect(it) }
                }
            },
    ) {
        if (points.isEmpty()) return@Canvas
        val low = minOf(points.minOf { it.value }, ahead.minOfOrNull { it.low } ?: Float.MAX_VALUE)
        val high = maxOf(points.maxOf { it.value }, ahead.maxOfOrNull { it.high } ?: 0f)
        val span = (high - low).takeIf { it > 0f } ?: 1f
        val side = SidePadding.toPx()
        val floor = size.height - BottomPadding.toPx()
        val plotHeight = floor - TopPadding.toPx() - BottomPadding.toPx()
        fun place(position: Float, value: Float) = Offset(
            x = side + position * (size.width - 2 * side),
            y = floor - BottomPadding.toPx() - (value - low) / span * plotHeight,
        )
        val places = points.map { place(it.position, it.value) }
        if (ahead.isNotEmpty()) {
            val band = Path().apply {
                val edge = ahead.map { place(it.position, it.high) } +
                    ahead.asReversed().map { place(it.position, it.low) }
                moveTo(edge.first().x, edge.first().y)
                edge.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            val expected = Path().apply {
                moveTo(places.last().x, places.last().y)
                ahead.map { place(it.position, it.value) }.forEach { lineTo(it.x, it.y) }
            }
            val dashes = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 9.dp.toPx()))
            drawPath(band, color.copy(alpha = 0.3f))
            drawPath(expected, ink, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashes))
        }
        val line = Path().apply {
            places.forEachIndexed { index, place ->
                if (index == 0) moveTo(place.x, place.y) else lineTo(place.x, place.y)
            }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(places.last().x, floor)
            lineTo(places.first().x, floor)
            close()
        }
        // The line is uncovered from its oldest point to its newest.
        clipRect(right = size.width * drawn) {
            drawPath(area, color.copy(alpha = 0.18f))
            drawPath(line, color, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        val mark = places[selected.coerceIn(places.indices)]
        drawCircle(color, 9.dp.toPx(), mark)
        val text = measurer.measure(label, style, maxLines = 1)
        drawText(
            textLayoutResult = text,
            color = ink,
            topLeft = Offset(
                x = (mark.x - text.size.width / 2).coerceIn(0f, (size.width - text.size.width).coerceAtLeast(0f)),
                y = (mark.y - 15.dp.toPx() - text.size.height).coerceAtLeast(0f),
            ),
        )
    }
}

/** One column. A null [value] is a period without data and shows as a low stub. */
data class ChartBar(val label: String, val value: Float?, val isMarked: Boolean = false)

/** Columns with their labels underneath, an optional dashed [target] line and a [band] around it. */
@Composable
fun BarChart(
    bars: List<ChartBar>,
    contentDescription: String,
    color: Color,
    markedColor: Color,
    modifier: Modifier = Modifier,
    target: Float? = null,
    band: ClosedFloatingPointRange<Float>? = null,
) {
    val measurer = rememberTextMeasurer()
    val ink = LocalContentColor.current
    val empty = MaterialTheme.colorScheme.surfaceContainerHigh
    val style = MaterialTheme.typography.labelMedium
    val drawn by rememberDrawIn(MaterialTheme.motionScheme.slowSpatialSpec())
    Canvas(modifier.describedAs(contentDescription)) {
        if (bars.isEmpty()) return@Canvas
        val top = maxOf(bars.maxOf { it.value ?: 0f }, target ?: 0f, band?.endInclusive ?: 0f).takeIf { it > 0f } ?: 1f
        val labels = bars.map { measurer.measure(it.label, style, maxLines = 1) }
        val floor = size.height - labels.maxOf { it.size.height } - 6.dp.toPx()
        val widest = labels.maxOf { it.size.width }
        val gap = 6.dp.toPx()
        val width = minOf((size.width - gap * (bars.size - 1)) / bars.size, 56.dp.toPx())
        // The first weeks have few columns; they stand in the middle instead of filling the card.
        val start = (size.width - width * bars.size - gap * (bars.size - 1)) / 2
        // Labels that would run into each other are thinned out, counting back from the newest.
        val labelEvery = ceil((widest + gap) / (width + gap)).toInt().coerceAtLeast(1)
        bars.forEachIndexed { index, bar ->
            val x = start + index * (width + gap)
            val height = ((bar.value ?: 0f) / top * floor * drawn).coerceAtLeast(6.dp.toPx())
            val fill = when {
                bar.value == null -> empty
                bar.isMarked -> markedColor
                else -> color
            }
            drawRoundRect(
                color = fill,
                topLeft = Offset(x, floor - height),
                size = Size(width, height),
                cornerRadius = CornerRadius(minOf(12.dp.toPx(), width / 2, height / 2)),
            )
            if ((bars.lastIndex - index) % labelEvery == 0) {
                val left = x + (width - labels[index].size.width) / 2
                drawText(labels[index], ink, Offset(left, floor + 6.dp.toPx()))
            }
        }
        if (band != null) {
            val y = floor - band.endInclusive / top * floor
            drawRect(
                color = ink.copy(alpha = 0.16f),
                topLeft = Offset(0f, y),
                size = Size(size.width, (band.endInclusive - band.start) / top * floor),
            )
        }
        if (target != null) {
            val y = floor - target / top * floor
            drawLine(
                color = ink,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 6.dp.toPx())),
            )
        }
    }
}

/**
 * [value] on a bar that ends at [end]. The shaded [guide] is where most people should be, and the outline is the
 * reader's [usual] range. The text next to it says the numbers.
 */
@Composable
fun RangeBar(
    value: Float,
    end: Float,
    guide: ClosedFloatingPointRange<Float>,
    usual: ClosedFloatingPointRange<Float>?,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val ink = LocalContentColor.current
    val drawn by rememberDrawIn(MaterialTheme.motionScheme.defaultSpatialSpec())
    Canvas(
        modifier
            .fillMaxWidth()
            .height(20.dp),
    ) {
        fun x(at: Float) = (at / end).coerceIn(0f, 1f) * size.width
        val inset = 4.dp.toPx()
        val bar = size.height - 2 * inset
        val round = CornerRadius(bar / 2)
        drawRoundRect(track, Offset(0f, inset), Size(size.width, bar), round)
        drawRect(
            color = ink.copy(alpha = 0.14f),
            topLeft = Offset(x(guide.start), inset),
            size = Size(x(guide.endInclusive) - x(guide.start), bar),
        )
        if (value > 0f) {
            drawRoundRect(color, Offset(0f, inset), Size(maxOf(x(value) * drawn.coerceAtLeast(0f), bar), bar), round)
        }
        if (usual != null) {
            val stroke = 2.dp.toPx()
            val left = x(usual.start).coerceAtMost(size.width - size.height)
            drawRoundRect(
                color = ink,
                topLeft = Offset(left + stroke / 2, stroke / 2),
                size = Size(maxOf(x(usual.endInclusive) - left, size.height) - stroke, size.height - stroke),
                cornerRadius = CornerRadius(size.height / 2),
                style = Stroke(stroke),
            )
        }
    }
}

/** A pill-shaped bar split into protein, fat and carb calories, drawn in left to right. */
@Composable
fun MacroSplitBar(
    proteinKcal: Float,
    carbsKcal: Float,
    fatKcal: Float,
    contentDescription: String,
    modifier: Modifier = Modifier,
    targetKcal: Float? = null,
) {
    val colors = RepForgeTheme.colors
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val drawn by rememberDrawIn(MaterialTheme.motionScheme.defaultSpatialSpec())
    Canvas(
        modifier
            .fillMaxWidth()
            .height(16.dp)
            .clip(CircleShape)
            .describedAs(contentDescription),
    ) {
        drawRect(track)
        val total = proteinKcal.coerceAtLeast(0f) + fatKcal.coerceAtLeast(0f) + carbsKcal.coerceAtLeast(0f)
        val scale = maxOf(total, targetKcal ?: 0f)
        if (scale <= 0f) return@Canvas
        val parts = listOf(
            proteinKcal to colors.protein,
            fatKcal to colors.fat,
            carbsKcal to colors.carbs,
        ).filter { it.first > 0f }
        val gap = 2.dp.toPx()
        clipRect(right = size.width * drawn.coerceIn(0f, 1f)) {
            var left = 0f
            parts.forEachIndexed { index, (kcal, fill) ->
                val width = (kcal / scale) * size.width
                val drawWidth = if (index < parts.lastIndex) (width - gap).coerceAtLeast(0f) else width
                if (drawWidth > 0f) drawRect(fill, Offset(left, 0f), Size(drawWidth, size.height))
                left += width
            }
        }
    }
}
