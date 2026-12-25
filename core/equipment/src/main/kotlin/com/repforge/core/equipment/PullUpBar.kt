package com.repforge.core.equipment

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.repforge.core.designsystem.component.describedAs
import com.repforge.core.designsystem.theme.RepForgeColors
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.designsystem.theme.SteelColors
import com.repforge.core.designsystem.theme.numberStyle
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format

/** A pull-up bar. Added weight hangs from it as a plate on a belt chain. */
@Composable
fun PullUpBar(added: Weight, unit: WeightUnit, contentDescription: String, modifier: Modifier = Modifier) {
    val colors = RepForgeTheme.colors
    val measurer = rememberTextMeasurer()
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val radius by animateFloatAsState(radiusFor(added), spec, label = "plate")
    Canvas(modifier.describedAs(contentDescription)) {
        drawPullUpBar(radius, colors)
        if (added > Weight.Zero) {
            val r = size.height * radius
            val text = measurer.measure(added.format(unit), numberStyle((r * 0.6f).toSp()), maxLines = 1)
            drawText(
                textLayoutResult = text,
                color = Color.White,
                topLeft = Offset(
                    center.x - text.size.width / 2,
                    size.height * CHAIN_END + r * 1.62f - text.size.height / 2,
                ),
            )
        }
    }
}

private const val CHAIN_END = 0.36f

/** Plate radius as a share of the drawing's height. */
private fun radiusFor(added: Weight) =
    if (added > Weight.Zero) (0.12f + added.grams / 1000f * 0.008f).coerceAtMost(0.3f) else 0f

internal fun DrawScope.drawSmallPullUpBar(added: Weight, colors: RepForgeColors) =
    drawPullUpBar(radiusFor(added), colors)

private fun DrawScope.drawPullUpBar(radius: Float, colors: RepForgeColors) {
    val unit = size.height / 100
    val left = size.width * 0.06f
    val width = size.width * 0.88f
    listOf(size.width * 0.1f, size.width * 0.9f - 4 * unit).forEach { x ->
        drawRect(SteelColors.Dark, Offset(x, 0f), Size(4 * unit, 12 * unit))
    }
    drawRoundRect(SteelColors.Shaft, Offset(left, 10 * unit), Size(width, 7 * unit), CornerRadius(2 * unit))
    drawRoundRect(SteelColors.Shine, Offset(left, 10 * unit), Size(width, 2.4f * unit), CornerRadius(unit))
    if (radius <= 0f) return
    val hook = Offset(center.x, size.height * CHAIN_END)
    val links = PathEffect.dashPathEffect(floatArrayOf(5 * unit, 2 * unit))
    listOf(-13 * unit, 13 * unit).forEach { x ->
        drawLine(colors.iron, Offset(center.x + x, 17 * unit), hook, 3 * unit, pathEffect = links)
    }
    val r = size.height * radius
    drawCircle(SteelColors.DiscGreen, r, hook.copy(y = hook.y + r))
    drawCircle(SteelColors.Shine, r * 0.24f, hook.copy(y = hook.y + r))
}
