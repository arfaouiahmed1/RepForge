package com.repforge.core.equipment

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.repforge.core.designsystem.component.describedAs
import com.repforge.core.designsystem.theme.RepForgeColors
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.training.TOP_TRAINING_LEVEL
import com.repforge.core.training.TrainingDay
import java.time.DayOfWeek
import kotlin.math.ceil

/** Shares of a day's square. */
private const val GAP = 0.2f
private const val CORNER = 0.28f

private const val EMPTY_ALPHA = 0.12f

private val DaysPerWeek = DayOfWeek.entries.size

/** Weeks as columns, Monday on top. [days] start on a Monday and stop today. Made for a hero block. */
@Composable
fun TrainingGrid(days: List<TrainingDay>, description: String, modifier: Modifier = Modifier) {
    val colors = RepForgeTheme.colors
    val weeks = (days.size + DaysPerWeek - 1) / DaysPerWeek
    Canvas(
        modifier
            .describedAs(description)
            .aspectRatio((weeks - GAP) / (DaysPerWeek - GAP)),
    ) {
        drawTrainingGrid(days, size.width / (weeks - GAP), colors)
    }
}

/** How many weeks fit into a grid of this shape. */
fun weeksThatFit(widthPx: Int, heightPx: Int): Int =
    (widthPx * (DaysPerWeek - GAP) / heightPx + GAP).toInt().coerceAtLeast(1)

/** The [TrainingGrid] as a picture, for widgets, which cannot run Compose. */
fun trainingGridBitmap(days: List<TrainingDay>, heightPx: Int, colors: RepForgeColors): Bitmap {
    val weeks = (days.size + DaysPerWeek - 1) / DaysPerWeek
    val step = heightPx / (DaysPerWeek - GAP)
    val image = ImageBitmap(ceil(step * (weeks - GAP)).toInt(), heightPx)
    val size = Size(image.width.toFloat(), image.height.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, ComposeCanvas(image), size) {
        drawTrainingGrid(days, step, colors)
    }
    return image.asAndroidBitmap()
}

private fun DrawScope.drawTrainingGrid(days: List<TrainingDay>, step: Float, colors: RepForgeColors) {
    val side = step * (1 - GAP)
    days.forEachIndexed { index, day ->
        val corner = Offset(index / DaysPerWeek * step, index % DaysPerWeek * step)
        val color = when {
            day.isBest -> colors.second
            day.level == 0 -> colors.onHero.copy(alpha = EMPTY_ALPHA)
            else -> lerp(colors.hero, colors.accent, (day.level + 0.5f) / (TOP_TRAINING_LEVEL + 0.5f))
        }
        val radius = if (day.isBest) side / 2 else side * CORNER
        drawRoundRect(color, corner, Size(side, side), CornerRadius(radius))
    }
}
