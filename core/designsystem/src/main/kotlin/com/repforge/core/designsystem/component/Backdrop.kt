package com.repforge.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.repforge.core.model.BackgroundChoice
import kotlin.math.hypot

/** How strongly the pattern shows on the page. ColorContrastTest checks text against it. */
internal const val PATTERN_ALPHA = 0.13f

/** The page colour with [pattern] drawn on it. */
@Composable
fun Modifier.backdrop(pattern: BackgroundChoice): Modifier {
    val color = MaterialTheme.colorScheme.onSurface.copy(alpha = PATTERN_ALPHA)
    return background(MaterialTheme.colorScheme.surface).drawWithCache {
        when (pattern) {
            BackgroundChoice.Plain -> onDrawBehind {}

            BackgroundChoice.Dots -> {
                val dots = dots(size, step = 16.dp.toPx())
                onDrawBehind {
                    drawPoints(dots, PointMode.Points, color, strokeWidth = 3.4.dp.toPx(), cap = StrokeCap.Round)
                }
            }

            BackgroundChoice.Lines -> {
                val lines = Path().apply { addSlants(size, step = 16.dp.toPx(), steepness = 1.4f, rising = true) }
                onDrawBehind { drawPath(lines, color, style = Stroke(1.6.dp.toPx())) }
            }

            // The cross-hatched grip cut into a barbell.
            BackgroundChoice.Knurl -> {
                val step = 13.dp.toPx()
                val lines = Path().apply {
                    addSlants(size, step, steepness = 1f, rising = true)
                    addSlants(size, step, steepness = 1f, rising = false)
                }
                onDrawBehind { drawPath(lines, color, style = Stroke(1.1.dp.toPx())) }
            }

            // The grooves of a disc whose hub is in the top corner.
            BackgroundChoice.Plates -> {
                val step = 34.dp.toPx()
                val rings = (hypot(size.width, size.height) / step).toInt()
                onDrawBehind {
                    val corner = Offset(size.width, 0f)
                    for (ring in 1..rings) drawCircle(color, ring * step, corner, style = Stroke(2.dp.toPx()))
                }
            }
        }
    }
}

private fun dots(size: Size, step: Float): List<Offset> = buildList {
    var y = step / 2
    while (y < size.height) {
        var x = step / 2
        while (x < size.width) {
            add(Offset(x, y))
            x += step
        }
        y += step
    }
}

/** Parallel lines, [step] apart sideways, across the whole [size]. */
private fun Path.addSlants(size: Size, step: Float, steepness: Float, rising: Boolean) {
    val run = size.height / steepness
    var x = -run
    while (x < size.width) {
        moveTo(x, if (rising) size.height else 0f)
        lineTo(x + run, if (rising) 0f else size.height)
        x += step
    }
}
