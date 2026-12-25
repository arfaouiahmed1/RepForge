@file:OptIn(ExperimentalTextApi::class)

package com.repforge.core.designsystem.token

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.R

/**
 * Google Sans Flex is a variable font. Axes are attached to [Font] through `variationSettings`
 * (TextStyle has no variation parameter), so each type role gets its own single-font family
 * carrying its exact axis values. Axes set hierarchy; they are not animated.
 */
fun flexVariation(
    weight: Int = 400,
    width: Float = 100f,
    opticalSize: Float = 14f,
    grade: Int? = null,
    roundedness: Int? = null,
): FontVariation.Settings {
    val settings = mutableListOf(
        FontVariation.weight(weight),
        FontVariation.width(width),
        FontVariation.Setting("opsz", opticalSize),
    )
    if (grade != null) settings.add(FontVariation.Setting("GRAD", grade.toFloat()))
    if (roundedness != null) settings.add(FontVariation.Setting("ROND", roundedness.toFloat()))
    return FontVariation.Settings(*settings.toTypedArray())
}

private fun googleSansFlex(weight: FontWeight, variation: FontVariation.Settings): FontFamily =
    FontFamily(Font(R.font.google_sans_flex, weight = weight, variationSettings = variation))

object RepForgeTypeRoles {
    val DisplayHero = TextStyle(
        fontFamily = googleSansFlex(
            FontWeight.W800,
            flexVariation(weight = 800, width = 75f, opticalSize = 72f, grade = 0, roundedness = 0),
        ),
        fontWeight = FontWeight.W800,
        fontSize = 62.sp,
        lineHeight = 56.sp,
        letterSpacing = (-1.8).sp,
    )
    val DisplayHeroLarge = TextStyle(
        fontFamily = googleSansFlex(
            FontWeight.W900,
            flexVariation(weight = 900, width = 70f, opticalSize = 84f, grade = 0, roundedness = 0),
        ),
        fontWeight = FontWeight.W900,
        fontSize = 84.sp,
        lineHeight = 72.sp,
        letterSpacing = (-2.5).sp,
    )
    val HeadlineLoud = TextStyle(
        fontFamily = googleSansFlex(
            FontWeight(750),
            flexVariation(weight = 750, width = 80f, opticalSize = 28f, grade = 0, roundedness = 12),
        ),
        fontWeight = FontWeight(750),
        fontSize = 28.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.6).sp,
    )
    val MetricLarge = TextStyle(
        fontFamily = googleSansFlex(
            FontWeight.W700,
            flexVariation(weight = 700, width = 85f, opticalSize = 48f, grade = 0, roundedness = 18),
        ),
        fontWeight = FontWeight.W700,
        fontSize = 52.sp,
        lineHeight = 52.sp,
        letterSpacing = (-1.2).sp,
    )
    val MetricMedium = TextStyle(
        fontFamily = googleSansFlex(
            FontWeight(650),
            flexVariation(weight = 650, width = 90f, opticalSize = 32f, grade = 0, roundedness = 14),
        ),
        fontWeight = FontWeight(650),
        fontSize = 34.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
    )
    val BodySupport = TextStyle(
        fontFamily = googleSansFlex(FontWeight.W400, flexVariation(weight = 400, width = 100f, opticalSize = 14f)),
        fontWeight = FontWeight.W400,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp,
    )
    val LabelExpressive = TextStyle(
        fontFamily = googleSansFlex(FontWeight.W700, flexVariation(weight = 700, width = 85f, opticalSize = 11f)),
        fontWeight = FontWeight.W700,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.6.sp,
    )
    val LabelSmall = TextStyle(
        fontFamily = googleSansFlex(FontWeight.W600, flexVariation(weight = 600, width = 90f, opticalSize = 10f)),
        fontWeight = FontWeight.W600,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp,
    )
}

private val DisplayLarge = RepForgeTypeRoles.DisplayHeroLarge
private val DisplayMedium = RepForgeTypeRoles.DisplayHero
private val DisplaySmall = RepForgeTypeRoles.DisplayHero.copy(
        fontSize = 44.sp,
        lineHeight = 46.sp,
        letterSpacing = (-1.2).sp,
    )
private val HeadlineLarge = RepForgeTypeRoles.HeadlineLoud
private val HeadlineMedium = RepForgeTypeRoles.MetricLarge
private val HeadlineSmall = RepForgeTypeRoles.HeadlineLoud.copy(fontSize = 24.sp, lineHeight = 28.sp)
private val TitleLarge = RepForgeTypeRoles.MetricMedium
private val TitleMedium = RepForgeTypeRoles.LabelExpressive.copy(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    )
private val TitleSmall = RepForgeTypeRoles.LabelExpressive.copy(fontSize = 14.sp, lineHeight = 20.sp)
private val BodyLarge = RepForgeTypeRoles.BodySupport.copy(fontSize = 16.sp, lineHeight = 24.sp)
private val BodyMedium = RepForgeTypeRoles.BodySupport
private val BodySmall = RepForgeTypeRoles.BodySupport.copy(fontSize = 12.sp, lineHeight = 16.sp)
private val LabelLarge = RepForgeTypeRoles.LabelExpressive
private val LabelMedium = RepForgeTypeRoles.LabelSmall.copy(fontSize = 12.sp, lineHeight = 16.sp)
private val LabelSmall = RepForgeTypeRoles.LabelSmall

private const val EMPHASIS_WEIGHT = 200
private const val MAX_WEIGHT = 900

/** The expressive "emphasized" twin of a role: same size and width, [EMPHASIS_WEIGHT] heavier. */
private fun TextStyle.emphasized(): TextStyle {
    val weight = ((fontWeight?.weight ?: FontWeight.Normal.weight) + EMPHASIS_WEIGHT).coerceAtMost(MAX_WEIGHT)
    val variation = flexVariation(weight = weight, width = 90f, opticalSize = fontSize.value)
    return copy(fontFamily = googleSansFlex(FontWeight(weight), variation), fontWeight = FontWeight(weight))
}

val RepForgeTypography = Typography(
    displayLarge = DisplayLarge,
    displayMedium = DisplayMedium,
    displaySmall = DisplaySmall,
    headlineLarge = HeadlineLarge,
    headlineMedium = HeadlineMedium,
    headlineSmall = HeadlineSmall,
    titleLarge = TitleLarge,
    titleMedium = TitleMedium,
    titleSmall = TitleSmall,
    bodyLarge = BodyLarge,
    bodyMedium = BodyMedium,
    bodySmall = BodySmall,
    labelLarge = LabelLarge,
    labelMedium = LabelMedium,
    labelSmall = LabelSmall,
    displayLargeEmphasized = DisplayLarge.emphasized(),
    displayMediumEmphasized = DisplayMedium.emphasized(),
    displaySmallEmphasized = DisplaySmall.emphasized(),
    headlineLargeEmphasized = HeadlineLarge.emphasized(),
    headlineMediumEmphasized = HeadlineMedium.emphasized(),
    headlineSmallEmphasized = HeadlineSmall.emphasized(),
    titleLargeEmphasized = TitleLarge.emphasized(),
    titleMediumEmphasized = TitleMedium.emphasized(),
    titleSmallEmphasized = TitleSmall.emphasized(),
    bodyLargeEmphasized = BodyLarge.emphasized(),
    bodyMediumEmphasized = BodyMedium.emphasized(),
    bodySmallEmphasized = BodySmall.emphasized(),
    labelLargeEmphasized = LabelLarge.emphasized(),
    labelMediumEmphasized = LabelMedium.emphasized(),
    labelSmallEmphasized = LabelSmall.emphasized(),
)
