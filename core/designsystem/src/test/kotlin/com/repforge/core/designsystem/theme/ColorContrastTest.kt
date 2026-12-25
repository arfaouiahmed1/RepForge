package com.repforge.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every text and background pair must meet WCAG AA for body text, 4.5:1. */
class ColorContrastTest {
    @Test
    fun `light scheme pairs are readable`() = assertReadable(schemePairs(lightScheme()))

    @Test
    fun `dark scheme pairs are readable`() = assertReadable(schemePairs(darkScheme()))

    @Test
    fun `blocks, lift and rest pairs are readable`() = listOf(LightExtras, DarkExtras).forEach { extras ->
        assertReadable(
            mapOf(
                "lime" to (extras.lime to extras.onBlock),
                "coral" to (extras.coral to extras.onBlock),
                "sky" to (extras.sky to extras.onBlock),
                "forest" to (extras.forest to extras.onForest),
                "lime on forest" to (extras.forest to extras.lime),
                "lift" to (extras.lift to extras.onLift),
                "liftControl" to (extras.liftControl to extras.onLift),
                "liftAccent on its button" to (extras.onLift to extras.liftAccent),
                "rest" to (extras.rest to extras.onRest),
                "restFill" to (extras.restFill to extras.onRest),
                "restControl" to (extras.restControl to extras.onRest),
                "iron" to (extras.iron to Color.White),
            ),
        )
    }

    @Test
    fun `disc numbers are readable`() = assertReadable(
        mapOf(
            "red" to (SteelColors.DiscRed to Color.White),
            "blue" to (SteelColors.DiscBlue to Color.White),
            "yellow" to (SteelColors.DiscYellow to Palette.Night),
            "green" to (SteelColors.DiscGreen to Color.White),
            "white" to (SteelColors.DiscWhite to Palette.Night),
            "grey" to (SteelColors.DiscGrey to Palette.Night),
        ),
    )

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
