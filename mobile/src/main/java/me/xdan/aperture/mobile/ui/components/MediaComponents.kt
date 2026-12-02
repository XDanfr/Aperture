package me.xdan.aperture.mobile.ui.components

import androidx.compose.runtime.mutableIntStateOf
import me.xdan.aperture.ui.theme.seasonalSnowCap

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import me.xdan.aperture.companion.protocol.tmdbImageUrl
import me.xdan.aperture.mobile.data.LibraryEntry
import me.xdan.aperture.mobile.ui.theme.CompanionMotion
import me.xdan.aperture.ui.artwork.LOGO_CONTRAST_SAMPLE_SIZE
import me.xdan.aperture.ui.artwork.isVeryDarkLogoPixels
import me.xdan.aperture.ui.artwork.isVeryLightLogoPixels

/** M3 corner scale steps used across the companion */
object CompanionShapes {
    val poster = RoundedCornerShape(16.dp)
    val posterSmall = RoundedCornerShape(14.dp)
    val hero = RoundedCornerShape(28.dp)
    val sheetArtwork = RoundedCornerShape(20.dp)
    val card = RoundedCornerShape(24.dp)
}

/** tactile spring press scale for cards and interactive thumbnails */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.955f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = CompanionMotion.brandFastSpatial(),
        label = "pressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** TMDB artwork, streamed from TMDB's CDN with smooth crossfade; a quiet placeholder while loading or missing. */
@Composable
fun Artwork(
    path: String?,
    modifier: Modifier = Modifier,
    size: String = "w342",
    contentDescription: String? = null
) {
    val url = tmdbImageUrl(path, size)
    val placeholder: @Composable () -> Unit = {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Movie,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            )
        }
    }
    if (url == null) {
        Box(modifier) { placeholder() }
    } else {
        val context = LocalContext.current
        val request = remember(url) {
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(220)
                .build()
        }
        SubcomposeAsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            loading = { placeholder() },
            error = { placeholder() }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PosterCard(
    title: String,
    posterPath: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    progress: Float? = null,
    badge: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    var shed by remember { mutableIntStateOf(0) }
    Column(
        modifier
            .seasonalSnowCap(cornerInset = 12.dp, maxHeight = 3.6.dp, shedVersion = shed, seedBias = title.hashCode(), catchChance = 0.42f)
            .pressScale(interactionSource)
            .clip(CompanionShapes.poster)
            .clickable(interactionSource = interactionSource, indication = null, onClick = { shed++; onClick() })
    ) {
        Box {
            Artwork(
                path = posterPath,
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(CompanionShapes.poster)
                    .border(
                        width = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                        shape = CompanionShapes.poster
                    )
            )
            if (badge != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                ) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            if (progress != null && progress > 0f) {
                LinearWavyProgressIndicator(
                    progress = { progress },
                    waveSpeed = 0.dp,
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(8.dp)
                )
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp, start = 2.dp, end = 2.dp)
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

/** consistent M3 Expressive header used across Library, Discover, custom tabs, and Settings */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = if (onBack != null) 4.dp else 16.dp,
                end = 8.dp,
                top = 4.dp,
                bottom = 4.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.width(4.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = if (onBack != null) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            content = actions
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
fun PosterRow(
    title: String,
    entries: List<LibraryEntry>,
    onOpen: (LibraryEntry) -> Unit
) {
    if (entries.isEmpty()) return
    Column {
        SectionTitle(title)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(entries, key = { it.key }) { entry ->
                PosterCard(
                    title = entry.title,
                    posterPath = entry.posterPath,
                    onClick = { onOpen(entry) },
                    modifier = Modifier.width(124.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** tonal pill badge for subtle status or metadata callouts */
@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSecondaryContainer,
    border: BorderStroke? = null
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** centred empty or error state with a sculpted M3E medallion and optional action */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExpressiveShapeMedallion(
            shape = MaterialShapes.SoftBurst.toShape(),
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            size = 64.dp,
            ambientSway = true,
        ) {
            Icon(
                imageVector = Icons.Rounded.VideoLibrary,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(title, style = CompanionEmphasizedType.titleEmphasized)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        action?.invoke()
    }
}

@Composable
fun DotSeparatedRow(parts: List<String>, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            parts.joinToString("  ·  "),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

val PosterGridMinSize = 96.dp
val IconSizeSmall = Modifier.size(18.dp)

/**
 * renders a film or TV clearlogo (from a TMDB path or Jellyfin URL) in the companion app
 * Falls back to [fallback] while loading or when unavailable/failed, and tints overwhelmingly
 * dark logos crisp white so they stay legible over dark scrims
 */
@Composable
fun TitleLogo(
    logoPathOrUrl: String?,
    title: String,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 72.dp,
    maxWidth: Dp = 280.dp,
    alignment: Alignment = Alignment.BottomStart,
    backdropGlow: Boolean = true,
    onDarkBackground: Boolean = true,
    fallback: @Composable () -> Unit
) {
    val url = remember(logoPathOrUrl) { tmdbImageUrl(logoPathOrUrl, "w500") }
    if (url == null) {
        Box(modifier = modifier, contentAlignment = alignment) { fallback() }
        return
    }
    var loaded by remember(url) { mutableStateOf(false) }
    var failed by remember(url) { mutableStateOf(false) }
    var tintColor by remember(url, onDarkBackground) { mutableStateOf<Color?>(null) }
    val context = LocalContext.current
    val request = remember(url, context) {
        ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .crossfade(false)
            .build()
    }
    val logoAlpha by animateFloatAsState(
        targetValue = if (loaded && !failed) 1f else 0f,
        animationSpec = tween(220),
        label = "mobileTitleLogoAlpha"
    )
    val glowModifier = if (backdropGlow && onDarkBackground && loaded && !failed) {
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
                colorFilter = tintColor?.let { ColorFilter.tint(it, BlendMode.SrcIn) },
                onSuccess = { state ->
                    val pixels = runCatching { state.result.drawable.sampleLogoPixels() }.getOrNull()
                    tintColor = if (pixels == null) null else when {
                        onDarkBackground && isVeryDarkLogoPixels(pixels) -> Color.White
                        !onDarkBackground && isVeryLightLogoPixels(pixels) -> Color(0xFF111014)
                        else -> null
                    }
                    loaded = true
                },
                onError = { failed = true },
                modifier = Modifier
                    .widthIn(max = maxWidth)
                    .heightIn(max = maxHeight)
                    .then(glowModifier)
                    .padding(horizontal = if (backdropGlow && onDarkBackground) 4.dp else 0.dp, vertical = if (backdropGlow && onDarkBackground) 2.dp else 0.dp)
                    .alpha(logoAlpha)
            )
        }
    }
}

private fun Drawable.sampleLogoPixels(): IntArray? {
    val source = (this as? BitmapDrawable)?.bitmap ?: run {
        val w = intrinsicWidth.coerceIn(1, LOGO_CONTRAST_SAMPLE_SIZE)
        val h = intrinsicHeight.coerceIn(1, LOGO_CONTRAST_SAMPLE_SIZE)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, w, h)
        draw(canvas)
        bmp
    }
    val scaled = Bitmap.createScaledBitmap(source, LOGO_CONTRAST_SAMPLE_SIZE, LOGO_CONTRAST_SAMPLE_SIZE, true)
    val readable = if (scaled.config == Bitmap.Config.HARDWARE) {
        scaled.copy(Bitmap.Config.ARGB_8888, false) ?: return null
    } else scaled
    return try {
        val pixels = IntArray(readable.width * readable.height)
        readable.getPixels(pixels, 0, readable.width, 0, 0, readable.width, readable.height)
        pixels
    } finally {
        if (readable !== scaled && readable !== source) readable.recycle()
        if (scaled !== source) scaled.recycle()
        if (this !is BitmapDrawable) source.recycle()
    }
}
