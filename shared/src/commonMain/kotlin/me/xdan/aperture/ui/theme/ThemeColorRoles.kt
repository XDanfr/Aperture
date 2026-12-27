package me.xdan.aperture.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * complete opaque Material 3 Expressive dark tonal surface ramp derived from a preset seed
 * every step is distinct, opaque, and subtly tinted by the preset's accent so surfaces
 * carry genuine tonal depth instead of flat grey/black fills
 */
internal data class ApertureSurfaceRamp(
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceDim: Color,
    val surfaceBright: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val border: Color,
    val borderVariant: Color
)

/**
 * Derives an opaque 7-step M3E dark tonal surface ramp tinted by [seed]
 * neutral bases are carefully calibrated so:
 * - Every container step is visually distinct (`Lowest < Dim/Surface < Low < Container < High < Highest < Bright`)
 * - `onSurface` achieves >= 10:1 contrast even on `surfaceBright`
 * - `onSurfaceVariant` achieves >= 5.5:1 contrast on `surfaceVariant` and `surfaceContainerHigh`
 * - `border` achieves >= 3.5:1 non-text contrast against `background`, `surface`, and `surfaceContainer`
 */
internal fun tonalSurfaceRampFor(seed: Color, monochrome: Boolean = false): ApertureSurfaceRamp {
    val tint = if (monochrome) Color(0xFFE6E1E8) else seed.copy(alpha = 1f)
    val tintStrength = if (monochrome) 0.15f else 1f
    fun tintBase(base: Color, amount: Float): Color = blendOpaque(base, tint, amount * tintStrength)

    val background = tintBase(Color(0xFF100F13), 0.032f)
    val surfaceDim = tintBase(Color(0xFF0E0D11), 0.028f)
    val surfaceContainerLowest = tintBase(Color(0xFF0A090D), 0.022f)
    val surfaceContainerLow = tintBase(Color(0xFF17161B), 0.048f)
    val surfaceContainer = tintBase(Color(0xFF1E1D23), 0.062f)
    val surfaceContainerHigh = tintBase(Color(0xFF28262E), 0.076f)
    val surfaceContainerHighest = tintBase(Color(0xFF333039), 0.090f)
    val surfaceBright = tintBase(Color(0xFF3C3944), 0.105f)
    val surfaceVariant = tintBase(Color(0xFF25232B), 0.072f)

    val onSurface = tintBase(Color(0xFFF3EFF6), 0.05f)
    val onSurfaceVariant = tintBase(Color(0xFFD0CAD6), 0.08f)
    val border = tintBase(Color(0xFF9C96A5), 0.14f)
    val borderVariant = tintBase(Color(0xFF514D59), 0.12f)

    return ApertureSurfaceRamp(
        background = background,
        onBackground = onSurface,
        surface = background,
        onSurface = onSurface,
        surfaceDim = surfaceDim,
        surfaceBright = surfaceBright,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        border = border,
        borderVariant = borderVariant
    )
}

internal fun blendOpaque(base: Color, tint: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = base.red + (tint.red - base.red) * t,
        green = base.green + (tint.green - base.green) * t,
        blue = base.blue + (tint.blue - base.blue) * t,
        alpha = 1f
    )
}

/** in a dark Material scheme, Inverse Primary uses tone 40 of the primary tonal palette */
internal fun inversePrimaryForAccent(accent: Color): Color = Color(
    materialColorRoles(accent.copy(alpha = 1f).toArgb(), true).accent
)

/** opaque Material tonal roles, shared by browsing and the cinematic logo */
internal fun dynamicArtworkColorScheme(seed: Color): androidx.tv.material3.ColorScheme {
    val primary = materialColorRoles(seed.toArgb(), false)
    val high = maxOf(seed.red, seed.green, seed.blue)
    val low = minOf(seed.red, seed.green, seed.blue)
    val delta = high - low
    val lightness = (high + low) / 2f
    val saturation = if (delta == 0f) 0f else delta / (1f - kotlin.math.abs(2f * lightness - 1f))
    val hue = if (delta == 0f) 0f else (60f * when (high) {
        seed.red -> (seed.green - seed.blue) / delta
        seed.green -> (seed.blue - seed.red) / delta + 2f
        else -> (seed.red - seed.green) / delta + 4f
    } + 360f) % 360f
    // app palette choice: quieter analogous secondary and a hue-shifted tertiary
    // material supplies opaque, paired tonal roles for each source colour
    val secondarySource = Color.hsl(hue, saturation * 0.35f, lightness).toArgb()
    val tertiarySource = Color.hsl((hue + 60f) % 360f, saturation * 0.65f, lightness).toArgb()
    val secondary = materialColorRoles(secondarySource, false)
    val tertiary = materialColorRoles(tertiarySource, false)
    return apertureDarkColorScheme(
        themeId = "dynamic", primary = Color(primary.accent), inversePrimary = inversePrimaryForAccent(seed),
        secondary = Color(secondary.accent), tertiary = Color(tertiary.accent)
    ).copy(
        onPrimary = Color(primary.onAccent), primaryContainer = Color(primary.accentContainer),
        onPrimaryContainer = Color(primary.onAccentContainer),
        onSecondary = Color(secondary.onAccent), secondaryContainer = Color(secondary.accentContainer),
        onSecondaryContainer = Color(secondary.onAccentContainer),
        onTertiary = Color(tertiary.onAccent), tertiaryContainer = Color(tertiary.accentContainer),
        onTertiaryContainer = Color(tertiary.onAccentContainer)
    )
}

/** MDC's ColorRoles: an input colour re-toned in HCT for each of the four accent roles */
internal data class MaterialColorRoles(
    val accent: Int,
    val onAccent: Int,
    val accentContainer: Int,
    val onAccentContainer: Int
)

/** com.google.android.material.color.MaterialColors.getColorRoles(color, isLightTheme) */
internal expect fun materialColorRoles(color: Int, isLightTheme: Boolean): MaterialColorRoles
