package com.repforge.core.equipment

import androidx.compose.ui.graphics.Color
import com.repforge.core.designsystem.theme.SteelColors
import com.repforge.core.model.Weight
import kotlin.math.abs

/** How a plate looks. [height] is its diameter as a share of the largest, [width] its relative thickness. */
internal data class Disc(val color: Color, val ink: Color, val height: Float, val width: Float) {
    /** Full-size plates have openings to grip and their number cast twice. */
    val isLarge: Boolean get() = height > LARGE

    private companion object {
        const val LARGE = 0.7f
    }
}

/** Competition colours by size. Pound plates take the look of the nearest kilogram plate. */
internal fun discFor(weight: Weight): Disc = Discs.minBy { (grams, _) -> abs(grams - weight.grams) }.value

private val Discs = mapOf(
    25_000 to Disc(SteelColors.DiscRed, SteelColors.OnDarkDisc, height = 1f, width = 30f),
    20_000 to Disc(SteelColors.DiscBlue, SteelColors.OnDarkDisc, height = 1f, width = 26f),
    15_000 to Disc(SteelColors.DiscYellow, SteelColors.OnLightDisc, height = 0.89f, width = 23f),
    10_000 to Disc(SteelColors.DiscGreen, SteelColors.OnDarkDisc, height = 0.76f, width = 21f),
    5_000 to Disc(SteelColors.DiscWhite, SteelColors.OnLightDisc, height = 0.58f, width = 17f),
    2_500 to Disc(SteelColors.DiscBlack, SteelColors.OnDarkDisc, height = 0.48f, width = 14f),
    1_250 to Disc(SteelColors.DiscGrey, SteelColors.OnLightDisc, height = 0.4f, width = 11f),
)
