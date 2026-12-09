package me.xdan.aperture.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.xdan.aperture.data.local.entity.MediaEntity
import me.xdan.aperture.data.remote.api.TmdbApi
import me.xdan.aperture.ui.platform.rememberScreenWidthDp
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureTheme
import me.xdan.aperture.ui.theme.seasonalSnowCap

/** A TMDB path at [size], or a full URL (e.g. a Jellyfin image) as it is. */
fun artworkUrl(pathOrUrl: String?, size: String): String? = pathOrUrl
    ?.takeIf { it.isNotBlank() }
    ?.let { if (it.startsWith("http://") || it.startsWith("https://")) it else TmdbApi.IMAGE_BASE_URL + size + it }

@Composable
fun MediaCard(
    media: MediaEntity,
    onClick: (FocusRequester) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    aspectRatio: Float = 2f / 3f,
    preferEpisodeStill: Boolean = false,
    progress: Float = 0f,
    focusScale: Float = 1.08f,
    drawerFocusRequester: FocusRequester? = null,
    onFocused: (FocusRequester) -> Unit = {},
    onLongClick: ((FocusRequester, Boolean) -> Unit)? = null
) {
    val artworkPath = if (preferEpisodeStill && media.type == "EPISODE") {
        media.stillPath
    } else {
        media.posterPath
    }
    val fallbackTitle = if (preferEpisodeStill && media.type == "EPISODE") {
        media.episodeTitle ?: buildString {
            media.seasonNumber?.let { append("S$it") }
            media.episodeNumber?.let { append("E$it") }
        }.ifBlank { media.title }
    } else {
        media.title
    }
    ArtworkCard(
        artwork = artworkUrl(artworkPath, "w500"),
        title = fallbackTitle,
        onClick = onClick,
        // A title whose file has gone is greyed out until it's found again or removed
        modifier = if (media.missingSince != null) modifier.graphicsLayer { alpha = 0.38f } else modifier,
        focusRequester = focusRequester,
        aspectRatio = aspectRatio,
        progress = progress,
        focusScale = focusScale,
        drawerFocusRequester = drawerFocusRequester,
        onFocused = onFocused,
        onLongClick = onLongClick
    )
}

/**
 * where a focused Jellyfin title names its artwork (an image URL), so Artwork Dynamic can theme
 * from it the way local cards do through their media id. Does nothing outside the browsing screens.
 */
val LocalActiveArtwork = androidx.compose.runtime.staticCompositionLocalOf<(String) -> Unit> { {} }

/**
 * what holding Select on a catalog card does when the card isn't given its own: the screen's
 * Jellyfin menu. Arguments are the item, the card, and whether the menu opens to its right.
 */
val LocalCatalogLongClick = androidx.compose.runtime.staticCompositionLocalOf<((me.xdan.aperture.domain.catalog.CatalogItem, FocusRequester, Boolean) -> Unit)?> { null }

/** A Jellyfin (or any catalog) item as a poster, or as a 16:9 still when [landscape] */
@Composable
fun CatalogCard(
    item: me.xdan.aperture.domain.catalog.CatalogItem,
    onClick: (FocusRequester) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    landscape: Boolean = false,
    focusScale: Float = 1.08f,
    drawerFocusRequester: FocusRequester? = null,
    onFocused: (FocusRequester) -> Unit = {},
    onLongClick: ((FocusRequester, Boolean) -> Unit)? = null
) {
    val activeArtwork = LocalActiveArtwork.current
    val screenLongClick = LocalCatalogLongClick.current
    val longClick = onLongClick ?: screenLongClick?.let { menu -> { requester: FocusRequester, toRight: Boolean -> menu(item, requester, toRight) } }
    ArtworkCard(
        artwork = if (landscape) item.thumb ?: item.backdrop ?: item.poster else item.poster,
        title = if (landscape) listOfNotNull(item.title, item.episodeLabel).joinToString(" · ") else item.title,
        onClick = onClick,
        modifier = modifier,
        focusRequester = focusRequester,
        aspectRatio = if (landscape) 16f / 9f else 2f / 3f,
        progress = item.progress,
        focusScale = focusScale,
        drawerFocusRequester = drawerFocusRequester,
        onFocused = { requester ->
            onFocused(requester)
            (item.backdrop ?: item.poster)?.let(activeArtwork)
        },
        onLongClick = longClick
    )
}

/** The focusable artwork tile behind every media card. [artwork] is a ready-to-load URL. */
@Composable
fun ArtworkCard(
    artwork: String?,
    title: String,
    onClick: (FocusRequester) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    aspectRatio: Float = 2f / 3f,
    progress: Float = 0f,
    focusScale: Float = 1.08f,
    drawerFocusRequester: FocusRequester? = null,
    onFocused: (FocusRequester) -> Unit = {},
    onLongClick: ((FocusRequester, Boolean) -> Unit)? = null
) {
    val fallbackTitle = title
    var isFocused by remember { mutableStateOf(false) }
    val internalFocusRequester = remember { FocusRequester() }
    val cardFocusRequester = focusRequester ?: internalFocusRequester
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isActive = isFocused || isHovered
    val scope = rememberCoroutineScope()
    var holdJob by remember { mutableStateOf<Job?>(null) }
    var longClickTriggered by remember { mutableStateOf(false) }
    val screenWidthDp = rememberScreenWidthDp()
    val density = LocalDensity.current
    val screenWidthPx = with(density) { screenWidthDp.dp.toPx() }
    val cardCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val platformContext = LocalPlatformContext.current
    val imageRequest = remember(artwork, platformContext) {
        if (artwork.isNullOrBlank()) null
        else ImageRequest.Builder(platformContext)
            .data(artwork)
            .crossfade(false)
            .build()
    }
    var snowShed by remember { mutableIntStateOf(0) }

    fun opensToRightNow(): Boolean = cardCoords[0]?.takeIf { it.isAttached }?.let {
        it.boundsInWindow().center.x < screenWidthPx / 2f
    } ?: true

    val effectiveFocusScale = if (usesMouse) 1.02f else focusScale
    val desktopCorner by animateDpAsState(
        targetValue = if (usesMouse && isActive) 22.dp else 16.dp,
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "cardCorner",
    )
    val cardShape = if (usesMouse) RoundedCornerShape(desktopCorner) else ApertureTheme.shapes.poster

    Box(
        modifier = modifier
            .aspectRatio(aspectRatio)
            .onGloballyPositioned { coordinates ->
                cardCoords[0] = if (coordinates.isAttached) coordinates else null
            }
            .zIndex(if (isActive) 1f else 0f)
            .then(if (usesMouse) Modifier else Modifier.focusGlow(isFocused))
    ) {
        Surface(
            onClick = {
                snowShed++
                me.xdan.aperture.ui.component.expressive.MorphOriginTracker.record(cardCoords[0])
                onClick(cardFocusRequester)
            },
            interactionSource = interactionSource,
            scale = ClickableSurfaceDefaults.scale(
                focusedScale = effectiveFocusScale
            ),
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (usesMouse && onLongClick != null) {
                        Modifier.pointerInput(onLongClick) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                        event.changes.forEach { it.consume() }
                                        onLongClick(cardFocusRequester, opensToRightNow())
                                    }
                                }
                            }
                        }
                    } else Modifier
                )
                .onPreviewKeyEvent { event ->
                    if (onLongClick == null) return@onPreviewKeyEvent false
                    val isSelect = event.key == Key.DirectionCenter || event.key == Key.Enter
                    if (!isSelect) return@onPreviewKeyEvent false
                    when (event.type) {
                        KeyEventType.KeyDown -> {
                            if (holdJob == null && !longClickTriggered) {
                                longClickTriggered = false
                                holdJob = scope.launch {
                                    delay(550)
                                    longClickTriggered = true
                                    onLongClick(cardFocusRequester, opensToRightNow())
                                }
                            }
                            longClickTriggered
                        }
                        KeyEventType.KeyUp -> {
                            holdJob?.cancel()
                            holdJob = null
                            val consume = longClickTriggered
                            longClickTriggered = false
                            consume
                        }
                        else -> false
                    }
                }
                .then(
                    if (drawerFocusRequester != null) {
                        Modifier.focusProperties { left = drawerFocusRequester }
                    } else {
                        Modifier
                    }
                )
                .focusRequester(cardFocusRequester)
                .onFocusChanged {
                    isFocused = it.isFocused
                    if (it.isFocused) onFocused(cardFocusRequester)
                },
            shape = ClickableSurfaceDefaults.shape(cardShape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = ApertureTheme.colorScheme.mediaCardBackground,
                focusedContainerColor = ApertureTheme.colorScheme.focusedMediaCardBackground
            ),
            border = ClickableSurfaceDefaults.border(
                border = if (usesMouse) {
                    Border(
                        border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.25f)),
                        shape = cardShape
                    )
                } else Border.None,
                focusedBorder = Border(
                    border = BorderStroke(
                        width = if (usesMouse) 2.dp else 2.dp,
                        color = if (usesMouse) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.border
                    ),
                    shape = cardShape
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .seasonalSnowCap(
                        cornerInset = 12.dp,
                        maxHeight = 3.8.dp,
                        shedVersion = snowShed,
                        seedBias = title.hashCode(),
                        catchChance = 0.42f,
                    )
            ) {
                if (imageRequest == null) {
                    ArtworkFallback(
                        title = fallbackTitle,
                        isFocused = isActive
                    )
                } else {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = fallbackTitle,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                // desktop hover overlay: subtle gradient, quick play medallion, and context button
                if (usesMouse) {
                    AnimatedVisibility(
                        visible = isHovered,
                        enter = fadeIn(ApertureTheme.motion.brandFastEffects()),
                        exit = fadeOut(ApertureTheme.motion.brandFastEffects()),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.14f),
                                        0.45f to Color.Transparent,
                                        1f to Color.Black.copy(alpha = 0.78f),
                                    )
                                )
                        ) {
                            if (onLongClick != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.62f))
                                        .clickable { onLongClick(cardFocusRequester, opensToRightNow()) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Options",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(
                                        start = 10.dp,
                                        end = 10.dp,
                                        bottom = if (progress > 0f) 18.dp else 10.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = fallbackTitle,
                                    style = ApertureTheme.typography.mediaTitle.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(ApertureTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = ApertureTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (progress > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = ApertureTheme.spacing.small, vertical = ApertureTheme.spacing.small)
                            .height(if (isActive) 7.dp else 5.dp)
                            .clip(ApertureTheme.shapes.button)
                            .background(Color.Black.copy(alpha = 0.82f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(ApertureTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
    }
}
