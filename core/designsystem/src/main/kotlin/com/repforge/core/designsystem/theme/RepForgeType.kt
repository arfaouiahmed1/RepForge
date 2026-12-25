@file:OptIn(ExperimentalTextApi::class)

package com.repforge.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.R
import com.repforge.core.model.TypeWidth

private const val TABULAR = "tnum"

/** Google Sans Flex cut to one width, in the given weights. */
private fun flex(width: Float, vararg weights: Int) = FontFamily(
    weights.map { weight ->
        Font(
            resId = R.font.google_sans_flex,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(width)),
        )
    },
)

private val Text = flex(100f, 500, 700, 800)
private val Action = flex(88f, 850)

private val Headings = TypeWidth.entries.associateWith { flex(it.heading, 850) }
private val Numbers = TypeWidth.entries.associateWith { flex(it.number, 900) }

/** Width of the headings on the font's own scale, where 100 is normal. */
private val TypeWidth.heading: Float
    get() = when (this) {
        TypeWidth.Narrow -> 68f
        TypeWidth.Normal -> 80f
        TypeWidth.Wide -> 106f
    }

private val TypeWidth.number: Float
    get() = when (this) {
        TypeWidth.Narrow -> 54f
        TypeWidth.Normal -> 70f
        TypeWidth.Wide -> 112f
    }

private fun text(size: Int, line: Int, weight: Int = 500) = TextStyle(
    fontFamily = Text,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = line.sp,
    fontFeatureSettings = TABULAR,
)

private fun heading(size: Int, width: TypeWidth) = TextStyle(
    fontFamily = Headings.getValue(width),
    fontWeight = FontWeight(850),
    fontSize = size.sp,
    lineHeight = 1.05.em,
    letterSpacing = (-0.02).em,
    fontFeatureSettings = TABULAR,
)

/** The heavy numerals that carry every screen: loads, clocks, totals. Drawings keep the narrow ones. */
fun numberStyle(size: TextUnit, width: TypeWidth = TypeWidth.Narrow) = TextStyle(
    fontFamily = Numbers.getValue(width),
    fontWeight = FontWeight.Black,
    fontSize = size,
    lineHeight = 0.9.em,
    letterSpacing = (-0.03).em,
    fontFeatureSettings = TABULAR,
)

/** The label of a screen's one large button. */
val ActionStyle = TextStyle(
    fontFamily = Action,
    fontWeight = FontWeight(850),
    fontSize = 26.sp,
    lineHeight = 1.1.em,
    fontFeatureSettings = TABULAR,
)

internal fun typographyFor(width: TypeWidth) = Typography(
    displayLarge = numberStyle(86.sp, width),
    displayMedium = numberStyle(54.sp, width),
    displaySmall = numberStyle(42.sp, width),
    headlineLarge = heading(34, width),
    headlineMedium = heading(27, width),
    headlineSmall = heading(22, width),
    titleLarge = text(19, 24, 800),
    titleMedium = text(16, 20, 700),
    titleSmall = text(14, 18, 700),
    bodyLarge = text(17, 23),
    bodyMedium = text(15, 20),
    bodySmall = text(13, 18),
    labelLarge = text(17, 22, 700),
    labelMedium = text(14, 18, 700),
    labelSmall = text(12, 16, 700),
)
