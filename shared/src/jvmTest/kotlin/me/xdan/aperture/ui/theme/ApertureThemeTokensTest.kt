package me.xdan.aperture.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import me.xdan.aperture.ui.theme.tokens.ApertureCornerRadius
import me.xdan.aperture.ui.theme.tokens.connectedSegmentCorners
import me.xdan.aperture.ui.theme.tokens.nestedRadius
import me.xdan.aperture.ui.theme.tokens.nestedRoundedShape
import me.xdan.aperture.ui.theme.tokens.segmentedItemShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class ApertureThemeTokensTest {

    @Test
    fun allThemePresetsMeetWcagTextAndBorderContrast() {
        val dynamicSeeds = listOf(
            Color(0xFFE06C75),
            Color(0xFF56B6C2),
            Color(0xFFE5C07B)
        )
        val cases = buildList {
            ApertureThemeOptions.forEach { option ->
                add(option.id to resolveApertureTheme(option.id))
            }
            dynamicSeeds.forEachIndexed { idx, seed ->
                add("dynamic#$idx" to resolveApertureTheme(DynamicThemeId, dynamicAccent = seed))
            }
        }

        cases.forEach { (label, resolved) ->
            val scheme = resolved.scheme
            val ramp = resolved.ramp

            assertContrastAtLeast(4.5, scheme.onBackground, scheme.background, "$label onBackground/background")
            assertContrastAtLeast(4.5, scheme.onSurface, scheme.surface, "$label onSurface/surface")
            assertContrastAtLeast(4.5, ramp.onSurface, ramp.surfaceDim, "$label onSurface/surfaceDim")
            assertContrastAtLeast(4.5, ramp.onSurface, ramp.surfaceBright, "$label onSurface/surfaceBright")
            assertContrastAtLeast(4.5, ramp.onSurface, ramp.surfaceContainerLowest, "$label onSurface/surfaceContainerLowest")
            assertContrastAtLeast(4.5, ramp.onSurface, ramp.surfaceContainerLow, "$label onSurface/surfaceContainerLow")
            assertContrastAtLeast(4.5, ramp.onSurface, ramp.surfaceContainer, "$label onSurface/surfaceContainer")
            assertContrastAtLeast(4.5, ramp.onSurface, ramp.surfaceContainerHigh, "$label onSurface/surfaceContainerHigh")
            assertContrastAtLeast(4.5, ramp.onSurface, ramp.surfaceContainerHighest, "$label onSurface/surfaceContainerHighest")

            assertContrastAtLeast(4.5, scheme.onSurfaceVariant, scheme.surface, "$label onSurfaceVariant/surface")
            assertContrastAtLeast(4.5, scheme.onSurfaceVariant, scheme.surfaceVariant, "$label onSurfaceVariant/surfaceVariant")
            assertContrastAtLeast(4.5, ramp.onSurfaceVariant, ramp.surfaceContainer, "$label onSurfaceVariant/surfaceContainer")
            assertContrastAtLeast(4.5, ramp.onSurfaceVariant, ramp.surfaceContainerHigh, "$label onSurfaceVariant/surfaceContainerHigh")

            assertContrastAtLeast(4.5, scheme.onPrimary, scheme.primary, "$label onPrimary/primary")
            assertContrastAtLeast(4.5, scheme.onPrimaryContainer, scheme.primaryContainer, "$label onPrimaryContainer/primaryContainer")
            assertContrastAtLeast(4.5, scheme.onSecondary, scheme.secondary, "$label onSecondary/secondary")
            assertContrastAtLeast(4.5, scheme.onSecondaryContainer, scheme.secondaryContainer, "$label onSecondaryContainer/secondaryContainer")
            assertContrastAtLeast(4.5, scheme.onTertiary, scheme.tertiary, "$label onTertiary/tertiary")
            assertContrastAtLeast(4.5, scheme.onTertiaryContainer, scheme.tertiaryContainer, "$label onTertiaryContainer/tertiaryContainer")
            assertContrastAtLeast(4.5, scheme.onError, scheme.error, "$label onError/error")
            assertContrastAtLeast(4.5, scheme.onErrorContainer, scheme.errorContainer, "$label onErrorContainer/errorContainer")

            assertContrastAtLeast(3.0, scheme.border, scheme.background, "$label border/background")
            assertContrastAtLeast(3.0, scheme.border, scheme.surface, "$label border/surface")
            assertContrastAtLeast(3.0, ramp.border, ramp.surfaceContainer, "$label border/surfaceContainer")
            assertContrastAtLeast(3.0, scheme.primary, scheme.background, "$label primary/background")
            assertContrastAtLeast(3.0, scheme.primary, ramp.surfaceContainer, "$label primary/surfaceContainer")

            // verify tonal surface ramp steps remain distinct and monotonically ordered
            val orderedSteps = listOf(
                ramp.surfaceContainerLowest,
                ramp.surfaceDim,
                ramp.surface,
                ramp.surfaceContainerLow,
                ramp.surfaceContainer,
                ramp.surfaceContainerHigh,
                ramp.surfaceContainerHighest,
                ramp.surfaceBright
            ).map(::relativeLuminance)
            orderedSteps.zipWithNext().forEachIndexed { idx, (lower, higher) ->
                assertTrue(
                    "$label surface ramp step $idx ($lower) must be darker than step ${idx + 1} ($higher)",
                    lower < higher
                )
            }
        }
    }

    @Test
    fun nestedRadiusAndShapeHelpersComputeOpticalRadii() {
        assertEquals(10.dp, nestedRadius(outer = 26.dp, padding = 16.dp))
        assertEquals(
            ApertureCornerRadius.extraSmall,
            nestedRadius(outer = 12.dp, padding = 16.dp)
        )
        assertEquals(
            8.dp,
            nestedRadius(outer = 10.dp, padding = 8.dp, minRadius = 8.dp)
        )
        assertEquals(
            RoundedCornerShape(14.dp),
            nestedRoundedShape(outer = 26.dp, padding = 12.dp)
        )
    }

    @Test
    fun segmentedItemShapeMatchesM3ESpec() {
        val outer = ApertureCornerRadius.segmentedOuter
        val inner = ApertureCornerRadius.segmentedInner

        assertEquals(RoundedCornerShape(outer), segmentedItemShape(index = 0, count = 1))
        assertEquals(
            RoundedCornerShape(topStart = outer, topEnd = outer, bottomEnd = inner, bottomStart = inner),
            segmentedItemShape(index = 0, count = 3)
        )
        assertEquals(RoundedCornerShape(inner), segmentedItemShape(index = 1, count = 3))
        assertEquals(
            RoundedCornerShape(topStart = inner, topEnd = inner, bottomEnd = outer, bottomStart = outer),
            segmentedItemShape(index = 2, count = 3)
        )
        assertThrows(IllegalArgumentException::class.java) {
            segmentedItemShape(index = 0, count = 0)
        }
    }

    @Test
    fun connectedSegmentCornersMorphSelectedIntoPill() {
        val outer = ApertureCornerRadius.segmentedOuter
        val inner = ApertureCornerRadius.connectedInner

        assertEquals(
            RoundedCornerShape(topStart = outer, topEnd = inner, bottomEnd = inner, bottomStart = outer),
            connectedSegmentCorners(index = 0, count = 2, selected = false)
        )
        assertEquals(
            RoundedCornerShape(topStart = inner, topEnd = outer, bottomEnd = outer, bottomStart = inner),
            connectedSegmentCorners(index = 1, count = 2, selected = false)
        )
        assertEquals(
            RoundedCornerShape(inner),
            connectedSegmentCorners(index = 1, count = 3, selected = false)
        )
        assertEquals(
            RoundedCornerShape(outer),
            connectedSegmentCorners(index = 0, count = 2, selected = true)
        )
        assertEquals(
            RoundedCornerShape(outer),
            connectedSegmentCorners(index = 0, count = 1, selected = false)
        )
        assertThrows(IllegalArgumentException::class.java) {
            connectedSegmentCorners(index = 0, count = 0)
        }
    }

    private fun assertContrastAtLeast(minimum: Double, foreground: Color, background: Color, label: String) {
        val ratio = contrastRatio(foreground, background)
        assertTrue(
            "Expected $label contrast >= $minimum:1, but was ${"%.2f".format(ratio)}:1",
            ratio >= minimum
        )
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val la = relativeLuminance(a)
        val lb = relativeLuminance(b)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linear(channel: Float): Double =
            if (channel <= 0.04045f) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
        return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
    }
}
