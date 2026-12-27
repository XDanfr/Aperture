package me.xdan.aperture.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Typography

/**
 * TV-oriented Material 3 Expressive editorial type scale for Aperture
 *
 * uses bold, tight-tracked Display and Headline styles for immediate visual
 * hierarchy at 10-foot viewing distance, paired with calm supporting copy
 * and tabular-numeral helpers for timers, clocks, and counters
 */
val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 50.sp,
        lineHeight = 56.sp,
        letterSpacing = (-0.6).sp
    ),
    displayMedium = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.4).sp
    ),
    displaySmall = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.15).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.1).sp
    ),
    titleLarge = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.35.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.4.sp
    ),
    labelLarge = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ApertureBrandFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
)

/**
 * Opt-in Material 3 Expressive emphasized typography roles for hero moments,
 * featured spotlight titles, clocks, and playback timers (`tnum`)
 */
object ApertureEmphasizedType {
    val displayLarge: TextStyle = Typography.displayLarge.copy(
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.8).sp
    )
    val displayMedium: TextStyle = Typography.displayMedium.copy(
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp
    )
    val displaySmall: TextStyle = Typography.displaySmall.copy(
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.35).sp
    )
    val headlineLarge: TextStyle = Typography.headlineLarge.copy(
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.3).sp
    )
    val headlineMedium: TextStyle = Typography.headlineMedium.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    )
    val titleLarge: TextStyle = Typography.titleLarge.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.1).sp
    )
    val labelLarge: TextStyle = Typography.labelLarge.copy(
        fontWeight = FontWeight.Bold
    )

    /** ambient clock readout with fixed-width tabular numerals to prevent jitter */
    val clockDisplay: TextStyle = Typography.headlineMedium.copy(
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    )

    /** large seek preview or countdown timer with tabular numerals */
    val timerLarge: TextStyle = Typography.titleLarge.copy(
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    )

    /** standard OSD elapsed/duration readout with tabular numerals */
    val timerMedium: TextStyle = Typography.bodyMedium.copy(
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    )

    /** compact numeric counters, percentages, and sync offsets with tabular numerals */
    val numericLabel: TextStyle = Typography.labelLarge.copy(
        fontFeatureSettings = "tnum"
    )
}
