package me.xdan.aperture.ui.screen.jellyfin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import me.xdan.aperture.util.BackdropImageUsage
import me.xdan.aperture.util.ScreenMetrics
import me.xdan.aperture.util.backdropImageSpec
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import me.xdan.aperture.data.jellyfin.JellyfinCatalog
import me.xdan.aperture.domain.catalog.CatalogItem
import me.xdan.aperture.ui.component.CatalogCard
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import me.xdan.aperture.ui.component.HeroScrimOverlay
import me.xdan.aperture.ui.component.TitleLogo
import me.xdan.aperture.ui.component.expressive.DesktopAwareShelfRow
import me.xdan.aperture.ui.component.expressive.ExpressiveEmptyState
import me.xdan.aperture.ui.component.expressive.ExpressiveShapeMedallion
import me.xdan.aperture.ui.component.expressive.ExpressiveWatermarkShape
import me.xdan.aperture.ui.component.expressive.apertureExpressiveShape
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme

class JellyfinHomeViewModel(
    catalog: JellyfinCatalog,
    homeRows: me.xdan.aperture.domain.sidebar.HomeRowsRepository,
    preferences: me.xdan.aperture.domain.repository.UserPreferencesRepository
) : ViewModel() {
    /** the same setting as the local Home: a rounded card, or edge to edge */
    val roundedSpotlight: StateFlow<Boolean> = preferences.roundedSpotlight
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val expressiveFlourishes: StateFlow<Boolean> = preferences.expressiveFlourishes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    data class Row(val key: String, val title: String, val items: List<CatalogItem>, val landscape: Boolean = false)
    data class State(
        /** up to five titles for the spotlight carousel */
        val spotlight: List<CatalogItem> = emptyList(),
        val rows: List<Row>? = null,
        /** how many rows come before the spotlight, as the profile placed it */
        val spotlightPosition: Int = 0
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<State> = combine(catalog.activeAccount, catalog.libraries, homeRows.layout) { account, libraries, layout -> Triple(account, libraries, layout) }
        .flatMapLatest { (account, libraries, layout) ->
            if (account == null) return@flatMapLatest flowOf(State(rows = emptyList()))
            // typed libraries only. Untyped (mixed) folders stay in the sidebar: a JellyBridge Discover
            // library is one, and its requestable placeholders mustn't read as things you have
            val indexed = libraries.filter { it.collectionType in HOME_ROW_COLLECTIONS }
            val recent = indexed.map { library ->
                catalog.recentlyAdded(account, library.id)
            }
            // next Up and the spotlight come from the server or a random pick, once per visit
            val extras = flow {
                emit(Pair(catalog.nextUp(account), catalog.spotlight(account, SPOTLIGHT_COUNT)))
            }
            combine(listOf(catalog.continueWatching(account)) + recent) { lists -> lists.toList() }
                .combine(extras) { lists, (nextUp, spotlight) ->
                    val rows = buildList {
                        add(Row(CONTINUE, "Continue Watching", lists[0], landscape = true))
                        add(Row(NEXT_UP, "Next Up", nextUp, landscape = true))
                        indexed.forEachIndexed { index, library ->
                            add(Row(recentKey(library.id), "Recently added in ${library.name}", lists[index + 1]))
                        }
                    }.associateBy { it.key }
                    // in the profile's order (Settings › Home rows), leaving out hidden and empty rows
                    val keys = layout.arrange(candidates(libraries).map { it.first })
                    val shown = keys.mapNotNull(rows::get).filter { it.items.isNotEmpty() }
                    val before = keys.takeWhile { it != SPOTLIGHT }.toSet()
                    State(
                        spotlight = if (SPOTLIGHT in keys) spotlight else emptyList(),
                        rows = shown,
                        spotlightPosition = shown.count { it.key in before }
                    )
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), State())

    companion object {
        private val HOME_ROW_COLLECTIONS = setOf("movies", "tvshows", "homevideos")
        private const val SPOTLIGHT_COUNT = 5
        const val SPOTLIGHT = "spotlight"
        const val CONTINUE = "continue"
        const val NEXT_UP = "next_up"
        fun recentKey(libraryId: String) = "recent:$libraryId"

        /** every row Home can show, as (key, label), in default order */
        fun candidates(libraries: List<me.xdan.aperture.data.local.entity.RemoteLibraryEntity>): List<Pair<String, String>> = buildList {
            add(SPOTLIGHT to "Spotlight")
            add(CONTINUE to "Continue Watching")
            add(NEXT_UP to "Next Up")
            libraries.filter { it.collectionType in HOME_ROW_COLLECTIONS }
                .forEach { add(recentKey(it.id) to "Recently added in ${it.name}") }
        }
    }
}

/** home for a profile that uses Jellyfin: a spotlight backdrop, then rows from the server */
@Composable
fun JellyfinHomeScreen(
    viewModel: JellyfinHomeViewModel,
    browsingPaused: Boolean = false,
    onItemClick: (CatalogItem, FocusRequester) -> Unit,
    onPlayDirect: ((me.xdan.aperture.domain.model.MediaKey.Jellyfin) -> Unit)? = null,
    drawerFocusRequester: FocusRequester? = null,
    contentEntryFocusRequester: FocusRequester = FocusRequester.Default,
    onContentFocused: (FocusRequester) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val roundedSpotlight by viewModel.roundedSpotlight.collectAsState()
    val expressiveFlourishes by viewModel.expressiveFlourishes.collectAsState()
    val rows = state.rows
    if (rows == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator(color = ApertureTheme.colorScheme.primary, modifier = Modifier.size(48.dp)) }
        return
    }
    if (rows.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            ExpressiveEmptyState(
                icon = Icons.Rounded.CloudQueue,
                title = "Nothing on Jellyfin yet",
                subtitle = "Your Jellyfin library is still syncing, or this account can't see any libraries.",
                seed = "jellyfin-empty",
            )
        }
        return
    }
    // home is where the app opens, so it takes focus itself once the rows are there on TV
    LaunchedEffect(Unit) {
        if (usesMouse) return@LaunchedEffect
        repeat(30) {
            withFrameNanos { }
            if (runCatching { contentEntryFocusRequester.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
        }
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    var rowHasTheme by remember { mutableStateOf(false) }
    val atTop by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 24 } }
    val rowFocused: (FocusRequester) -> Unit = { requester ->
        rowHasTheme = true
        onContentFocused(requester)
    }
    val horizontalPad = if (usesMouse) 24.dp else 48.dp
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize()
                .focusRequester(contentEntryFocusRequester)
                .focusRestorer(),
            contentPadding = PaddingValues(top = if (usesMouse) 12.dp else 0.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large)
        ) {
            val spotlight = state.spotlight
            val spotlightAt = state.spotlightPosition.coerceIn(0, rows.size)
            val spotlightItem: @Composable () -> Unit = {
                SpotlightCarousel(
                    items = spotlight,
                    rounded = roundedSpotlight,
                    expressiveFlourishes = expressiveFlourishes,
                    browsingPaused = browsingPaused,
                    onOpen = onItemClick,
                    onPlayDirect = onPlayDirect,
                    entryFocusRequester = null,
                    drawerFocusRequester = drawerFocusRequester,
                    onFocused = {
                        rowHasTheme = false
                        onContentFocused(it)
                    },
                    allowUnfocusedTheme = spotlightAt == 0 && atTop && !rowHasTheme
                )
            }
            rows.forEachIndexed { rowIndex, row ->
                if (spotlight.isNotEmpty() && rowIndex == spotlightAt) item(key = "spotlight") { spotlightItem() }
                item(key = row.key) {
                    Column {
                        Row(
                            modifier = Modifier.padding(horizontal = horizontalPad, vertical = 4.dp),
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
                                row.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = ApertureBrandFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ApertureTheme.colorScheme.onSurface,
                            )
                        }
                        DesktopAwareShelfRow(
                            modifier = Modifier.height(if (row.landscape) 196.dp else 276.dp).graphicsLayer { clip = false },
                            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large)
                        ) {
                            itemsIndexed(row.items, key = { _, item -> item.key.stableId }) { index, item ->
                                CatalogCard(
                                    item = item,
                                    landscape = row.landscape,
                                    onClick = { onItemClick(item, it) },
                                    focusRequester = null,
                                    drawerFocusRequester = if (index == 0) drawerFocusRequester else null,
                                    onFocused = rowFocused,
                                    modifier = Modifier.width(if (row.landscape) 280.dp else if (usesMouse) 156.dp else 150.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (spotlight.isNotEmpty() && spotlightAt == rows.size) item(key = "spotlight") { spotlightItem() }
        }
        PlatformVerticalScrollbar(
            state = listState,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 12.dp, horizontal = 4.dp),
        )
    }
}

/**
 * the Jellyfin Home's spotlight, the same carousel as the local Home: a few unwatched films that
 * advance on their own, each with a button that opens its details
 */
@Composable
private fun SpotlightCarousel(
    items: List<CatalogItem>,
    rounded: Boolean,
    expressiveFlourishes: Boolean,
    browsingPaused: Boolean,
    onOpen: (CatalogItem, FocusRequester) -> Unit,
    onPlayDirect: ((me.xdan.aperture.domain.model.MediaKey.Jellyfin) -> Unit)?,
    entryFocusRequester: FocusRequester?,
    drawerFocusRequester: FocusRequester?,
    onFocused: (FocusRequester) -> Unit,
    allowUnfocusedTheme: Boolean
) {
    val carouselState = androidx.tv.material3.rememberCarouselState()
    val screenMetrics = org.koin.compose.koinInject<ScreenMetrics>()
    val backdropSpec = remember(screenMetrics) {
        backdropImageSpec(screenMetrics, BackdropImageUsage.HOME)
    }
    val spotlightPrefetchItems = remember(items) {
        items.map { me.xdan.aperture.ui.component.ArtworkPrefetchItem(it.backdrop ?: it.poster, it.logo) }
    }
    me.xdan.aperture.ui.component.PrefetchArtwork(
        items = spotlightPrefetchItems,
        backdropSpec = backdropSpec,
        activeIndex = carouselState.activeItemIndex,
    )
    val spotlightFillProgress = me.xdan.aperture.ui.component.rememberSpotlightAutoAdvanceProgress(
        itemCount = items.size,
        activeIndex = carouselState.activeItemIndex,
        paused = browsingPaused,
        onAdvance = { carouselState.moveToNextItem(items.size) },
    )
    val activeArtwork = me.xdan.aperture.ui.component.LocalActiveArtwork.current
    val primary = ApertureTheme.colorScheme.primary
    val requesters = remember(items.map { it.key }) { List(items.size) { FocusRequester() } }
    var focused by remember { mutableStateOf(false) }
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(if (rounded || usesMouse) 32.dp else 0.dp)
    LaunchedEffect(carouselState.activeItemIndex, items, focused, allowUnfocusedTheme) {
        val artwork = items.getOrNull(carouselState.activeItemIndex)?.let { it.backdrop ?: it.poster } ?: return@LaunchedEffect
        if (focused) activeArtwork(artwork)
        else if (allowUnfocusedTheme) {
            kotlinx.coroutines.delay(180)
            activeArtwork(artwork)
        }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val heroHeight = if (usesMouse) {
            (maxWidth * 0.44f).coerceIn(420.dp, 600.dp)
        } else {
            400.dp
        }
    androidx.tv.material3.Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeight)
            .padding(horizontal = if (usesMouse) 24.dp else 16.dp, vertical = if (usesMouse) 10.dp else 16.dp),
        shape = shape,
        colors = androidx.tv.material3.SurfaceDefaults.colors(containerColor = ApertureTheme.colorScheme.surfaceContainerLow),
        border = if (rounded || usesMouse) {
            androidx.tv.material3.Border(
                border = BorderStroke(
                    width = if (focused && !usesMouse) 3.dp else 1.dp,
                    color = if (focused && !usesMouse) primary else ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.34f)
                ),
                shape = shape
            )
        } else androidx.tv.material3.Border.None,
        glow = if (usesMouse) androidx.tv.material3.Glow.None else me.xdan.aperture.ui.component.rememberFocusGlow(focused)
    ) {
        Box(Modifier.fillMaxSize()) {
            val carouselSpatial = ApertureTheme.motion.brandSpatial<androidx.compose.ui.unit.IntOffset>()
            val carouselScale = ApertureTheme.motion.brandSpatial<Float>()
            val carouselEffects = ApertureTheme.motion.brandEffects<Float>()
            val carouselFastEffects = ApertureTheme.motion.brandFastEffects<Float>()
            androidx.tv.material3.Carousel(
                itemCount = items.size,
                carouselState = carouselState,
                autoScrollDurationMillis = Long.MAX_VALUE,
                contentTransformStartToEnd = (fadeIn(carouselEffects) + slideInHorizontally(carouselSpatial) { it / 18 } + scaleIn(carouselScale, initialScale = 1.02f)) togetherWith
                    (fadeOut(carouselFastEffects) + slideOutHorizontally(carouselSpatial) { -it / 24 }),
                contentTransformEndToStart = (fadeIn(carouselEffects) + slideInHorizontally(carouselSpatial) { -it / 18 } + scaleIn(carouselScale, initialScale = 1.02f)) togetherWith
                    (fadeOut(carouselFastEffects) + slideOutHorizontally(carouselSpatial) { it / 24 }),
                carouselIndicator = {},
                modifier = Modifier.fillMaxSize().onFocusChanged { focused = it.hasFocus }
            ) { index ->
                val item = items[index]
                val requester = if (entryFocusRequester != null && index == carouselState.activeItemIndex) entryFocusRequester else requesters[index]
                Box(Modifier.fillMaxSize()) {
                    if (item.backdrop != null) {
                        val platformContext = LocalPlatformContext.current
                        val backdropRequest = remember(item.backdrop, backdropSpec, platformContext) {
                            ImageRequest.Builder(platformContext)
                                .data(item.backdrop)
                                .size(backdropSpec.widthPx, backdropSpec.heightPx)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = backdropRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        me.xdan.aperture.ui.component.ArtworkFallback(title = item.title, isFocused = false, modifier = Modifier.fillMaxSize())
                    }
                    HeroScrimOverlay(rounded = rounded || usesMouse)
                    if (expressiveFlourishes) {
                        ExpressiveWatermarkShape(
                            shape = MaterialShapes.Flower.toShape(),
                            tint = primary.copy(alpha = 0.09f),
                            size = 210.dp,
                            rotationDegrees = 16f,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .graphicsLayer { translationX = 52f; translationY = -52f }
                        )
                    }
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = if (usesMouse) 36.dp else 32.dp, vertical = 30.dp)
                            .fillMaxWidth(if (usesMouse) 0.56f else 0.64f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TitleLogo(
                            logoPathOrUrl = item.logo,
                            title = item.title,
                            maxHeight = if (usesMouse) 104.dp else 92.dp,
                            maxWidth = if (usesMouse) 420.dp else 380.dp,
                            alignment = Alignment.BottomStart,
                            fallback = {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontFamily = ApertureBrandFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = androidx.compose.ui.graphics.Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        if (usesMouse && !item.overview.isNullOrBlank()) {
                            Text(
                                text = item.overview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (item.progress > 0f) {
                            LinearWavyProgressIndicator(
                                progress = { item.progress.coerceIn(0f, 1f) },
                                waveSpeed = 0.dp,
                                color = primary,
                                trackColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.24f),
                                modifier = Modifier.width(220.dp),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            androidx.tv.material3.Button(
                                onClick = {
                                    val jfKey = item.key as? me.xdan.aperture.domain.model.MediaKey.Jellyfin
                                    if (usesMouse && onPlayDirect != null && jfKey != null && item.kind != CatalogItem.Kind.SHOW) {
                                        onPlayDirect(jfKey)
                                    } else {
                                        onOpen(item, requester)
                                    }
                                },
                                shape = androidx.tv.material3.ButtonDefaults.shape(CircleShape),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .then(if (drawerFocusRequester != null && index == 0) Modifier.focusProperties { left = drawerFocusRequester } else Modifier)
                                    .onPreviewKeyEvent { event ->
                                        if (!usesMouse &&
                                            event.type == androidx.compose.ui.input.key.KeyEventType.KeyDown &&
                                            event.key == androidx.compose.ui.input.key.Key.DirectionLeft &&
                                            carouselState.activeItemIndex > 0 &&
                                            items.size > 1
                                        ) {
                                            carouselState.moveToPreviousItem(items.size)
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    .focusRequester(requester)
                                    .onFocusChanged { if (it.isFocused) onFocused(requester) },
                                colors = if (ApertureTheme.isMaterialTv) {
                                    androidx.tv.material3.ButtonDefaults.colors()
                                } else {
                                    androidx.tv.material3.ButtonDefaults.colors(
                                        containerColor = primary,
                                        contentColor = ApertureTheme.colorScheme.onPrimary,
                                        focusedContainerColor = primary,
                                        focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                                        pressedContainerColor = primary,
                                        pressedContentColor = ApertureTheme.colorScheme.onPrimary
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    when {
                                        item.progress > 0f -> "Continue"
                                        item.played -> "Rewatch"
                                        else -> "Watch Now"
                                    },
                                    fontFamily = ApertureBrandFontFamily,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (usesMouse) {
                                androidx.compose.material3.Surface(
                                    onClick = { onOpen(item, requester) },
                                    shape = CircleShape,
                                    color = ApertureTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f),
                                    contentColor = androidx.compose.ui.graphics.Color.White,
                                    border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f)),
                                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Details",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = ApertureBrandFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (items.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (usesMouse) {
                        androidx.compose.material3.Surface(
                            onClick = { carouselState.moveToPreviousItem(items.size) },
                            shape = CircleShape,
                            color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.48f),
                            contentColor = androidx.compose.ui.graphics.Color.White,
                            border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier.size(34.dp).pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    me.xdan.aperture.ui.component.SpotlightProgressDots(
                        count = items.size,
                        activeIndex = carouselState.activeItemIndex,
                        activeProgress = spotlightFillProgress,
                        activeColor = primary,
                    )
                    if (usesMouse) {
                        androidx.compose.material3.Surface(
                            onClick = { carouselState.moveToNextItem(items.size) },
                            shape = CircleShape,
                            color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.48f),
                            contentColor = androidx.compose.ui.graphics.Color.White,
                            border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier.size(34.dp).pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
