package com.repforge.core.equipment

import androidx.compose.ui.graphics.Color
import com.repforge.core.designsystem.theme.RepForgeColors
import com.repforge.core.designsystem.theme.SteelColors
import com.repforge.core.model.Weight
import kotlin.math.abs

/** How a plate looks edge-on. [height] is a share of the largest plate, [width] is relative to it. */
internal data class Disc(val color: Color, val ink: Color, val height: Float, val width: Float)

/** Competition colours by size. Pound plates take the look of the nearest kilogram plate. */
internal fun discFor(weight: Weight, colors: RepForgeColors): Disc {
    val discs = mapOf(
        25_000 to Disc(SteelColors.DiscRed, Color.White, 1f, 30f),
        20_000 to Disc(SteelColors.DiscBlue, Color.White, 1f, 26f),
        15_000 to Disc(SteelColors.DiscYellow, colors.onBlock, 0.9f, 23f),
        10_000 to Disc(SteelColors.DiscGreen, Color.White, 0.76f, 21f),
        5_000 to Disc(SteelColors.DiscWhite, colors.onBlock, 0.58f, 17f),
        2_500 to Disc(colors.iron, Color.White, 0.46f, 14f),
        1_250 to Disc(SteelColors.DiscGrey, colors.onBlock, 0.38f, 11f),
    )
    return discs.minBy { (grams, _) -> abs(grams - weight.grams) }.value
}
