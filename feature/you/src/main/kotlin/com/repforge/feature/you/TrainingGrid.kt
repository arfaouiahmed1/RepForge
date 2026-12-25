package com.repforge.feature.you

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import com.repforge.core.designsystem.component.describedAs
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.training.TOP_TRAINING_LEVEL
import com.repforge.core.training.TrainingDay
import java.time.DayOfWeek

/** Shares of a day's square. */
private const val GAP = 0.2f
private const val CORNER = 0.28f

private const val EMPTY_ALPHA = 0.12f

/** Weeks as columns, Monday on top. [days] start on a Monday and stop today. Made for a hero block. */
@Composable
internal fun TrainingGrid(days: List<TrainingDay>, description: String, modifier: Modifier = Modifier) {
    val colors = RepForgeTheme.colors
    val week = DayOfWeek.entries.size
    val columns = (days.size + week - 1) / week
    Canvas(
        modifier
            .describedAs(description)
            .aspectRatio((columns - GAP) / (week - GAP)),
    ) {
        val step = size.width / (columns - GAP)
        val side = step * (1 - GAP)
        days.forEachIndexed { index, day ->
            val corner = Offset(index / week * step, index % week * step)
            val color = when {
                day.isBest -> colors.second
                day.level == 0 -> colors.onHero.copy(alpha = EMPTY_ALPHA)
                else -> lerp(colors.hero, colors.accent, (day.level + 0.5f) / (TOP_TRAINING_LEVEL + 0.5f))
            }
            val radius = if (day.isBest) side / 2 else side * CORNER
            drawRoundRect(color, corner, Size(side, side), CornerRadius(radius))
        }
    }
}
