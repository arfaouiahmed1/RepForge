package com.repforge.core.equipment

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.material3.MaterialTheme
import com.repforge.core.designsystem.component.describedAs
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.Muscle

private const val ASPECT_RATIO = 1.45f
private const val HELPER_ALPHA = 0.45f
private const val BASE_ALPHA = 0.16f

/**
 * Front and back muscle diagram coloured from [primary] and [helpers].
 * Uses theme tokens only (never the lift/rest workout-room colours).
 */
@Composable
fun MuscleMap(
    primary: Set<Muscle>,
    description: String,
    modifier: Modifier = Modifier,
    helpers: Set<Muscle> = emptySet(),
) {
    val base = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = BASE_ALPHA)
    val mainColor = RepForgeTheme.colors.second
    val helperColor = mainColor.copy(alpha = HELPER_ALPHA)
    fun fill(vararg muscles: Muscle): Color = when {
        muscles.any { it in primary } -> mainColor
        muscles.any { it in helpers } -> helperColor
        else -> base
    }
    Canvas(
        modifier = modifier
            .describedAs(description)
            .aspectRatio(ASPECT_RATIO),
    ) {
        val h = size.height
        val s = h / 100f
        drawFigure(
            centerX = size.width * 0.27f,
            scale = s,
            base = base,
            isBack = false,
            colorOf = ::fill,
        )
        drawFigure(
            centerX = size.width * 0.73f,
            scale = s,
            base = base,
            isBack = true,
            colorOf = ::fill,
        )
    }
}

private fun DrawScope.drawFigure(
    centerX: Float,
    scale: Float,
    base: Color,
    isBack: Boolean,
    colorOf: (Array<out Muscle>) -> Color,
) {
    fun pill(cx: Float, cy: Float, w: Float, h: Float, color: Color, radius: Float = w / 2f) {
        drawRoundRect(
            color = color,
            topLeft = Offset(centerX + (cx - w / 2f) * scale, (cy - h / 2f) * scale),
            size = Size(w * scale, h * scale),
            cornerRadius = CornerRadius(radius * scale),
        )
    }

    fun pair(dx: Float, cy: Float, w: Float, h: Float, color: Color, radius: Float = w / 2f) {
        pill(-dx, cy, w, h, color, radius)
        pill(dx, cy, w, h, color, radius)
    }

    // Head, neck and base torso silhouette.
    pill(0f, 10f, 12f, 14f, base, 6f)
    pill(0f, 19f, 6f, 6f, base, 3f)
    pill(0f, 35f, 22f, 26f, base, 6f)
    pill(0f, 52f, 18f, 12f, base, 5f)

    // Arms (delts, upper arm, forearm).
    pair(14.5f, 25f, 7f, 8.5f, colorOf(arrayOf(Muscle.Shoulders, Muscle.SideDelts)), 4f)
    pair(
        16f,
        36f,
        6f,
        14f,
        if (isBack) colorOf(arrayOf(Muscle.Triceps)) else colorOf(arrayOf(Muscle.Biceps)),
        3f,
    )
    pair(17f, 50f, 5f, 13f, colorOf(arrayOf(Muscle.Forearms)), 2.5f)

    // Torso muscles split front vs back.
    if (!isBack) {
        pair(5.3f, 26f, 9f, 4.5f, colorOf(arrayOf(Muscle.UpperChest, Muscle.Chest)), 2.2f)
        pair(5.3f, 30.5f, 9.5f, 5.5f, colorOf(arrayOf(Muscle.Chest)), 2.5f)
        pill(0f, 42f, 10f, 14f, base, 3f)
    } else {
        pill(0f, 25f, 14f, 6f, colorOf(arrayOf(Muscle.UpperBack, Muscle.Back)), 3f)
        pair(6.8f, 34f, 7.5f, 13f, colorOf(arrayOf(Muscle.Lats, Muscle.Back)), 3.2f)
        pill(0f, 44f, 9f, 9f, colorOf(arrayOf(Muscle.LowerBack, Muscle.Back)), 3f)
        pair(5.2f, 53.5f, 9f, 9.5f, colorOf(arrayOf(Muscle.Glutes)), 4.5f)
    }

    // Legs (thighs, calves, feet).
    val thighColor = if (isBack) colorOf(arrayOf(Muscle.Hamstrings)) else colorOf(arrayOf(Muscle.Quads))
    pair(5.6f, 67f, 8.5f, 20f, thighColor, 4f)
    pair(5.6f, 85f, 6.5f, 17f, colorOf(arrayOf(Muscle.Calves)), 3.2f)
    pair(5.6f, 95.5f, 7.5f, 4f, base, 2f)
}
