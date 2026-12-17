package com.repforge.core.designsystem.token

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every text-on-background pair in both schemes must meet WCAG AA (4.5:1) for body text. */
class ColorContrastTest {

    @Test
    fun `light scheme text pairs meet WCAG AA`() = assertPairsReadable(FitnessVisualTokens.fitnessLightColorScheme())

    @Test
    fun `dark scheme text pairs meet WCAG AA`() = assertPairsReadable(FitnessVisualTokens.fitnessDarkColorScheme())

    private fun assertPairsReadable(scheme: ColorScheme) {
        val pairs = mapOf(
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
            "surfaceContainerHighest" to (scheme.surfaceContainerHighest to scheme.onSurface),
            "inverseSurface" to (scheme.inverseSurface to scheme.inverseOnSurface),
        )
        val failures = pairs
            .mapValues { (_, colors) -> contrast(colors.first, colors.second) }
            .filterValues { it < WCAG_AA_BODY }
        assertTrue("Pairs below $WCAG_AA_BODY:1: $failures", failures.isEmpty())
    }

    private fun contrast(a: Color, b: Color): Double {
        val lighter = maxOf(a.luminance(), b.luminance())
        val darker = minOf(a.luminance(), b.luminance())
        return (lighter + 0.05) / (darker + 0.05)
    }

    private companion object {
        const val WCAG_AA_BODY = 4.5
    }
}
