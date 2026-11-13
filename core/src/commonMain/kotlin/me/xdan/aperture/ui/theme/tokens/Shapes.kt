package me.xdan.aperture.ui.theme.tokens

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * semantic shape tokens for Aperture
 *
 * the shape language is intentionally small: softer artwork corners, larger
 * immersive surfaces, and pill-shaped actions give Aperture expressive variety
 * without making every element look like a different component
 */
data class ApertureShapes(
    /** artwork and media-card shape */
    val poster: CornerBasedShape = RoundedCornerShape(12.dp),

    /** large immersive surfaces such as hero artwork and featured content */
    val hero: CornerBasedShape = RoundedCornerShape(32.dp),

    /** primary action shape */
    val button: CornerBasedShape = RoundedCornerShape(50),

    /** modal and dialog surface shape */
    val dialog: CornerBasedShape = RoundedCornerShape(28.dp),

    /** menus and contextual surfaces */
    val menu: CornerBasedShape = RoundedCornerShape(24.dp),

    /** compact tags and metadata controls */
    val chip: CornerBasedShape = RoundedCornerShape(50)
)
