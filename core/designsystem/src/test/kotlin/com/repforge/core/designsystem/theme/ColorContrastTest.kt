package com.repforge.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.repforge.core.designsystem.component.PATTERN_ALPHA
import com.repforge.core.model.ColorChoice
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every text and background pair must meet WCAG AA for body text, 4.5:1. */
class ColorContrastTest {
    @Test
    fun `every scheme is readable`() = forEachPalette { palette, dark ->
        assertReadable(schemePairs(schemeFor(palette, dark)))
    }

    @Test
    fun `every block is readable`() = forEachPalette { palette, dark ->
        val colors = blockColors(palette, dark)
        assertReadable(
            mapOf(
                "accent" to (colors.accent to colors.onBlock),
                "second" to (colors.second to colors.onBlock),
                "third" to (colors.third to colors.onBlock),
                "hero" to (colors.hero to colors.onHero),
                "accent on hero" to (colors.hero to colors.accent),
                "lift" to (colors.lift to colors.onLift),
                "liftControl" to (colors.liftControl to colors.onLift),
                "liftAccent on its button" to (colors.onLift to colors.liftAccent),
                "rest" to (colors.rest to colors.onRest),
                "restFill" to (colors.restFill to colors.onRest),
                "restControl" to (colors.restControl to colors.onRest),
                "restSurface" to (colors.restSurface to colors.onRest),
                "iron" to (colors.iron to Color.White),
            ),
        )
    }

    @Test
    fun `text stays readable on the background pattern`() = forEachPalette { palette, dark ->
        val scheme = schemeFor(palette, dark)
        val mark = lerp(scheme.surface, scheme.onSurface, PATTERN_ALPHA)
        assertReadable(
            mapOf("text" to (mark to scheme.onSurface), "quiet text" to (mark to scheme.onSurfaceVariant)),
        )
    }

    @Test
    fun `disc numbers are readable`() = assertReadable(
        mapOf(
            "red" to (SteelColors.DiscRed to SteelColors.OnDarkDisc),
            "blue" to (SteelColors.DiscBlue to SteelColors.OnDarkDisc),
            "yellow" to (SteelColors.DiscYellow to SteelColors.OnLightDisc),
            "green" to (SteelColors.DiscGreen to SteelColors.OnDarkDisc),
            "white" to (SteelColors.DiscWhite to SteelColors.OnLightDisc),
            "black" to (SteelColors.DiscBlack to SteelColors.OnDarkDisc),
            "grey" to (SteelColors.DiscGrey to SteelColors.OnLightDisc),
        ),
    )

    private fun forEachPalette(check: (Palette, Boolean) -> Unit) {
        ColorChoice.entries.forEach { choice ->
            check(presetPalette(choice, dark = false), false)
            check(presetPalette(choice, dark = true), true)
        }
    }

    private fun schemePairs(scheme: ColorScheme) = mapOf(
        "primary" to (scheme.primary to scheme.onPrimary),
        "primaryContainer" to (scheme.primaryContainer to scheme.onPrimaryContainer),
        "secondary" to (scheme.secondary to scheme.onSecondary),
        "secondaryContainer" to (scheme.secondaryContainer to scheme.onSecondaryContainer),
        "tertiary" to (scheme.tertiary to scheme.onTertiary),
        "tertiaryContainer" to (scheme.tertiaryContainer to scheme.onTertiaryContainer),
        "error" to (scheme.error to scheme.onError),
        "errorContainer" to (scheme.errorContainer to scheme.onErrorContainer),
        "surface" to (scheme.surface to scheme.onSurface),
        "quiet text" to (scheme.surface to scheme.onSurfaceVariant),
        "surfaceVariant" to (scheme.surfaceVariant to scheme.onSurfaceVariant),
        "surfaceBright" to (scheme.surfaceBright to scheme.onSurface),
        "surfaceContainerHighest" to (scheme.surfaceContainerHighest to scheme.onSurface),
        "inverseSurface" to (scheme.inverseSurface to scheme.inverseOnSurface),
    )

    private fun assertReadable(pairs: Map<String, Pair<Color, Color>>) {
        val failures = pairs
            .mapValues { (_, colors) -> contrast(colors.first, colors.second) }
            .filterValues { it < MIN_CONTRAST }
        assertTrue("Pairs below $MIN_CONTRAST:1: $failures", failures.isEmpty())
    }

    private fun contrast(a: Color, b: Color): Double {
        val lighter = maxOf(a.luminance(), b.luminance())
        val darker = minOf(a.luminance(), b.luminance())
        return (lighter + 0.05) / (darker + 0.05)
    }

    private companion object {
        const val MIN_CONTRAST = 4.5
    }
}
