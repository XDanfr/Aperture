package me.xdan.aperture.ui.theme.tokens

import androidx.compose.ui.graphics.Color

/**
 * semantic color roles for Aperture
 *
 * these roles provide a level of abstraction over Material 3 roles,
 * allowing for specific TV-optimized adjustments without breaking
 * the base Material theme
 */
data class ApertureColorScheme(
    // expressive base roles
    val surfaceBright: Color,
    val surfaceDim: Color,
    val surfaceContainer: Color,
    val surfaceContainerLow: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,

    // semantic roles :)
    val mediaCardBackground: Color,
    val focusedMediaCardBackground: Color,
    val heroBackground: Color,
    val playbackOverlay: Color,
    val metadataBackground: Color,
    val shelfBackground: Color,
    
    // core brand
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color
)
