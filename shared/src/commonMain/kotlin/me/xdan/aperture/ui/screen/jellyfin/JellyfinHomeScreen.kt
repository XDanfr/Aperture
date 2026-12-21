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
    if (items.isEmpty()) return
    val activeArtwork = me.xdan.aperture.ui.component.LocalActiveArtwork.current
    val slides = remember(items, onPlayDirect) {
        items.map { item ->
            val overline = listOfNotNull(
                item.year?.toString(),
                item.genres.take(2).takeIf { it.isNotEmpty() }?.joinToString(" · "),
                item.officialRating?.takeIf { it.isNotBlank() },
                item.rating?.takeIf { it > 0f }?.let { "★ ${((it * 10f).toInt() / 10f)}" },
            ).takeIf { it.isNotEmpty() }?.joinToString("  •  ")
            me.xdan.aperture.ui.component.SpotlightSlide(
                id = item.key.stableId,
                title = item.title,
                overline = overline,
                overview = item.overview,
                backdrop = item.backdrop ?: item.poster,
                logo = item.logo,
                progress = item.progress,
                actionLabel = when {
                    item.progress > 0f -> "Continue"
                    item.played -> "Rewatch"
                    else -> "Watch Now"
                },
                showDirectPlayOnDesktop = onPlayDirect != null && item.kind != CatalogItem.Kind.SHOW,
            )
        }
    }

    me.xdan.aperture.ui.component.FeaturedSpotlightCarousel(
        items = slides,
        isCard = rounded,
        expressiveFlourishes = expressiveFlourishes,
        browsingPaused = browsingPaused,
        allowUnfocusedArtworkUpdates = allowUnfocusedTheme,
        onActiveItemChanged = { index ->
            val artwork = items.getOrNull(index)?.let { it.backdrop ?: it.poster }
            if (artwork != null) activeArtwork(artwork)
        },
        onPrimaryAction = { index, requester ->
            val item = items.getOrNull(index) ?: return@FeaturedSpotlightCarousel
            val jfKey = item.key as? me.xdan.aperture.domain.model.MediaKey.Jellyfin
            if (onPlayDirect != null && jfKey != null && item.kind != CatalogItem.Kind.SHOW) {
                onPlayDirect(jfKey)
            } else {
                onOpen(item, requester)
            }
        },
        onDetailsAction = { index, requester ->
            val item = items.getOrNull(index) ?: return@FeaturedSpotlightCarousel
            onOpen(item, requester)
        },
        drawerFocusRequester = drawerFocusRequester,
        entryFocusRequester = entryFocusRequester,
        onContentFocused = onFocused,
    )
}
