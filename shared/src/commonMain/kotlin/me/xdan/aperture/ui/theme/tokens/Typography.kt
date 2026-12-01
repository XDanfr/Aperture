package me.xdan.aperture.ui.theme.tokens

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.tv.material3.Typography

/**
 * semantic typography tokens for Aperture
 *
 * the base TV Material typography keeps the complete M3 hierarchy intact while
 * exposing semantic and emphasized styles for the places where Aperture needs extra emphasis
 */
data class ApertureTypography(
    val base: Typography = Typography()
) {
    /** large, brand-forward title used for hero content (emphasized weight) */
    val heroTitle: TextStyle = base.displayMedium.copy(fontWeight = FontWeight.Bold)

    /** section heading used to separate shelves and major content groups (emphasized weight) */
    val sectionTitle: TextStyle = base.titleLarge.copy(fontWeight = FontWeight.SemiBold)

    /** compact title for media, dialogs, and supporting surfaces */
    val mediaTitle: TextStyle = base.titleMedium

    /** supporting metadata that should remain quiet beside artwork and titles */
    val metadata: TextStyle = base.bodySmall

    /** primary action label used by buttons and other controls (emphasized weight) */
    val actionLabel: TextStyle = base.labelLarge.copy(fontWeight = FontWeight.SemiBold)

    /** small contextual label used sparingly above or beside content */
    val eyebrow: TextStyle = base.labelMedium

    /** emphasized display/headline helpers matching M3 Expressive emphasized scale */
    val displayLargeEmphasized: TextStyle = base.displayLarge.copy(fontWeight = FontWeight.Bold)
    val displayMediumEmphasized: TextStyle = base.displayMedium.copy(fontWeight = FontWeight.Bold)
    val displaySmallEmphasized: TextStyle = base.displaySmall.copy(fontWeight = FontWeight.Bold)
    val headlineMediumEmphasized: TextStyle = base.headlineMedium.copy(fontWeight = FontWeight.Bold)
    val titleLargeEmphasized: TextStyle = base.titleLarge.copy(fontWeight = FontWeight.Bold)
    val titleMediumEmphasized: TextStyle = base.titleMedium.copy(fontWeight = FontWeight.SemiBold)
    val labelLargeEmphasized: TextStyle = base.labelLarge.copy(fontWeight = FontWeight.SemiBold)
    val labelMediumEmphasized: TextStyle = base.labelMedium.copy(fontWeight = FontWeight.SemiBold)
}
