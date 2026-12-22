package me.xdan.aperture.ui.screen.library

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.ui.text.font.FontWeight
import me.xdan.aperture.ui.component.expressive.ExpressiveEmptyState
import me.xdan.aperture.ui.component.expressive.ExpressiveShapeMedallion
import me.xdan.aperture.ui.component.expressive.navDestinationShape
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import me.xdan.aperture.ui.platform.desktopAdaptiveGridMinSizeDp
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import me.xdan.aperture.ui.component.MediaCard
import me.xdan.aperture.ui.component.LetterRail
import me.xdan.aperture.ui.component.LibraryControlsRow
import me.xdan.aperture.ui.component.rememberGridJump
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import me.xdan.aperture.ui.theme.ApertureTheme
import me.xdan.aperture.data.local.entity.MediaEntity

@Composable
fun MoviesScreen(
    viewModel: LibraryViewModel,
    onMediaClick: (Long, FocusRequester) -> Unit,
    onMediaLongClick: (MediaEntity, FocusRequester, Boolean, Boolean) -> Unit,
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    onContentFocused: (FocusRequester) -> Unit,
    onActiveMediaChanged: (Long) -> Unit,
    onRemoteClick: (me.xdan.aperture.domain.catalog.CatalogItem, FocusRequester) -> Unit = { _, _ -> },
    browsingPaused: Boolean = false,
    onOpenAz: (() -> Unit)? = null,
) {
    val grid by viewModel.movieGrid.collectAsState()
    val progressMap by viewModel.progressByMediaId.collectAsState()
    if (grid.total == 0) {
        EmptyLibrary("No movies found.", drawerFocusRequester, contentEntryFocusRequester, onContentFocused)
        return
    }
    val hubItems = remember(grid.items, progressMap) {
        grid.items.map { entry ->
            when (entry) {
                is GridEntry.Local -> {
                    val m = entry.value
                    val p = progressMap[m.id]
                    val pct = if (p != null && p.duration > 0L) (p.position.toFloat() / p.duration.toFloat()).coerceIn(0f, 1f) else 0f
                    me.xdan.aperture.ui.component.HubMediaItem(
                        id = entry.key,
                        title = m.title,
                        year = m.year,
                        overview = m.overview,
                        poster = m.posterPath,
                        backdrop = m.backdropPath,
                        logo = m.logoPath,
                        genres = m.genres?.split(",", "|", "/")?.map(String::trim)?.filter(String::isNotEmpty).orEmpty(),
                        rating = m.rating,
                        progress = pct,
                        played = p?.isCompleted == true,
                        dateAdded = m.dateAdded,
                        lastPlayedAt = p?.lastUpdated ?: 0L,
                        localMedia = m,
                    )
                }
                is GridEntry.Remote -> {
                    val item = entry.item
                    me.xdan.aperture.ui.component.HubMediaItem(
                        id = entry.key,
                        title = item.title,
                        year = item.year,
                        overview = item.overview,
                        poster = item.poster,
                        backdrop = item.backdrop,
                        logo = item.logo,
                        genres = item.genres,
                        rating = item.rating,
                        officialRating = item.officialRating,
                        progress = item.progress,
                        played = item.played,
                        dateAdded = item.dateAdded ?: 0L,
                        catalogItem = item,
                    )
                }
            }
        }
    }
    me.xdan.aperture.ui.component.MediaHubDiscoveryView(
        hubTitle = "Movies",
        isShows = false,
        items = hubItems,
        browsingPaused = browsingPaused,
        drawerFocusRequester = drawerFocusRequester,
        contentEntryFocusRequester = contentEntryFocusRequester,
        onContentFocused = onContentFocused,
        onOpenLocal = { media, req -> onMediaClick(media.id, req) },
        onLongClickLocal = { media, req, opensRight -> onMediaLongClick(media, req, false, opensRight) },
        onOpenRemote = onRemoteClick,
        onActiveLocalMediaChanged = onActiveMediaChanged,
        onOpenAz = onOpenAz,
    )
    return
    val screenFilter = me.xdan.aperture.ui.navigation.LocalScreenFilterQuery.current.trim()
    val movies = remember(grid.items, screenFilter) {
        if (screenFilter.isEmpty()) grid.items
        else grid.items.filter { entry ->
            when (entry) {
                is GridEntry.Local -> entry.value.title.contains(screenFilter, ignoreCase = true) ||
                    entry.value.year?.toString()?.contains(screenFilter) == true ||
                    entry.value.genres?.contains(screenFilter, ignoreCase = true) == true
                is GridEntry.Remote -> entry.item.title.contains(screenFilter, ignoreCase = true) ||
                    entry.item.year?.toString()?.contains(screenFilter) == true ||
                    entry.item.genres.any { it.contains(screenFilter, ignoreCase = true) }
            }
        }
    }
    if (grid.total == 0) {
        EmptyLibrary("No movies found.", drawerFocusRequester, contentEntryFocusRequester, onContentFocused)
        return
    }
    val gridState = rememberLazyGridState()
    // A new sort or filter starts from the top; the grid would otherwise stay anchored to a title
    LaunchedEffect(grid.query, screenFilter) { gridState.scrollToItem(0) }
    val jump = rememberGridJump(gridState)
    val controlsRequester = remember { FocusRequester() }

    Row(Modifier.fillMaxSize().graphicsLayer { clip = false }) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(
                    start = if (usesMouse) 24.dp else 32.dp,
                    end = 16.dp,
                    top = if (usesMouse) 16.dp else 24.dp,
                )
                .graphicsLayer { clip = false }
        ) {
            if (!usesMouse) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ExpressiveShapeMedallion(
                        shape = navDestinationShape("movies"),
                        containerColor = ApertureTheme.colorScheme.primaryContainer,
                        contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                        size = 40.dp,
                    ) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        "Movies",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = ApertureBrandFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    M3Surface(
                        shape = CircleShape,
                        color = ApertureTheme.colorScheme.surfaceContainerHigh,
                        contentColor = ApertureTheme.colorScheme.onSurfaceVariant,
                    ) {
                        Text(
                            "${movies.size}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(ApertureTheme.spacing.medium))
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (movies.size == grid.total) "${grid.total} movies" else "${movies.size} of ${grid.total} movies",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = ApertureBrandFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = ApertureTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            LibraryControlsRow(
                query = grid.query,
                options = grid.options,
                onSort = viewModel::sortMovies,
                onUpdate = viewModel::updateMovies,
                // with no results, the controls are where the sidebar's Right lands
                firstModifier = Modifier
                    .then(if (movies.isEmpty()) Modifier.focusRequester(contentEntryFocusRequester) else Modifier.focusRequester(controlsRequester))
                    .then(if (drawerFocusRequester != null) Modifier.focusProperties { left = drawerFocusRequester } else Modifier)
            )
            Spacer(Modifier.height(ApertureTheme.spacing.small))
            if (movies.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.Movie,
                        title = "No matches",
                        subtitle = if (screenFilter.isNotEmpty()) {
                            "No movies match \"$screenFilter\"."
                        } else {
                            "Nothing matches these filters. Try clearing one above."
                        },
                        seed = "movies-empty-filter",
                    )
                }
                return@Column
            }
            Box(Modifier.weight(1f).graphicsLayer { clip = false }) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = if (usesMouse) GridCells.Adaptive(desktopAdaptiveGridMinSizeDp().dp) else GridCells.Fixed(5),
                    modifier = Modifier.fillMaxSize().graphicsLayer { clip = false },
                    contentPadding = PaddingValues(top = ApertureTheme.spacing.large, bottom = ApertureTheme.spacing.large, end = if (usesMouse) 12.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large),
                    horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large)
                ) {
                    itemsIndexed(movies, key = { _, entry -> entry.key }) { index, entry ->
                        var isFocused by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.zIndex(if (isFocused) 1f else 0f)) {
                            if (entry is GridEntry.Remote) {
                                // A film only the server has (hybrid mode)
                                me.xdan.aperture.ui.component.CatalogCard(
                                    item = entry.item,
                                    onClick = { onRemoteClick(entry.item, it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    focusRequester = jump.requesterFor(index, contentEntryFocusRequester),
                                    drawerFocusRequester = drawerFocusRequester.takeIf { index % 5 == 0 },
                                    onFocused = {
                                        isFocused = true
                                        onContentFocused(it)
                                    }
                                )
                            } else AnimatedMovieCard(
                                media = (entry as GridEntry.Local<MediaEntity>).value,
                                focusRequester = jump.requesterFor(index, contentEntryFocusRequester),
                                isLeftmost = index % 5 == 0,
                                onMediaClick = onMediaClick,
                                onMediaLongClick = onMediaLongClick,
                                drawerFocusRequester = drawerFocusRequester,
                                onContentFocused = {
                                    isFocused = true
                                    onContentFocused(it)
                                },
                                onActiveMediaChanged = onActiveMediaChanged
                            )
                        }
                        DisposableEffect(Unit) {
                            onDispose { isFocused = false }
                        }
                    }
                }
                PlatformVerticalScrollbar(
                    state = gridState,
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 8.dp),
                )
            }
        }
        if (grid.letters.size > 1 && movies.isNotEmpty()) {
            Box(Modifier.padding(top = 24.dp, end = 8.dp)) {
                LetterRail(letters = grid.letters, onLetter = jump::jumpTo)
            }
        }
    }
}

@Composable
private fun AnimatedMovieCard(
    media: MediaEntity,
    focusRequester: FocusRequester,
    isLeftmost: Boolean,
    onMediaClick: (Long, FocusRequester) -> Unit,
    onMediaLongClick: (MediaEntity, FocusRequester, Boolean, Boolean) -> Unit,
    drawerFocusRequester: FocusRequester?,
    onContentFocused: (FocusRequester) -> Unit,
    onActiveMediaChanged: (Long) -> Unit
) {
    var visible by remember(media.id) { mutableStateOf(false) }
    LaunchedEffect(media.id) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.94f)
    ) {
        MediaCard(
            media = media,
            onClick = { onMediaClick(media.id, it) },
            modifier = Modifier.fillMaxWidth(),
            focusRequester = focusRequester,
            drawerFocusRequester = drawerFocusRequester.takeIf { isLeftmost },
            onFocused = { requester ->
                onContentFocused(requester)
                onActiveMediaChanged(media.id)
            },
            onLongClick = { requester, opensToRight ->
                onMediaLongClick(media, requester, false, opensToRight)
            }
        )
    }
}

@Composable
internal fun EmptyLibrary(
    message: String,
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    onContentFocused: (FocusRequester) -> Unit
) {
    Box(
        Modifier.fillMaxSize()
            .padding(32.dp)
            .then(if (drawerFocusRequester != null) Modifier.focusProperties { left = drawerFocusRequester } else Modifier)
            .focusRequester(contentEntryFocusRequester)
            .focusable()
            .onFocusChanged { if (it.isFocused) onContentFocused(contentEntryFocusRequester) },
        contentAlignment = Alignment.Center
    ) {
        ExpressiveEmptyState(
            icon = Icons.Rounded.VideoLibrary,
            title = message,
            subtitle = "Add a local folder or connect Jellyfin in Settings to browse titles here.",
            seed = message,
        )
    }
}
