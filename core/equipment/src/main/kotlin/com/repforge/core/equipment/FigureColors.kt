package com.repforge.core.equipment

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import com.repforge.core.designsystem.theme.RepForgeColors

/** The working muscle in every figure, design/figures/body.mjs. Clothes must not look like it. */
private val Muscle = Color(0xFFF0512A)

private const val MIDDLE_LUMINANCE = 0.3f

/**
 * The figures are drawn for the Forge palette. This maps its colours, named as in design/figures/body.mjs, to
 * [colors] and to a block of [ground]: the machine stays a tone of what is behind it, the clothes follow the
 * accent. Skin, hair and muscles keep theirs.
 */
internal fun figureColors(colors: RepForgeColors, ground: Color): Map<Color, Color> {
    val isDark = ground.luminance() < MIDDLE_LUMINANCE
    val light = if (isDark) Color.White else colors.onBlock
    val dark = if (isDark) Color.Black else colors.onBlock
    val clothes = maxOf(colors.accent, colors.second, compareBy { it.distanceTo(Muscle) })
    return mapOf(
        Color(0xFF3F7462) to lerp(ground, light, if (isDark) 0.22f else 0.3f),
        Color(0xFF5E9482) to lerp(ground, light, if (isDark) 0.34f else 0.45f),
        Color(0xFF062E21) to lerp(ground, dark, if (isDark) 0.38f else 0.75f),
        Color(0xFF04231A) to lerp(ground, dark, if (isDark) 0.54f else 0.85f),
        Color(0xFFD3F75C) to clothes,
        Color(0xFFAECF3E) to lerp(clothes, Color.Black, 0.18f),
    )
}

private fun Color.distanceTo(other: Color): Float {
    val red = red - other.red
    val green = green - other.green
    val blue = blue - other.blue
    return red * red + green * green + blue * blue
}

/** The same drawing with every solid colour in [colors] replaced; transparency stays as drawn. */
internal fun ImageVector.recoloured(colors: Map<Color, Color>): ImageVector {
    val builder = ImageVector.Builder(name, defaultWidth, defaultHeight, viewportWidth, viewportHeight)
    builder.addAll(root, colors)
    return builder.build()
}

private fun ImageVector.Builder.addAll(group: VectorGroup, colors: Map<Color, Color>) {
    group.forEach { node ->
        when (node) {
            is VectorGroup -> {
                addGroup(
                    name = node.name,
                    rotate = node.rotation,
                    pivotX = node.pivotX,
                    pivotY = node.pivotY,
                    scaleX = node.scaleX,
                    scaleY = node.scaleY,
                    translationX = node.translationX,
                    translationY = node.translationY,
                    clipPathData = node.clipPathData,
                )
                addAll(node, colors)
                clearGroup()
            }

            is VectorPath -> addPath(
                pathData = node.pathData,
                pathFillType = node.pathFillType,
                name = node.name,
                fill = node.fill.recoloured(colors),
                fillAlpha = node.fillAlpha,
                stroke = node.stroke.recoloured(colors),
                strokeAlpha = node.strokeAlpha,
                strokeLineWidth = node.strokeLineWidth,
                strokeLineCap = node.strokeLineCap,
                strokeLineJoin = node.strokeLineJoin,
                strokeLineMiter = node.strokeLineMiter,
                trimPathStart = node.trimPathStart,
                trimPathEnd = node.trimPathEnd,
                trimPathOffset = node.trimPathOffset,
            )
        }
    }
}

private fun Brush?.recoloured(colors: Map<Color, Color>): Brush? {
    val old = (this as? SolidColor)?.value ?: return this
    val new = colors[old.copy(alpha = 1f)] ?: return this
    return SolidColor(new.copy(alpha = old.alpha))
}
