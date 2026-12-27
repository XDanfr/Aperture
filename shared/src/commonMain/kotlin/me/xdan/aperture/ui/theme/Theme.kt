package me.xdan.aperture.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.tv.material3.ColorScheme
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import me.xdan.aperture.companion.protocol.PhoneColors
import me.xdan.aperture.ui.platform.rememberReducedMotion
import me.xdan.aperture.ui.theme.tokens.*

private val PurpleSurfaceRamp = tonalSurfaceRampFor(Primary, monochrome = false)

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
    background = PurpleSurfaceRamp.background,
    onBackground = PurpleSurfaceRamp.onBackground,
    surface = PurpleSurfaceRamp.surface,
    onSurface = PurpleSurfaceRamp.onSurface,
    surfaceVariant = PurpleSurfaceRamp.surfaceVariant,
    onSurfaceVariant = PurpleSurfaceRamp.onSurfaceVariant,
    border = PurpleSurfaceRamp.border,
    borderVariant = PurpleSurfaceRamp.borderVariant
)

/** resolved Material scheme + 7-step opaque tonal surface ramp for a theme configuration */
internal data class ResolvedApertureTheme(
    val scheme: ColorScheme,
    val ramp: ApertureSurfaceRamp
)

/** builds both the TV Material scheme and the full 7-step opaque tonal surface ramp outside composition. */
internal fun resolveApertureTheme(
    themeId: String,
    dynamicAccent: Color? = null,
    phoneColors: PhoneColors? = null
): ResolvedApertureTheme {
    val option = ApertureThemeOptions.firstOrNull { it.id == themeId } ?: ApertureThemeOptions.first()
    val seed: Color
    val scheme: ColorScheme
    if (themeId == PhoneThemeId && phoneColors != null) {
        seed = Color(phoneColors.primary)
        scheme = apertureDarkColorScheme(
            PhoneThemeId,
            seed,
            Color(phoneColors.inversePrimary),
            Color(phoneColors.secondary),
            Color(phoneColors.tertiary)
        )
    } else if (themeId == "dynamic") {
        seed = dynamicAccent ?: option.primary
        scheme = dynamicArtworkColorScheme(seed)
    } else {
        seed = option.primary
        scheme = apertureDarkColorScheme(
            themeId,
            option.primary,
            inversePrimaryForAccent(option.primary),
            option.secondary,
            option.tertiary
        )
    }
    val ramp = tonalSurfaceRampFor(seed = seed, monochrome = themeId == "classic")
    return ResolvedApertureTheme(scheme = scheme, ramp = ramp)
}

@Composable
fun ApertureTheme(
    themeId: String = "purple",
    dynamicAccent: Color? = null,
    phoneColors: PhoneColors? = null,
    motionFeel: MotionFeel = MotionFeel.EXPRESSIVE,
    reducedMotion: Boolean = rememberReducedMotion(),
    content: @Composable () -> Unit
) {
    val resolved = remember(themeId, dynamicAccent, phoneColors) {
        resolveApertureTheme(themeId, dynamicAccent, phoneColors)
    }
    AnimatedApertureTheme(
        target = resolved.scheme,
        targetRamp = resolved.ramp,
        isMaterialTv = themeId == "classic",
        motionFeel = motionFeel,
        reducedMotion = reducedMotion,
        content = content
    )
}

@Composable
private fun AnimatedApertureTheme(
    target: ColorScheme,
    targetRamp: ApertureSurfaceRamp,
    isMaterialTv: Boolean,
    motionFeel: MotionFeel,
    reducedMotion: Boolean,
    content: @Composable () -> Unit
) {
    val motion = remember(motionFeel, reducedMotion) {
        ApertureMotion(feel = motionFeel, reducedMotion = reducedMotion)
    }
    // M3E effects spring: dampingRatio = 1f, stiffness = 1600f (or snap under reduced motion)
    val spec = remember(motion) { motion.colorEffects<Color>() }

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

    // animate all surface, background, container, and border roles smoothly as well
    val background by animateColorAsState(target.background, spec, label = "themeBackground")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "themeOnBackground")
    val surface by animateColorAsState(target.surface, spec, label = "themeSurface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "themeOnSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "themeSurfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "themeOnSurfaceVariant")
    val border by animateColorAsState(target.border, spec, label = "themeBorder")
    val borderVariant by animateColorAsState(target.borderVariant, spec, label = "themeBorderVariant")

    val surfaceDim by animateColorAsState(targetRamp.surfaceDim, spec, label = "themeSurfaceDim")
    val surfaceBright by animateColorAsState(targetRamp.surfaceBright, spec, label = "themeSurfaceBright")
    val surfaceContainerLowest by animateColorAsState(targetRamp.surfaceContainerLowest, spec, label = "themeSurfaceContainerLowest")
    val surfaceContainerLow by animateColorAsState(targetRamp.surfaceContainerLow, spec, label = "themeSurfaceContainerLow")
    val surfaceContainer by animateColorAsState(targetRamp.surfaceContainer, spec, label = "themeSurfaceContainer")
    val surfaceContainerHigh by animateColorAsState(targetRamp.surfaceContainerHigh, spec, label = "themeSurfaceContainerHigh")
    val surfaceContainerHighest by animateColorAsState(targetRamp.surfaceContainerHighest, spec, label = "themeSurfaceContainerHighest")

    val scheme = target.copy(
        primary = primary,
        inversePrimary = inversePrimary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        border = border,
        borderVariant = borderVariant
    )
    val animatedRamp = ApertureSurfaceRamp(
        background = background,
        onBackground = onBackground,
        surface = surface,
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

    // Keep the static CompositionLocal's value stable throughout the fade. Only consumers
    // reading changed colour state need recomposition; spacing, motion and shape readers skip it
    val tokens = remember {
        ApertureTokens(
            colorScheme = scheme.toApertureColorScheme(animatedRamp),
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
        tokens.colorScheme.updateFromMaterial(scheme, animatedRamp)
        tokens.motion = motion
        tokens.brandAccent = if (isMaterialTv) Primary else primary
        tokens.isMaterialTv = isMaterialTv
    }
    CompositionLocalProvider(LocalApertureTokens provides tokens) {
        MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
    }
}

/**
 * accessor for Aperture expressive tokens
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
 * maps TV Material 3 color scheme + opaque tonal surface ramp to Aperture's expressive semantic roles.
 */
internal fun ColorScheme.toApertureColorScheme(ramp: ApertureSurfaceRamp): ApertureColorScheme {
    return ApertureColorScheme(
        surfaceBright = ramp.surfaceBright,
        surfaceDim = ramp.surfaceDim,
        surfaceContainerLowest = ramp.surfaceContainerLowest,
        surfaceContainer = ramp.surfaceContainer,
        surfaceContainerLow = ramp.surfaceContainerLow,
        surfaceContainerHigh = ramp.surfaceContainerHigh,
        surfaceContainerHighest = ramp.surfaceContainerHighest,

        // semantic roles backed by rich, distinct opaque tonal containers
        mediaCardBackground = ramp.surfaceContainer,
        focusedMediaCardBackground = primaryContainer,
        heroBackground = ramp.surfaceContainerLow,
        playbackOverlay = ramp.surfaceContainerLowest.copy(alpha = 0.88f),
        metadataBackground = ramp.surfaceContainerHigh.copy(alpha = 0.78f),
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

/**
 * builds the TV Material roles without a composition, including each accent's opaque
 * HCT container roles and seed-tinted opaque tonal surfaces
 */
internal fun apertureDarkColorScheme(
    themeId: String,
    primary: Color,
    inversePrimary: Color,
    secondary: Color,
    tertiary: Color
): ColorScheme {
    if (themeId == "purple") return DarkColorScheme

    val ramp = tonalSurfaceRampFor(seed = primary, monochrome = themeId == "classic")
    if (themeId == "classic") {
        return darkColorScheme(
            primary = Color.White,
            inversePrimary = inversePrimary,
            onPrimary = Color(0xFF1A191C),
            primaryContainer = Color(0xFFE7E2E8),
            onPrimaryContainer = Color(0xFF3E3A40),
            secondary = secondary,
            onSecondary = Color(0xFF1A191C),
            secondaryContainer = Color(0xFF3A373E),
            onSecondaryContainer = Color(0xFFEAE5EC),
            tertiary = tertiary,
            onTertiary = Color(0xFF1F1A20),
            tertiaryContainer = Color(0xFF423D46),
            onTertiaryContainer = Color(0xFFEDE6F0),
            error = Error,
            onError = OnError,
            errorContainer = ErrorContainer,
            onErrorContainer = OnErrorContainer,
            background = ramp.background,
            onBackground = ramp.onBackground,
            surface = ramp.surface,
            onSurface = ramp.onSurface,
            surfaceVariant = ramp.surfaceVariant,
            onSurfaceVariant = ramp.onSurfaceVariant,
            border = ramp.border,
            borderVariant = ramp.borderVariant
        )
    }

    // opaque HCT-derived tonal container and on-accent roles for every coloured preset
    val pRoles = materialColorRoles(primary.copy(alpha = 1f).toArgb(), isLightTheme = false)
    val sRoles = materialColorRoles(secondary.copy(alpha = 1f).toArgb(), isLightTheme = false)
    val tRoles = materialColorRoles(tertiary.copy(alpha = 1f).toArgb(), isLightTheme = false)

    return darkColorScheme(
        primary = primary,
        inversePrimary = inversePrimary,
        onPrimary = Color(pRoles.onAccent),
        primaryContainer = Color(pRoles.accentContainer),
        onPrimaryContainer = Color(pRoles.onAccentContainer),
        secondary = secondary,
        onSecondary = Color(sRoles.onAccent),
        secondaryContainer = Color(sRoles.accentContainer),
        onSecondaryContainer = Color(sRoles.onAccentContainer),
        tertiary = tertiary,
        onTertiary = Color(tRoles.onAccent),
        tertiaryContainer = Color(tRoles.accentContainer),
        onTertiaryContainer = Color(tRoles.onAccentContainer),
        error = Error,
        onError = OnError,
        errorContainer = ErrorContainer,
        onErrorContainer = OnErrorContainer,
        background = ramp.background,
        onBackground = ramp.onBackground,
        surface = ramp.surface,
        onSurface = ramp.onSurface,
        surfaceVariant = ramp.surfaceVariant,
        onSurfaceVariant = ramp.onSurfaceVariant,
        border = ramp.border,
        borderVariant = ramp.borderVariant
    )
}

private fun ApertureColorScheme.updateFromMaterial(scheme: ColorScheme, ramp: ApertureSurfaceRamp) {
    surfaceBright = ramp.surfaceBright
    surfaceDim = ramp.surfaceDim
    surfaceContainerLowest = ramp.surfaceContainerLowest
    surfaceContainer = ramp.surfaceContainer
    surfaceContainerLow = ramp.surfaceContainerLow
    surfaceContainerHigh = ramp.surfaceContainerHigh
    surfaceContainerHighest = ramp.surfaceContainerHighest
    mediaCardBackground = ramp.surfaceContainer
    focusedMediaCardBackground = scheme.primaryContainer
    heroBackground = ramp.surfaceContainerLow
    playbackOverlay = ramp.surfaceContainerLowest.copy(alpha = 0.88f)
    metadataBackground = ramp.surfaceContainerHigh.copy(alpha = 0.78f)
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
