package me.xdan.aperture.ui.theme.tokens

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * semantic shape tokens for Aperture
 *
 * these tokens define the corner language of Aperture, optimized for
 * material 3 Expressive principles on a TV screen
 */
data class ApertureShapes(
    /**
     * shape used by poster artwork throughout Aperture
     *
     * chosen to preserve artwork while matching Material 3 Expressive
     * corner language. Usually a smaller radius to avoid cropping info.
     */
    val poster: CornerBasedShape = RoundedCornerShape(8.dp),

    /**
     * shape used for large banners and immersive content areas
     *
     * features a more pronounced rounding for a premium feel
     */
    val hero: CornerBasedShape = RoundedCornerShape(24.dp),

    /**
     * semantic shape for action buttons
     *
     * follows the pill-shaped expressive language for clear interactivity
     */
    val button: CornerBasedShape = RoundedCornerShape(50),

    /**
     * shape for immersive overlays and modal dialogs
     */
    val dialog: CornerBasedShape = RoundedCornerShape(28.dp)
)
