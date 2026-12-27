package me.xdan.aperture.ui.theme.tokens

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * the unified token system for Aperture
 *
 * combines color, typography, shape, motion, spacing, and elevation
 * into a single expressive layer. Keeping this instance stable across
 * theme animations prevents unnecessary recompositions in consumers
 * that only read spacing, shapes, or motion
 */
@Stable
class ApertureTokens(
    val colorScheme: ApertureColorScheme,
    val typography: ApertureTypography,
    val shapes: ApertureShapes,
    motion: ApertureMotion,
    val spacing: ApertureSpacing,
    val elevation: ApertureElevation,
    brandAccent: Color,
    isMaterialTv: Boolean
) {
    var motion by mutableStateOf(motion)
        internal set
    var brandAccent by mutableStateOf(brandAccent)
        internal set
    var isMaterialTv by mutableStateOf(isMaterialTv)
        internal set
}

/**
 * CompositionLocal for Aperture tokens
 */
val LocalApertureTokens = staticCompositionLocalOf<ApertureTokens> {
    error("No ApertureTokens provided")
}
