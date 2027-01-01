package me.xdan.aperture.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import me.xdan.aperture.data.local.entity.MediaEntity
import me.xdan.aperture.domain.catalog.CatalogItem
import me.xdan.aperture.domain.repository.UserPreferencesRepository
import me.xdan.aperture.ui.component.expressive.DesktopAwareShelfRow
import me.xdan.aperture.ui.component.expressive.ExpressiveShapeMedallion
import me.xdan.aperture.ui.component.expressive.apertureExpressiveShape
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme
import org.koin.compose.koinInject

/** unified item model for Movies & TV Shows discovery hubs (covers both local and Jellyfin) */
data class HubMediaItem(
    val id: String,
    val title: String,
    val year: Int? = null,
    val overview: String? = null,
    val poster: String? = null,
    val backdrop: String? = null,
    val logo: String? = null,
    val genres: List<String> = emptyList(),
    val rating: Float? = null,
    val officialRating: String? = null,
    val progress: Float = 0f,
    val played: Boolean = false,
    val dateAdded: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val localMedia: MediaEntity? = null,
    val catalogItem: CatalogItem? = null,
)

private data class HubShelf(
    val key: String,
    val title: String,
    val icon: ImageVector,
    val items: List<HubMediaItem>,
)

/**
 * redesigned Movies / TV Shows discovery hub featuring:
 * - Native [FeaturedSpotlightCarousel] (respects Immersive/Card setting)
 * - Genre filter chips + quick jump to A–Z
 * - Continue Watching, "Because you watched …" (local + Jellyfin history),
 *   recommended for You, Recently Added, Top Rated, and Top Genre shelves
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MediaHubDiscoveryView(
    hubTitle: String,
    isShows: Boolean,
    items: List<HubMediaItem>,
    browsingPaused: Boolean,
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    onContentFocused: (FocusRequester) -> Unit,
    onOpenLocal: (MediaEntity, FocusRequester) -> Unit = { _, _ -> },
    onLongClickLocal: (MediaEntity, FocusRequester, Boolean) -> Unit = { _, _, _ -> },
    onOpenRemote: (CatalogItem, FocusRequester) -> Unit = { _, _ -> },
    onActiveLocalMediaChanged: (Long) -> Unit = {},
    onOpenAz: (() -> Unit)? = null,
) {
    val preferences: UserPreferencesRepository = koinInject()
    val roundedSpotlight by preferences.roundedSpotlight.collectAsState(false)
    val expressiveFlourishes by preferences.expressiveFlourishes.collectAsState(false)
    val activeArtwork = LocalActiveArtwork.current
    val screenFilter = me.xdan.aperture.ui.navigation.LocalScreenFilterQuery.current.trim()

    val filteredPool = remember(items, screenFilter) {
        if (screenFilter.isEmpty()) items
        else items.filter { item ->
            item.title.contains(screenFilter, ignoreCase = true) ||
                item.year?.toString()?.contains(screenFilter) == true ||
                item.genres.any { it.contains(screenFilter, ignoreCase = true) }
        }
    }

    val topGenres = remember(filteredPool) {
        filteredPool
            .flatMap { it.genres }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(12)
    }
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    val activePool = remember(filteredPool, selectedGenre) {
        val g = selectedGenre ?: return@remember filteredPool
        filteredPool.filter { item -> item.genres.any { it.equals(g, ignoreCase = true) } }
    }

    // Spotlight candidates: prefer unwatched items with backdrop, high rating / recent
    val spotlightItems = remember(activePool) {
        val withBackdrop = activePool.filter { !it.backdrop.isNullOrBlank() }
        val preferred = withBackdrop.filter { !it.played }
        val source = if (preferred.size >= 3) preferred else withBackdrop.ifEmpty { activePool }
        source
            .sortedWith(
                compareByDescending<HubMediaItem> { it.progress in 0.05f..0.95f }
                    .thenByDescending { it.rating ?: 0f }
                    .thenByDescending { it.dateAdded }
            )
            .take(6)
    }

    val spotlightSlides = remember(spotlightItems) {
        spotlightItems.map { item ->
            val overline = listOfNotNull(
                item.year?.toString(),
                item.genres.take(2).takeIf { it.isNotEmpty() }?.joinToString(" · "),
                item.officialRating?.takeIf { it.isNotBlank() },
                item.rating?.takeIf { it > 0f }?.let { "★ ${((it * 10f).toInt() / 10f)}" },
            ).takeIf { it.isNotEmpty() }?.joinToString("  •  ")
            SpotlightSlide(
                id = item.id,
                title = item.title,
                overline = overline,
                overview = item.overview,
                backdrop = item.backdrop ?: item.poster,
                logo = item.logo,
                progress = item.progress,
                actionLabel = when {
                    item.progress in 0.05f..0.95f -> "Continue"
                    item.played -> "Rewatch"
                    else -> "Watch Now"
                },
                showDirectPlayOnDesktop = false,
            )
        }
    }

    val shelves = remember(activePool, selectedGenre, isShows) {
        buildDiscoveryShelves(
            pool = activePool,
            selectedGenre = selectedGenre,
            defaultIcon = if (isShows) Icons.Rounded.Tv else Icons.Rounded.LocalMovies,
        )
    }

    val listState = rememberLazyListState()
    var rowHasTheme by remember { mutableStateOf(false) }
    val atTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 24 }
    }

    LaunchedEffect(Unit) {
        if (usesMouse) return@LaunchedEffect
        repeat(24) {
            withFrameNanos { }
            if (runCatching { contentEntryFocusRequester.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
        }
    }

    val horizontalPad = if (usesMouse) 24.dp else 48.dp

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(contentEntryFocusRequester)
                .focusRestorer(),
            contentPadding = PaddingValues(top = if (usesMouse && roundedSpotlight) 12.dp else 0.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large),
        ) {
            if (spotlightSlides.isNotEmpty()) {
                item(key = "hub_spotlight") {
                    FeaturedSpotlightCarousel(
                        items = spotlightSlides,
                        isCard = roundedSpotlight,
                        expressiveFlourishes = expressiveFlourishes,
                        browsingPaused = browsingPaused,
                        allowUnfocusedArtworkUpdates = atTop && !rowHasTheme,
                        onActiveItemChanged = { index ->
                            val item = spotlightItems.getOrNull(index) ?: return@FeaturedSpotlightCarousel
                            item.localMedia?.let { onActiveLocalMediaChanged(it.id) }
                            val art = item.backdrop ?: item.poster
                            if (art != null) activeArtwork(art)
                        },
                        onPrimaryAction = { index, requester ->
                            val item = spotlightItems.getOrNull(index) ?: return@FeaturedSpotlightCarousel
                            if (item.localMedia != null) onOpenLocal(item.localMedia, requester)
                            else if (item.catalogItem != null) onOpenRemote(item.catalogItem, requester)
                        },
                        onDetailsAction = { index, requester ->
                            val item = spotlightItems.getOrNull(index) ?: return@FeaturedSpotlightCarousel
                            if (item.localMedia != null) onOpenLocal(item.localMedia, requester)
                            else if (item.catalogItem != null) onOpenRemote(item.catalogItem, requester)
                        },
                        drawerFocusRequester = drawerFocusRequester,
                        entryFocusRequester = null,
                        onContentFocused = { requester ->
                            rowHasTheme = false
                            onContentFocused(requester)
                        },
                    )
                }
            }

            // genre filter chips + quick A–Z button
            if (topGenres.isNotEmpty() || onOpenAz != null) {
                item(key = "hub_genre_chips") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = horizontalPad),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item(key = "chip_all") {
                            FilterChip(
                                selected = selectedGenre == null,
                                onClick = { selectedGenre = null },
                                modifier = if (drawerFocusRequester != null) {
                                    Modifier.focusProperties { left = drawerFocusRequester }
                                } else Modifier,
                            ) {
                                Text("All $hubTitle")
                            }
                        }
                        if (onOpenAz != null) {
                            item(key = "chip_az") {
                                FilterChip(
                                    selected = false,
                                    onClick = onOpenAz,
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.SortByAlpha,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                ) {
                                    Text("A–Z")
                                }
                            }
                        }
                        items(topGenres, key = { "genre_$it" }) { genre ->
                            FilterChip(
                                selected = selectedGenre == genre,
                                onClick = { selectedGenre = if (selectedGenre == genre) null else genre },
                            ) {
                                Text(genre)
                            }
                        }
                    }
                }
            }

            // discovery shelves :)
            items(shelves, key = { it.key }) { shelf ->
                Column {
                    Row(
                        modifier = Modifier.padding(horizontal = horizontalPad, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ExpressiveShapeMedallion(
                            shape = apertureExpressiveShape(shelf.title),
                            containerColor = ApertureTheme.colorScheme.primaryContainer,
                            contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                            size = 28.dp,
                        ) {
                            Icon(shelf.icon, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        Text(
                            text = shelf.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = ApertureBrandFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ApertureTheme.colorScheme.onSurface,
                        )
                    }
                    DesktopAwareShelfRow(
                        modifier = Modifier.height(276.dp).graphicsLayer { clip = false },
                        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large),
                    ) {
                        itemsIndexed(shelf.items, key = { _, item -> "${shelf.key}:${item.id}" }) { index, item ->
                            val cardWidth = if (usesMouse) 156.dp else 150.dp
                            val onCardFocused: (FocusRequester) -> Unit = { requester ->
                                rowHasTheme = true
                                item.localMedia?.let { onActiveLocalMediaChanged(it.id) }
                                val art = item.backdrop ?: item.poster
                                if (art != null) activeArtwork(art)
                                onContentFocused(requester)
                            }
                            when {
                                item.localMedia != null -> MediaCard(
                                    media = item.localMedia,
                                    onClick = { onOpenLocal(item.localMedia, it) },
                                    onLongClick = { req, opensRight -> onLongClickLocal(item.localMedia, req, opensRight) },
                                    focusRequester = null,
                                    drawerFocusRequester = if (index == 0) drawerFocusRequester else null,
                                    onFocused = onCardFocused,
                                    modifier = Modifier.width(cardWidth),
                                )
                                item.catalogItem != null -> CatalogCard(
                                    item = item.catalogItem,
                                    onClick = { onOpenRemote(item.catalogItem, it) },
                                    focusRequester = null,
                                    drawerFocusRequester = if (index == 0) drawerFocusRequester else null,
                                    onFocused = onCardFocused,
                                    modifier = Modifier.width(cardWidth),
                                )
                            }
                        }
                    }
                }
            }
        }

        PlatformVerticalScrollbar(
            state = listState,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 12.dp, horizontal = 4.dp),
        )
    }
}

private fun buildDiscoveryShelves(
    pool: List<HubMediaItem>,
    selectedGenre: String?,
    defaultIcon: ImageVector,
): List<HubShelf> {
    if (pool.isEmpty()) return emptyList()
    val shelves = mutableListOf<HubShelf>()

    // 1. Continue Watching
    val continueItems = pool
        .filter { it.progress in 0.05f..0.95f }
        .sortedByDescending { it.lastPlayedAt }
        .take(15)
    if (continueItems.isNotEmpty()) {
        shelves += HubShelf("continue", "Continue Watching", Icons.Rounded.PlayArrow, continueItems)
    }

    // 2. "Because you watched <Title>" (up to 2 rows, based on local + Jellyfin watch history)
    val watchedAnchors = pool
        .filter { (it.played || it.progress >= 0.05f) && it.genres.isNotEmpty() }
        .sortedWith(compareByDescending<HubMediaItem> { it.lastPlayedAt }.thenByDescending { it.progress })
        .take(2)

    val usedAnchorIds = mutableSetOf<String>()
    watchedAnchors.forEach { anchor ->
        val anchorGenres = anchor.genres.map { it.lowercase() }.toSet()
        val related = pool
            .asSequence()
            .filter { it.id != anchor.id && it.id !in usedAnchorIds && !it.played }
            .map { candidate ->
                val overlap = candidate.genres.count { it.lowercase() in anchorGenres }
                candidate to overlap
            }
            .filter { it.second > 0 }
            .sortedWith(
                compareByDescending<Pair<HubMediaItem, Int>> { it.second }
                    .thenByDescending { it.first.rating ?: 0f }
            )
            .map { it.first }
            .take(15)
            .toList()
        if (related.size >= 3) {
            usedAnchorIds += anchor.id
            shelves += HubShelf(
                key = "because_${anchor.id}",
                title = "Because you watched ${anchor.title}",
                icon = Icons.Rounded.AutoAwesome,
                items = related,
            )
        }
    }

    // 3. Recommended for You (genre affinity from watch history + rating)
    val affinity = pool
        .filter { it.played || it.progress >= 0.05f }
        .flatMap { it.genres }
        .groupingBy { it.lowercase() }
        .eachCount()
    val recommended = pool
        .filter { !it.played && it.progress < 0.05f }
        .sortedWith(
            compareByDescending<HubMediaItem> { item ->
                val genreScore = item.genres.sumOf { affinity[it.lowercase()] ?: 0 }
                genreScore * 2.0 + (item.rating?.toDouble() ?: 0.0)
            }.thenByDescending { it.dateAdded }
        )
        .take(15)
    if (recommended.isNotEmpty()) {
        shelves += HubShelf("recommended", "Recommended for You", Icons.Rounded.AutoAwesome, recommended)
    }

    // 4. Recently Added
    val recent = pool.sortedByDescending { it.dateAdded }.take(15)
    if (recent.isNotEmpty()) {
        shelves += HubShelf("recent", "Recently Added", defaultIcon, recent)
    }

    // 5. Top Rated
    val topRated = pool
        .filter { (it.rating ?: 0f) >= 6.5f }
        .sortedByDescending { it.rating ?: 0f }
        .take(15)
    if (topRated.size >= 3) {
        shelves += HubShelf("top_rated", "Top Rated", Icons.Rounded.Star, topRated)
    }

    // 6. Top Genre shelves (when viewing "All", show top 4 genres; when a genre is selected, show all matching)
    if (selectedGenre == null) {
        val genreCounts = pool
            .flatMap { it.genres }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(4)
        genreCounts.forEach { (genre, _) ->
            val genreItems = pool
                .filter { item -> item.genres.any { it.equals(genre, ignoreCase = true) } }
                .sortedWith(compareByDescending<HubMediaItem> { it.rating ?: 0f }.thenByDescending { it.dateAdded })
                .take(15)
            if (genreItems.size >= 3) {
                shelves += HubShelf("genre_$genre", genre, Icons.Rounded.Category, genreItems)
            }
        }
    } else {
        shelves += HubShelf(
            key = "selected_$selectedGenre",
            title = "All $selectedGenre",
            icon = Icons.Rounded.Category,
            items = pool.sortedBy { it.title.lowercase() },
        )
    }

    return shelves
}
