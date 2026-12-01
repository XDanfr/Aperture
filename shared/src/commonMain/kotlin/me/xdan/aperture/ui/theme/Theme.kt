package me.xdan.aperture.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import me.xdan.aperture.companion.protocol.PhoneColors
import androidx.tv.material3.ColorScheme
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import me.xdan.aperture.ui.theme.tokens.*

private val DarkColorScheme = darkColorScheme(
    primary = Primary,
    inversePrimary = InversePrimary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = Secondary,
    onSecondary = OnSecondary,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    tertiary = Tertiary,
    onTertiary = OnTertiary,
    tertiaryContainer = TertiaryContainer,
    onTertiaryContainer = OnTertiaryContainer,
    error = Error,
    onError = OnError,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
)

@Composable
fun ApertureTheme(
    themeId: String = "purple",
    dynamicAccent: Color? = null,
    phoneColors: PhoneColors? = null,
    content: @Composable () -> Unit
) {
    val target = remember(themeId, dynamicAccent, phoneColors) {
        val option = ApertureThemeOptions.firstOrNull { it.id == themeId } ?: ApertureThemeOptions.first()
        if (themeId == PhoneThemeId && phoneColors != null) {
            // a paired phone's Material You accents (its dark-theme roles)
            apertureDarkColorScheme(
                PhoneThemeId,
                Color(phoneColors.primary),
                Color(phoneColors.inversePrimary),
                Color(phoneColors.secondary),
                Color(phoneColors.tertiary)
            )
        } else if (themeId == "dynamic") {
            dynamicArtworkColorScheme(dynamicAccent ?: option.primary)
        } else {
            apertureDarkColorScheme(themeId, option.primary, inversePrimaryForAccent(option.primary), option.secondary, option.tertiary)
        }
    }
    AnimatedApertureTheme(target, themeId == "classic", content)
}

@Composable
private fun AnimatedApertureTheme(target: ColorScheme, isMaterialTv: Boolean, content: @Composable () -> Unit) {
    val motion = remember { ApertureMotion() }
    val spec = remember(motion) { motion.brandFastEffects<Color>() }
    val primary by animateColorAsState(target.primary, spec, label = "themePrimary")
    val inversePrimary by animateColorAsState(target.inversePrimary, spec, label = "themeInversePrimary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "themeOnPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "themePrimaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "themeOnPrimaryContainer")
    val secondary by animateColorAsState(target.secondary, spec, label = "themeSecondary")
    val onSecondary by animateColorAsState(target.onSecondary, spec, label = "themeOnSecondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "themeSecondaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "themeOnSecondaryContainer")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "themeTertiary")
    val onTertiary by animateColorAsState(target.onTertiary, spec, label = "themeOnTertiary")
    val tertiaryContainer by animateColorAsState(target.tertiaryContainer, spec, label = "themeTertiaryContainer")
    val onTertiaryContainer by animateColorAsState(target.onTertiaryContainer, spec, label = "themeOnTertiaryContainer")
    val scheme = target.copy(
        primary = primary, inversePrimary = inversePrimary, onPrimary = onPrimary,
        primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        secondary = secondary, onSecondary = onSecondary,
        secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary, onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer, onTertiaryContainer = onTertiaryContainer
    )
    // Keep the static CompositionLocal's value stable throughout the fade. Only consumers
    // reading changed colour state need recomposition; spacing, motion and shape readers skip it
    val tokens = remember {
        ApertureTokens(
            colorScheme = scheme.toApertureColorScheme(isMaterialTv),
            typography = ApertureTypography(Typography),
            shapes = ApertureShapes(),
            motion = motion,
            spacing = ApertureSpacing(),
            elevation = ApertureElevation(),
            brandAccent = if (isMaterialTv) Primary else primary,
            isMaterialTv = isMaterialTv
        )
    }
    SideEffect {
        tokens.colorScheme.updateFromMaterial(scheme, isMaterialTv)
        tokens.brandAccent = if (isMaterialTv) Primary else primary
        tokens.isMaterialTv = isMaterialTv
    }
    CompositionLocalProvider(LocalApertureTokens provides tokens) {
        MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
    }
}

/**
 * accessor for Aperture expressive tokens :p
 */
object ApertureTheme {
    val colorScheme: ApertureColorScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalApertureTokens.current.colorScheme

    val shapes: ApertureShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalApertureTokens.current.shapes

    val motion: ApertureMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalApertureTokens.current.motion

    val spacing: ApertureSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalApertureTokens.current.spacing

    val elevation: ApertureElevation
        @Composable
        @ReadOnlyComposable
        get() = LocalApertureTokens.current.elevation

    val typography: ApertureTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalApertureTokens.current.typography

    val brandAccent: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalApertureTokens.current.brandAccent

    val isMaterialTv: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalApertureTokens.current.isMaterialTv
}

/**
 * real 5-step M3 tonal dark surface hierarchy subtly tinted toward the active primary accent
 * (or neutral monochrome for Material TV / "classic")
 */
private data class TonalSurfaces(
    val dim: Color,
    val containerLowest: Color,
    val containerLow: Color,
    val container: Color,
    val containerHigh: Color,
    val containerHighest: Color,
    val bright: Color,
)

private fun computeTonalSurfaces(surface: Color, primary: Color, isMaterialTv: Boolean): TonalSurfaces {
    val neutral = if (isMaterialTv) Color(0xFF918E96) else primary
    return TonalSurfaces(
        dim = Color(0xFF0C0B0F),
        containerLowest = Color(0xFF0B0A0D),
        containerLow = lerp(Color(0xFF17151A), neutral, if (isMaterialTv) 0.015f else 0.025f),
        container = lerp(Color(0xFF1D1B21), neutral, if (isMaterialTv) 0.02f else 0.035f),
        containerHigh = lerp(Color(0xFF26232B), neutral, if (isMaterialTv) 0.025f else 0.05f),
        containerHighest = lerp(Color(0xFF312E37), neutral, if (isMaterialTv) 0.03f else 0.065f),
        bright = lerp(Color(0xFF3A3740), neutral, if (isMaterialTv) 0.03f else 0.05f),
    )
}

/**
 * maps standard TV Material 3 color scheme to Aperture's expressive semantic roles
 */
private fun ColorScheme.toApertureColorScheme(isMaterialTv: Boolean): ApertureColorScheme {
    val tonal = computeTonalSurfaces(surface, primary, isMaterialTv)
    return ApertureColorScheme(
        surfaceBright = tonal.bright,
        surfaceDim = tonal.dim,
        surfaceContainer = tonal.container,
        surfaceContainerLow = tonal.containerLow,
        surfaceContainerHigh = tonal.containerHigh,
        surfaceContainerHighest = tonal.containerHighest,

        // semantic roles
        mediaCardBackground = tonal.containerHigh,
        focusedMediaCardBackground = primaryContainer,
        heroBackground = surface,
        playbackOverlay = background.copy(alpha = 0.8f),
        metadataBackground = tonal.containerLow.copy(alpha = 0.72f),
        shelfBackground = Color.Transparent,

        // core brand
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        border = border,
        borderVariant = borderVariant
    )
}

/** builds the TV Material roles without a composition, including each accent's inverse role */
internal fun apertureDarkColorScheme(
    themeId: String,
    primary: Color,
    inversePrimary: Color,
    secondary: Color,
    tertiary: Color
): ColorScheme {
    return if (themeId == "purple") {
        DarkColorScheme
    } else {
        darkColorScheme(
            primary = primary,
            inversePrimary = inversePrimary,
            onPrimary = if (themeId == "classic") Color(0xFF1A191C) else Color(0xFF151218),
            primaryContainer = if (themeId == "classic") Color(0xFFE7E2E8) else primary.copy(alpha = 0.30f),
            onPrimaryContainer = if (themeId == "classic") Color(0xFF454047) else primary,
            secondary = secondary,
            onSecondary = Color(0xFF151218),
            secondaryContainer = if (themeId == "classic") Color(0xFFDCD7DE) else secondary.copy(alpha = 0.20f),
            onSecondaryContainer = if (themeId == "classic") Color(0xFF464047) else secondary,
            tertiary = tertiary,
            onTertiary = Color(0xFF20151A),
            tertiaryContainer = if (themeId == "classic") Color(0xFFD8D2D9) else tertiary.copy(alpha = 0.20f),
            onTertiaryContainer = if (themeId == "classic") Color(0xFF443D45) else tertiary,
            background = Color(0xFF111014),
            onBackground = Color(0xFFF1ECF2),
            surface = Color(0xFF111014),
            onSurface = Color(0xFFF1ECF2),
            surfaceVariant = Color(0xFF252229),
            onSurfaceVariant = Color(0xFFE6E0E8)
        )
    }
}

private fun ApertureColorScheme.updateFromMaterial(scheme: ColorScheme, isMaterialTv: Boolean) {
    val tonal = computeTonalSurfaces(scheme.surface, scheme.primary, isMaterialTv)
    surfaceBright = tonal.bright
    surfaceDim = tonal.dim
    surfaceContainer = tonal.container
    surfaceContainerLow = tonal.containerLow
    surfaceContainerHigh = tonal.containerHigh
    surfaceContainerHighest = tonal.containerHighest
    mediaCardBackground = tonal.containerHigh
    focusedMediaCardBackground = scheme.primaryContainer
    heroBackground = scheme.surface
    playbackOverlay = scheme.background.copy(alpha = 0.8f)
    metadataBackground = tonal.containerLow.copy(alpha = 0.72f)
    shelfBackground = Color.Transparent
    primary = scheme.primary
    onPrimary = scheme.onPrimary
    primaryContainer = scheme.primaryContainer
    onPrimaryContainer = scheme.onPrimaryContainer
    secondary = scheme.secondary
    background = scheme.background
    onBackground = scheme.onBackground
    surface = scheme.surface
    onSurface = scheme.onSurface
    surfaceVariant = scheme.surfaceVariant
    onSurfaceVariant = scheme.onSurfaceVariant
    border = scheme.border
    borderVariant = scheme.borderVariant
}
