package me.xdan.aperture.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import me.xdan.aperture.data.artwork.isVeryDarkLogo
import me.xdan.aperture.data.artwork.readablePixels
import me.xdan.aperture.ui.theme.HeroGradientEnd

/**
 * Multi-layer dark scrim behind spotlight logos, titles, and action buttons so artwork stays
 * vibrant in the upper right while text and logos stay crisp against bright scenes
 */
@Composable
fun HeroScrimOverlay(
    rounded: Boolean,
    modifier: Modifier = Modifier
) {
    val bottomEnd = if (rounded) Color.Black.copy(alpha = 0.80f) else HeroGradientEnd
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.32f to Color.Black.copy(alpha = if (rounded) 0.12f else 0.16f),
                            0.62f to Color.Black.copy(alpha = if (rounded) 0.44f else 0.52f),
                            1.0f to bottomEnd
                        )
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.46f),
                            0.48f to Color.Black.copy(alpha = 0.16f),
                            0.85f to Color.Transparent,
                            1.0f to Color.Transparent
                        )
                    )
                )
        )
    }
}

/**
 * Renders a film or TV clearlogo (from a TMDB path or Jellyfin URL). Keeps [fallback] visible
 * until the logo loads (and whenever no logo exists or loading fails), tints overwhelmingly dark
 * logos crisp white so they don't disappear into dark scrims, and optionally lays down a soft
 * feathered dark glow right behind the logo for extra legibility over bright patches
 */
@Composable
fun TitleLogo(
    logoPathOrUrl: String?,
    title: String,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 88.dp,
    maxWidth: Dp = 360.dp,
    alignment: Alignment = Alignment.BottomStart,
    backdropGlow: Boolean = true,
    onResolved: (() -> Unit)? = null,
    fallback: @Composable () -> Unit
) {
    val url = remember(logoPathOrUrl) { artworkUrl(logoPathOrUrl, "w500") }
    if (url == null) {
        androidx.compose.runtime.LaunchedEffect(logoPathOrUrl) { onResolved?.invoke() }
        Box(modifier = modifier, contentAlignment = alignment) { fallback() }
        return
    }
    var loaded by remember(url) { mutableStateOf(false) }
    var failed by remember(url) { mutableStateOf(false) }
    var tintWhite by remember(url) { mutableStateOf(false) }
    val context = LocalPlatformContext.current
    val request = remember(url, context) {
        ImageRequest.Builder(context)
            .data(url)
            .readablePixels()
            .crossfade(false)
            .build()
    }
    val logoAlpha by animateFloatAsState(
        targetValue = if (loaded && !failed) 1f else 0f,
        animationSpec = tween(220),
        label = "titleLogoAlpha"
    )
    val glowModifier = if (backdropGlow && loaded && !failed) {
        Modifier.drawBehind {
            val radius = maxOf(size.width, size.height) * 0.68f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.28f),
                        Color.Black.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.52f),
                    radius = radius.coerceAtLeast(1f)
                )
            )
        }
    } else Modifier

    Box(modifier = modifier, contentAlignment = alignment) {
        if (!loaded || failed) {
            fallback()
        }
        if (!failed) {
            AsyncImage(
                model = request,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                alignment = alignment,
                colorFilter = if (tintWhite) ColorFilter.tint(Color.White, BlendMode.SrcIn) else null,
                onSuccess = { state ->
                    tintWhite = runCatching { state.result.image.isVeryDarkLogo() }.getOrDefault(false)
                    loaded = true
                    onResolved?.invoke()
                },
                onError = {
                    failed = true
                    onResolved?.invoke()
                },
                modifier = Modifier
                    .widthIn(max = maxWidth)
                    .heightIn(max = maxHeight)
                    .then(glowModifier)
                    .padding(horizontal = if (backdropGlow) 4.dp else 0.dp, vertical = if (backdropGlow) 2.dp else 0.dp)
                    .alpha(logoAlpha)
            )
        }
    }
}
