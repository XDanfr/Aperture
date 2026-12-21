package me.xdan.aperture.ui.screen.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.*
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import me.xdan.aperture.data.local.entity.MediaEntity
import me.xdan.aperture.ui.component.ArtworkFallback
import me.xdan.aperture.ui.component.HeroScrimOverlay
import me.xdan.aperture.ui.component.MediaCard
import me.xdan.aperture.ui.component.TitleLogo
import me.xdan.aperture.ui.component.expressive.DesktopAwareShelfRow
import me.xdan.aperture.ui.component.expressive.ExpressiveEmptyState
import me.xdan.aperture.ui.component.expressive.ExpressiveShapeMedallion
import me.xdan.aperture.ui.component.expressive.ExpressiveWatermarkShape
import me.xdan.aperture.ui.component.expressive.apertureExpressiveShape
import me.xdan.aperture.ui.component.focusGlow
import me.xdan.aperture.ui.navigation.Destination
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme
import me.xdan.aperture.util.BackdropImageUsage
import me.xdan.aperture.util.backdropImageSpec
import me.xdan.aperture.util.backdropImageUrl

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onMediaClick: (Long, FocusRequester, Boolean) -> Unit,
    onMediaLongClick: (MediaEntity, FocusRequester, Boolean, Boolean) -> Unit,
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    restoreFocusKey: String?,
    onFocusKeyChanged: (String) -> Unit,
    onContentFocused: (FocusRequester) -> Unit,
    onActiveMediaChanged: (Long) -> Unit = {},
    onOpenLibrary: (Destination) -> Unit = {},
    onPlayDirect: ((Long) -> Unit)? = null,
    browsingPaused: Boolean = false
) {
    val state by viewModel.homeState.collectAsState()
    val roundedSpotlight by viewModel.roundedSpotlight.collectAsState()
    val expressiveFlourishes by viewModel.expressiveFlourishes.collectAsState()
    var displayedState by remember { mutableStateOf(state) }
    LaunchedEffect(state, browsingPaused) {
        if (!browsingPaused) displayedState = state
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val s = displayedState) {
            HomeState.Loading -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    androidx.compose.material3.LoadingIndicator(
                        color = ApertureTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp),
                    )
                    Text(
                        "Scanning library…",
                        style = ApertureTheme.typography.mediaTitle,
                        color = ApertureTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HomeState.Empty -> {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.VideoLibrary,
                        title = "Your library is ready",
                        subtitle = "Add a local media folder or sign in to a Jellyfin server in Settings to populate Home.",
                        seed = "empty-home",
                    ) {
                        Button(
                            onClick = { viewModel.rescan() },
                            shape = ButtonDefaults.shape(CircleShape),
                            modifier = Modifier
                                .focusRequester(contentEntryFocusRequester)
                                .then(if (drawerFocusRequester != null) Modifier.focusProperties { left = drawerFocusRequester } else Modifier)
                                .onFocusChanged { if (it.isFocused) onContentFocused(contentEntryFocusRequester) },
                            colors = if (ApertureTheme.isMaterialTv) {
                                ButtonDefaults.colors()
                            } else {
                                ButtonDefaults.colors(
                                    containerColor = ApertureTheme.colorScheme.primary,
                                    contentColor = ApertureTheme.colorScheme.onPrimary,
                                    focusedContainerColor = ApertureTheme.colorScheme.primary,
                                    focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                                    pressedContainerColor = ApertureTheme.colorScheme.primary,
                                    pressedContentColor = ApertureTheme.colorScheme.onPrimary
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Rescan library", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            is HomeState.Success -> {
                HomeContent(
                    state = s,
                    onMediaClick = onMediaClick,
                    onMediaLongClick = onMediaLongClick,
                    drawerFocusRequester = drawerFocusRequester,
                    contentEntryFocusRequester = contentEntryFocusRequester,
                    restoreFocusKey = restoreFocusKey,
                    onFocusKeyChanged = onFocusKeyChanged,
                    onContentFocused = onContentFocused,
                    onActiveMediaChanged = onActiveMediaChanged,
                    onOpenLibrary = onOpenLibrary,
                    onPlayDirect = onPlayDirect,
                    roundedSpotlight = roundedSpotlight,
                    expressiveFlourishes = expressiveFlourishes,
                    browsingPaused = browsingPaused
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HomeContent(
    state: HomeState.Success,
    onMediaClick: (Long, FocusRequester, Boolean) -> Unit,
    onMediaLongClick: (MediaEntity, FocusRequester, Boolean, Boolean) -> Unit,
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    restoreFocusKey: String?,
    onFocusKeyChanged: (String) -> Unit,
    onContentFocused: (FocusRequester) -> Unit,
    onActiveMediaChanged: (Long) -> Unit,
    onOpenLibrary: (Destination) -> Unit,
    onPlayDirect: ((Long) -> Unit)?,
    roundedSpotlight: Boolean,
    expressiveFlourishes: Boolean,
    browsingPaused: Boolean
) {
    val currentlyBrowsingPaused by rememberUpdatedState(browsingPaused)
    val listState = rememberLazyListState()
    val refreshAlpha = remember { Animatable(1f) }
    val resolvedRestoreFocusKey = restoreFocusKey.takeIf { key ->
        key == HOME_SPOTLIGHT_FOCUS_KEY || state.rows.any { row ->
            row.items.any { media -> key == "row:${row.title}:${media.id}" }
        }
    }
    val entryFocusKey = remember(state.suggestionGeneration) { resolvedRestoreFocusKey }

    LaunchedEffect(Unit) {
        if (usesMouse) return@LaunchedEffect
        val restoredRowTitle = entryFocusKey
            ?.takeIf { it.startsWith("row:") }
            ?.removePrefix("row:")
            ?.substringBeforeLast(":")
        val restoredRowIndex = state.rows.indexOfFirst { it.title == restoredRowTitle }
        if (restoredRowIndex >= 0) {
            listState.scrollToItem(restoredRowIndex + 1)
        } else {
            listState.scrollToItem(0, 0)
            delay(100)
            repeat(3) {
                if (currentlyBrowsingPaused) return@LaunchedEffect
                if (runCatching { contentEntryFocusRequester.requestFocus() }.getOrDefault(false)) {
                    return@LaunchedEffect
                }
                delay(80)
            }
        }
    }

    val isAtSpotlight by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 24
        }
    }
    val allowUnfocusedSpotlightUpdates = isAtSpotlight &&
        (restoreFocusKey == null || restoreFocusKey == HOME_SPOTLIGHT_FOCUS_KEY)

    LaunchedEffect(restoreFocusKey) {
        if (restoreFocusKey != null && restoreFocusKey != HOME_SPOTLIGHT_FOCUS_KEY) {
            val mediaId = restoreFocusKey.substringAfterLast(":").toLongOrNull()
            mediaId?.let { onActiveMediaChanged(it) }
        }
    }

    LaunchedEffect(state.suggestionGeneration) {
        if (state.suggestionGeneration > 0) {
            try {
                refreshAlpha.snapTo(0.42f)
                listState.animateScrollToItem(0)
                onFocusKeyChanged(HOME_SPOTLIGHT_FOCUS_KEY)
                delay(80)
                if (!currentlyBrowsingPaused && !usesMouse) {
                    runCatching { contentEntryFocusRequester.requestFocus() }
                }
                refreshAlpha.animateTo(1f, tween(320))
            } finally {
                withContext(NonCancellable) { refreshAlpha.snapTo(1f) }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                alpha = refreshAlpha.value
                clip = false
            },
            state = listState,
            contentPadding = PaddingValues(
                top = if (usesMouse) 12.dp else 0.dp,
                bottom = 40.dp,
            )
        ) {
            item {
                FeaturedCarousel(
                    featured = state.featured,
                    progressMap = state.progressMap,
                    completedMediaIds = state.completedMediaIds,
                    continueMediaIds = state.continueMediaIds,
                    onMediaClick = onMediaClick,
                    drawerFocusRequester = drawerFocusRequester,
                    contentEntryFocusRequester = contentEntryFocusRequester,
                    isContentEntry = entryFocusKey == null || entryFocusKey == HOME_SPOTLIGHT_FOCUS_KEY,
                    onFocusKeyChanged = onFocusKeyChanged,
                    onContentFocused = onContentFocused,
                    onActiveMediaChanged = onActiveMediaChanged,
                    onPlayDirect = onPlayDirect,
                    allowUnfocusedArtworkUpdates = allowUnfocusedSpotlightUpdates,
                    roundedSpotlight = roundedSpotlight,
                    expressiveFlourishes = expressiveFlourishes,
                    browsingPaused = browsingPaused
                )
            }
            items(state.rows, key = { it.title }) { row ->
                HomeMediaRow(
                    row = row,
                    onMediaClick = onMediaClick,
                    onMediaLongClick = onMediaLongClick,
                    progressMap = state.progressMap,
                    drawerFocusRequester = drawerFocusRequester,
                    contentEntryFocusRequester = contentEntryFocusRequester,
                    restoreFocusKey = entryFocusKey,
                    onFocusKeyChanged = onFocusKeyChanged,
                    onContentFocused = onContentFocused,
                    onActiveMediaChanged = onActiveMediaChanged,
                    onOpenLibrary = onOpenLibrary
                )
            }
        }
        PlatformVerticalScrollbar(
            state = listState,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 12.dp, horizontal = 4.dp),
        )
    }
}

@Composable
private fun FeaturedCarousel(
    featured: List<MediaEntity>,
    progressMap: Map<Long, Float>,
    completedMediaIds: Set<Long>,
    continueMediaIds: Set<Long>,
    onMediaClick: (Long, FocusRequester, Boolean) -> Unit,
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    isContentEntry: Boolean,
    onFocusKeyChanged: (String) -> Unit,
    onContentFocused: (FocusRequester) -> Unit,
    onActiveMediaChanged: (Long) -> Unit,
    onPlayDirect: ((Long) -> Unit)?,
    allowUnfocusedArtworkUpdates: Boolean,
    roundedSpotlight: Boolean,
    expressiveFlourishes: Boolean,
    browsingPaused: Boolean
) {
    if (featured.isEmpty()) return

    val slides = remember(featured, progressMap, completedMediaIds, continueMediaIds) {
        featured.map { media ->
            val progress = progressMap[media.id] ?: 0f
            val isContinue = media.id in continueMediaIds || (progress >= 0.05f && progress < 0.95f)
            val isCompleted = media.id in completedMediaIds
            val overline = listOfNotNull(
                media.year?.toString(),
                media.genres?.split("|")?.map(String::trim)?.filter(String::isNotBlank)?.take(2)?.joinToString(" · "),
                media.rating?.takeIf { it > 0f }?.let { "★ ${((it * 10f).toInt() / 10f)}" },
            ).takeIf { it.isNotEmpty() }?.joinToString("  •  ")
            me.xdan.aperture.ui.component.SpotlightSlide(
                id = media.id.toString(),
                title = media.title,
                overline = overline,
                overview = media.overview,
                backdrop = media.backdropPath,
                logo = media.logoPath,
                progress = if (isContinue) progress else 0f,
                actionLabel = when {
                    isContinue -> "Continue"
                    isCompleted -> "Rewatch"
                    else -> "Watch Now"
                },
                showDirectPlayOnDesktop = onPlayDirect != null,
            )
        }
    }

    me.xdan.aperture.ui.component.FeaturedSpotlightCarousel(
        items = slides,
        isCard = roundedSpotlight,
        expressiveFlourishes = expressiveFlourishes,
        browsingPaused = browsingPaused,
        allowUnfocusedArtworkUpdates = allowUnfocusedArtworkUpdates,
        onActiveItemChanged = { index ->
            featured.getOrNull(index)?.let { onActiveMediaChanged(it.id) }
        },
        onPrimaryAction = { index, requester ->
            val media = featured.getOrNull(index) ?: return@FeaturedSpotlightCarousel
            if (onPlayDirect != null) {
                onPlayDirect(media.id)
            } else {
                onMediaClick(media.id, requester, false)
            }
        },
        onDetailsAction = { index, requester ->
            val media = featured.getOrNull(index) ?: return@FeaturedSpotlightCarousel
            onMediaClick(media.id, requester, false)
        },
        drawerFocusRequester = drawerFocusRequester,
        entryFocusRequester = contentEntryFocusRequester.takeIf { isContentEntry },
        onContentFocused = { requester ->
            onFocusKeyChanged(HOME_SPOTLIGHT_FOCUS_KEY)
            onContentFocused(requester)
        },
    )
}

@Composable
private fun HomeMediaRow(
    row: HomeRow,
    onMediaClick: (Long, FocusRequester, Boolean) -> Unit,
    onMediaLongClick: (MediaEntity, FocusRequester, Boolean, Boolean) -> Unit,
    progressMap: Map<Long, Float> = emptyMap(),
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    restoreFocusKey: String?,
    onFocusKeyChanged: (String) -> Unit,
    onContentFocused: (FocusRequester) -> Unit,
    onActiveMediaChanged: (Long) -> Unit,
    onOpenLibrary: (Destination) -> Unit
) {
    if (row.items.isEmpty()) return

    val moreDestination = when (row.title) {
        "Movies" -> Destination.Movies
        "TV Shows" -> Destination.Shows
        else -> null
    }
    val horizontalPad = if (usesMouse) 24.dp else 16.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ExpressiveShapeMedallion(
                shape = apertureExpressiveShape(row.title),
                containerColor = ApertureTheme.colorScheme.primaryContainer,
                contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                size = 28.dp,
            ) {
                Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(15.dp))
            }
            Text(
                text = row.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = ApertureBrandFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = ApertureTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            if (usesMouse && row.hasMore && moreDestination != null) {
                androidx.compose.material3.Surface(
                    onClick = { onOpenLibrary(moreDestination) },
                    shape = CircleShape,
                    color = ApertureTheme.colorScheme.surfaceContainerHigh,
                    contentColor = ApertureTheme.colorScheme.primary,
                    border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "See all",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = ApertureBrandFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        DesktopAwareShelfRow(
            modifier = Modifier.height(if (usesMouse) 276.dp else 270.dp).graphicsLayer { clip = false },
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(row.items, key = { _, media ->
                if (row.title == "Continue Watching" && media.type == "EPISODE") "show:${media.title}" else "media:${media.id}"
            }) { index, media ->
                val focusKey = "row:${row.title}:${media.id}"
                MediaCard(
                    media = media,
                    onClick = { requester ->
                        onMediaClick(
                            media.id,
                            requester,
                            false
                        )
                    },
                    modifier = Modifier.width(if (usesMouse) 156.dp else 150.dp),
                    focusRequester = contentEntryFocusRequester.takeIf {
                        restoreFocusKey == focusKey
                    },
                    progress = progressMap[media.id] ?: 0f,
                    drawerFocusRequester = drawerFocusRequester.takeIf { index == 0 },
                    onFocused = { requester ->
                        onFocusKeyChanged(focusKey)
                        onContentFocused(requester)
                        onActiveMediaChanged(media.id)
                    },
                    onLongClick = { requester, opensToRight ->
                        onMediaLongClick(media, requester, row.title == "Continue Watching", opensToRight)
                    }
                )
            }

            if (row.hasMore && moreDestination != null) {
                item(key = "more:${row.title}") {
                    MoreCard(
                        destination = moreDestination,
                        onOpenLibrary = onOpenLibrary,
                        onContentFocused = onContentFocused
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MoreCard(
    destination: Destination,
    onOpenLibrary: (Destination) -> Unit,
    onContentFocused: (FocusRequester) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .width(if (usesMouse) 156.dp else 150.dp)
            .aspectRatio(2f / 3f)
            .zIndex(if (isFocused) 1f else 0f)
            .graphicsLayer { clip = false }
    ) {
        Surface(
            onClick = { onOpenLibrary(destination) },
            scale = ClickableSurfaceDefaults.scale(focusedScale = if (usesMouse) 1.02f else 1.08f),
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .onFocusChanged {
                    isFocused = it.isFocused
                    if (it.isFocused) onContentFocused(focusRequester)
                },
            shape = ClickableSurfaceDefaults.shape(cardShape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = ApertureTheme.colorScheme.surfaceContainerHigh,
                focusedContainerColor = ApertureTheme.colorScheme.primaryContainer
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.35f)),
                    shape = cardShape,
                ),
                focusedBorder = Border(
                    border = BorderStroke(2.dp, ApertureTheme.colorScheme.primary),
                    shape = cardShape
                )
            )
        ) {
            Box(Modifier.fillMaxSize()) {
                ExpressiveWatermarkShape(
                    shape = MaterialShapes.Cookie6Sided.toShape(),
                    tint = ApertureTheme.colorScheme.primary.copy(alpha = 0.08f),
                    size = 110.dp,
                    rotationDegrees = 18f,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .graphicsLayer { translationX = 28f; translationY = 28f }
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    ExpressiveShapeMedallion(
                        shape = MaterialShapes.Cookie6Sided.toShape(),
                        containerColor = ApertureTheme.colorScheme.primary,
                        contentColor = ApertureTheme.colorScheme.onPrimary,
                        size = 48.dp,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Browse All",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = ApertureBrandFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = ApertureTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private const val HOME_SPOTLIGHT_FOCUS_KEY = "spotlight"
