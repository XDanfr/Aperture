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
import androidx.compose.material3.LoadingIndicator
import me.xdan.aperture.ui.theme.ApertureTheme

class JellyfinHomeViewModel(
    catalog: JellyfinCatalog,
    homeRows: me.xdan.aperture.domain.sidebar.HomeRowsRepository,
    preferences: me.xdan.aperture.domain.repository.UserPreferencesRepository
) : ViewModel() {
    /** the same setting as the local Home: a rounded card, or edge to edge */
    val roundedSpotlight: StateFlow<Boolean> = preferences.roundedSpotlight
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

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
    onItemClick: (CatalogItem, FocusRequester) -> Unit,
    drawerFocusRequester: FocusRequester? = null,
    contentEntryFocusRequester: FocusRequester = FocusRequester.Default,
    onContentFocused: (FocusRequester) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val roundedSpotlight by viewModel.roundedSpotlight.collectAsState()
    val rows = state.rows
    if (rows == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator(color = ApertureTheme.colorScheme.primary, modifier = Modifier.size(48.dp)) }
        return
    }
    if (rows.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "Nothing here yet. Your Jellyfin library is still syncing, or this account can't see any libraries.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    // home is where the app opens, so it takes focus itself once the rows are there, like the
    // local Home; otherwise a remote has nothing to move from
    LaunchedEffect(Unit) {
        repeat(30) {
            withFrameNanos { }
            if (runCatching { contentEntryFocusRequester.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
        }
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // as on the local Home: the spotlight themes the app (Artwork Dynamic) while it's on screen at
    // the top and nothing in a row has taken over
    var rowHasTheme by remember { mutableStateOf(false) }
    val atTop by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 24 } }
    val rowFocused: (FocusRequester) -> Unit = { requester ->
        rowHasTheme = true
        onContentFocused(requester)
    }
    LazyColumn(
        state = listState,
        // the page is the entry point: focus goes back to the card it last had, or the first one
        // on screen. A single button as the entry failed when Home was scrolled down (coming back
        // to it from the sidebar), since the button wasn't composed, and nothing got focus
        modifier = Modifier.fillMaxSize()
            .focusRequester(contentEntryFocusRequester)
            .focusRestorer(),
        contentPadding = PaddingValues(bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large)
    ) {
        val spotlight = state.spotlight
        val spotlightAt = state.spotlightPosition.coerceIn(0, rows.size)
        val spotlightItem: @Composable () -> Unit = {
            SpotlightCarousel(
                items = spotlight,
                rounded = roundedSpotlight,
                onOpen = onItemClick,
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
                Text(
                    row.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 48.dp, bottom = ApertureTheme.spacing.small)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 48.dp, vertical = 12.dp),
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
                            modifier = Modifier.width(if (row.landscape) 280.dp else 150.dp)
                        )
                    }
                }
            }
            }
        }
        if (spotlight.isNotEmpty() && spotlightAt == rows.size) item(key = "spotlight") { spotlightItem() }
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
    onOpen: (CatalogItem, FocusRequester) -> Unit,
    entryFocusRequester: FocusRequester?,
    drawerFocusRequester: FocusRequester?,
    onFocused: (FocusRequester) -> Unit,
    allowUnfocusedTheme: Boolean
) {
    val carouselState = androidx.tv.material3.rememberCarouselState()
    val activeArtwork = me.xdan.aperture.ui.component.LocalActiveArtwork.current
    val primary = ApertureTheme.colorScheme.primary
    val requesters = remember(items.map { it.key }) { List(items.size) { FocusRequester() } }
    var focused by remember { mutableStateOf(false) }
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(if (rounded) 32.dp else 0.dp)
    // the shown title themes the app: at once while focused, otherwise after a moment so a card
    // taking focus wins, as on the local Home
    LaunchedEffect(carouselState.activeItemIndex, items, focused, allowUnfocusedTheme) {
        val artwork = items.getOrNull(carouselState.activeItemIndex)?.let { it.backdrop ?: it.poster } ?: return@LaunchedEffect
        if (focused) activeArtwork(artwork)
        else if (allowUnfocusedTheme) {
            kotlinx.coroutines.delay(180)
            activeArtwork(artwork)
        }
    }
    androidx.tv.material3.Surface(
        modifier = Modifier.fillMaxWidth().height(400.dp).padding(16.dp),
        shape = shape,
        colors = androidx.tv.material3.SurfaceDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        border = if (rounded) {
            androidx.tv.material3.Border(
                border = androidx.compose.foundation.BorderStroke(
                    width = if (focused) 3.dp else 1.dp,
                    color = primary.copy(alpha = if (focused) 1f else 0.28f)
                ),
                shape = shape
            )
        } else androidx.tv.material3.Border.None,
        glow = me.xdan.aperture.ui.component.rememberFocusGlow(focused)
    ) {
        androidx.tv.material3.Carousel(
            itemCount = items.size,
            carouselState = carouselState,
            modifier = Modifier.fillMaxSize().onFocusChanged { focused = it.hasFocus }
        ) { index ->
            val item = items[index]
            val requester = if (entryFocusRequester != null && index == carouselState.activeItemIndex) entryFocusRequester else requesters[index]
            Box(Modifier.fillMaxSize()) {
                if (item.backdrop != null) {
                    AsyncImage(model = item.backdrop, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    me.xdan.aperture.ui.component.ArtworkFallback(title = item.title, isFocused = false, modifier = Modifier.fillMaxSize())
                }
                Box(
                    Modifier.fillMaxSize().background(
                        if (rounded) {
                            Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.22f), androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.22f)))
                        } else {
                            Brush.verticalGradient(
                                listOf(me.xdan.aperture.ui.theme.HeroGradientStart, me.xdan.aperture.ui.theme.HeroGradientEnd)
                            )
                        }
                    )
                )
                Column(Modifier.align(Alignment.BottomStart).padding(32.dp).fillMaxWidth(0.6f)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = androidx.compose.ui.graphics.Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    androidx.tv.material3.Button(
                        onClick = { onOpen(item, requester) },
                        modifier = Modifier
                            .then(if (drawerFocusRequester != null) Modifier.focusProperties { left = drawerFocusRequester } else Modifier)
                            .focusRequester(requester)
                            .onFocusChanged { if (it.isFocused) onFocused(requester) },
                        // the theme's colour, as on the local Home's spotlight
                        colors = if (ApertureTheme.isMaterialTv) {
                            androidx.tv.material3.ButtonDefaults.colors()
                        } else {
                            androidx.tv.material3.ButtonDefaults.colors(
                                containerColor = primary.copy(alpha = 0.72f),
                                contentColor = ApertureTheme.colorScheme.onPrimary,
                                focusedContainerColor = primary,
                                focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                                pressedContainerColor = primary,
                                pressedContentColor = ApertureTheme.colorScheme.onPrimary
                            )
                        }
                    ) {
                        Text(
                            when {
                                item.progress > 0f -> "Continue"
                                item.played -> "Rewatch"
                                else -> "Watch Now"
                            }
                        )
                    }
                }
            }
        }
    }
}
