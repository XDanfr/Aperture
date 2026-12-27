package me.xdan.aperture.ui.theme.tokens

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.tv.material3.Typography
import me.xdan.aperture.ui.theme.ApertureEmphasizedType

/**
 * semantic typography tokens for Aperture
 *
 * the base TV Material typography keeps the complete M3 hierarchy intact while
 * exposing semantic editorial, emphasized, and tabular-numeral styles
 */
data class ApertureTypography(
    val base: Typography = Typography()
) {
    /** large, brand-forward title used for hero content (emphasized weight) */
    val heroTitle: TextStyle = ApertureEmphasizedType.displayMedium

    /** section heading used to separate shelves and major content groups (emphasized weight) */
    val sectionTitle: TextStyle = ApertureEmphasizedType.titleLarge

    /** compact title for media, dialogs, and supporting surfaces */
    val mediaTitle: TextStyle = base.titleMedium

    /** supporting metadata that should remain quiet beside artwork and titles */
    val metadata: TextStyle = base.bodySmall

    /** primary action label used by buttons and other controls (emphasized weight) */
    val actionLabel: TextStyle = base.labelLarge.copy(fontWeight = FontWeight.SemiBold)

    /** small contextual label used sparingly above or beside content */
    val eyebrow: TextStyle = base.labelMedium

    /** emphasized display/headline helpers matching M3 Expressive emphasized scale */
    val displayLargeEmphasized: TextStyle = ApertureEmphasizedType.displayLarge
    val displayMediumEmphasized: TextStyle = ApertureEmphasizedType.displayMedium
    val displaySmallEmphasized: TextStyle = ApertureEmphasizedType.displaySmall
    val headlineMediumEmphasized: TextStyle = ApertureEmphasizedType.headlineMedium
    val titleLargeEmphasized: TextStyle = ApertureEmphasizedType.titleLarge
    val titleMediumEmphasized: TextStyle = base.titleMedium.copy(fontWeight = FontWeight.SemiBold)
    val labelLargeEmphasized: TextStyle = ApertureEmphasizedType.labelLarge
    val labelMediumEmphasized: TextStyle = base.labelMedium.copy(fontWeight = FontWeight.SemiBold)

    /** Tabular-numeral clock display for Ambient Mode */
    val clockDisplay: TextStyle = ApertureEmphasizedType.clockDisplay

    /** Tabular-numeral large timer for seek previews and countdowns */
    val timerLarge: TextStyle = ApertureEmphasizedType.timerLarge

    /** Tabular-numeral elapsed/duration readout for player OSDs */
    val timerMedium: TextStyle = ApertureEmphasizedType.timerMedium

    /** Tabular-numeral label for counters, percentages, and sync offsets */
    val numericLabel: TextStyle = ApertureEmphasizedType.numericLabel
}
