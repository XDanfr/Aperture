package me.xdan.aperture.ui.screen.library

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.ui.text.font.FontWeight
import me.xdan.aperture.ui.component.expressive.DesktopAwareShelfRow
import me.xdan.aperture.ui.component.expressive.ExpressiveEmptyState
import me.xdan.aperture.ui.component.expressive.ExpressiveShapeMedallion
import me.xdan.aperture.ui.component.expressive.navDestinationShape
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import me.xdan.aperture.ui.platform.desktopAdaptiveGridMinSizeDp
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import androidx.compose.ui.focus.focusProperties

import androidx.compose.ui.focus.focusRequester

import androidx.compose.ui.Alignment

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import me.xdan.aperture.data.local.entity.MediaEntity
import me.xdan.aperture.ui.component.MediaCard
import me.xdan.aperture.ui.theme.ApertureTheme

@Composable
fun ShowsScreen(
    viewModel: LibraryViewModel,
    onMediaClick: (Long, FocusRequester, Boolean) -> Unit,
    onMediaLongClick: (MediaEntity, FocusRequester, Boolean, Boolean, Boolean) -> Unit,
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    onContentFocused: (FocusRequester) -> Unit,
    onActiveMediaChanged: (Long) -> Unit,
    onRemoteClick: (me.xdan.aperture.domain.catalog.CatalogItem, FocusRequester) -> Unit = { _, _ -> },
    browsingPaused: Boolean = false,
    onOpenAz: (() -> Unit)? = null,
) {
    val groups by viewModel.showGroups.collectAsState()
    val presentationMode by viewModel.showPresentationMode.collectAsState()
    val showGrid by viewModel.showGrid.collectAsState()
    val progressMap by viewModel.progressByMediaId.collectAsState()
    // grouped view also counts server-only shows (hybrid); the episodes view is local only
    if (if (presentationMode == "episodes") groups.isEmpty() else showGrid.total == 0) {
        EmptyLibrary("No TV shows found.", drawerFocusRequester, contentEntryFocusRequester, onContentFocused)
        return
    }

    if (presentationMode == "episodes") {
        EpisodeRows(
            groups = groups,
            onMediaClick = onMediaClick,
            onMediaLongClick = onMediaLongClick,
            drawerFocusRequester = drawerFocusRequester,
            contentEntryFocusRequester = contentEntryFocusRequester,
            onContentFocused = onContentFocused,
            onActiveMediaChanged = onActiveMediaChanged
        )
    } else {
        val hubItems = remember(showGrid.items, progressMap) {
            showGrid.items.map { entry ->
                when (entry) {
                    is GridEntry.Local -> {
                        val g = entry.value
                        val rep = g.representative
                        val epProgress = g.episodes.mapNotNull { progressMap[it.id] }
                        val latest = epProgress.maxByOrNull { it.lastUpdated }
                        val pct = if (latest != null && latest.duration > 0L) (latest.position.toFloat() / latest.duration.toFloat()).coerceIn(0f, 1f) else 0f
                        me.xdan.aperture.ui.component.HubMediaItem(
                            id = entry.key,
                            title = g.title,
                            year = rep.year,
                            overview = rep.overview,
                            poster = rep.posterPath,
                            backdrop = rep.backdropPath,
                            logo = rep.logoPath,
                            genres = rep.genres?.split(",", "|", "/")?.map(String::trim)?.filter(String::isNotEmpty).orEmpty(),
                            rating = rep.rating,
                            progress = pct,
                            played = epProgress.isNotEmpty() && epProgress.all { it.isCompleted },
                            dateAdded = rep.dateAdded,
                            lastPlayedAt = latest?.lastUpdated ?: 0L,
                            localMedia = rep,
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
            hubTitle = "TV Shows",
            isShows = true,
            items = hubItems,
            browsingPaused = browsingPaused,
            drawerFocusRequester = drawerFocusRequester,
            contentEntryFocusRequester = contentEntryFocusRequester,
            onContentFocused = onContentFocused,
            onOpenLocal = { media, req -> onMediaClick(media.id, req, false) },
            onLongClickLocal = { media, req, opensRight -> onMediaLongClick(media, req, false, opensRight, false) },
            onOpenRemote = onRemoteClick,
            onActiveLocalMediaChanged = onActiveMediaChanged,
            onOpenAz = onOpenAz,
        )
    }
}

@Composable
private fun GroupedShowsGrid(
    grid: LocalGrid<GridEntry<ShowGroup>>,
    onSort: (me.xdan.aperture.domain.catalog.LibraryQuery.Sort) -> Unit,
    onRemoteClick: (me.xdan.aperture.domain.catalog.CatalogItem, FocusRequester) -> Unit,
    onUpdate: ((me.xdan.aperture.domain.catalog.LibraryQuery) -> me.xdan.aperture.domain.catalog.LibraryQuery) -> Unit,
    onMediaClick: (Long, FocusRequester, Boolean) -> Unit,
    onMediaLongClick: (MediaEntity, FocusRequester, Boolean, Boolean, Boolean) -> Unit,
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    onContentFocused: (FocusRequester) -> Unit,
    onActiveMediaChanged: (Long) -> Unit
) {
    val screenFilter = me.xdan.aperture.ui.navigation.LocalScreenFilterQuery.current.trim()
    val groups = remember(grid.items, screenFilter) {
        if (screenFilter.isEmpty()) grid.items
        else grid.items.filter { entry ->
            when (entry) {
                is GridEntry.Local -> entry.value.title.contains(screenFilter, ignoreCase = true) ||
                    entry.value.representative.year?.toString()?.contains(screenFilter) == true ||
                    entry.value.representative.genres?.contains(screenFilter, ignoreCase = true) == true
                is GridEntry.Remote -> entry.item.title.contains(screenFilter, ignoreCase = true) ||
                    entry.item.year?.toString()?.contains(screenFilter) == true ||
                    entry.item.genres.any { it.contains(screenFilter, ignoreCase = true) }
            }
        }
    }
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    // A new sort or filter starts from the top; the grid would otherwise stay anchored to a title
    LaunchedEffect(grid.query, screenFilter) { gridState.scrollToItem(0) }
    val jump = me.xdan.aperture.ui.component.rememberGridJump(gridState)
    Row(Modifier.fillMaxSize().graphicsLayer { clip = false }) {
        Column(
            Modifier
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
                        shape = navDestinationShape("shows"),
                        containerColor = ApertureTheme.colorScheme.primaryContainer,
                        contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                        size = 40.dp,
                    ) {
                        Icon(Icons.Rounded.Tv, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        "TV Shows",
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
                            "${groups.size}",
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
                ) {
                    Text(
                        text = if (groups.size == grid.total) "${grid.total} shows" else "${groups.size} of ${grid.total} shows",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = ApertureBrandFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = ApertureTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            me.xdan.aperture.ui.component.LibraryControlsRow(
                query = grid.query,
                options = grid.options,
                onSort = onSort,
                onUpdate = onUpdate,
                firstModifier = Modifier
                    .then(if (groups.isEmpty()) Modifier.focusRequester(contentEntryFocusRequester) else Modifier)
                    .then(if (drawerFocusRequester != null) Modifier.focusProperties { left = drawerFocusRequester } else Modifier)
            )
            Spacer(Modifier.height(ApertureTheme.spacing.small))
            if (groups.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.Tv,
                        title = "No matches",
                        subtitle = if (screenFilter.isNotEmpty()) {
                            "No TV shows match \"$screenFilter\"."
                        } else {
                            "Nothing matches these filters. Try clearing one above."
                        },
                        seed = "shows-empty-filter",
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
                    itemsIndexed(groups, key = { _, entry -> entry.key }) { index, entry ->
                        var isFocused by remember { mutableStateOf(false) }
                        if (entry is GridEntry.Remote) {
                            // A show only the server has (hybrid mode)
                            Box(modifier = Modifier.zIndex(if (isFocused) 1f else 0f)) {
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
                            }
                            return@itemsIndexed
                        }
                        val group = (entry as GridEntry.Local<ShowGroup>).value
                        val media = group.representative
                        Box(modifier = Modifier.zIndex(if (isFocused) 1f else 0f)) {
                            AnimatedLibraryCard(media.id) {
                                MediaCard(
                                    media = media,
                                    onClick = { onMediaClick(media.id, it, false) },
                                    modifier = Modifier.fillMaxWidth(),
                                    focusRequester = jump.requesterFor(index, contentEntryFocusRequester),
                                    drawerFocusRequester = drawerFocusRequester.takeIf { index % 5 == 0 },
                                    onFocused = { requester ->
                                        isFocused = true
                                        onContentFocused(requester)
                                        onActiveMediaChanged(media.id)
                                    },
                                    onLongClick = { requester, opensToRight ->
                                        onMediaLongClick(media, requester, false, opensToRight, false)
                                    }
                                )
                            }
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
        if (grid.letters.size > 1 && groups.isNotEmpty()) {
            Box(Modifier.padding(top = 24.dp, end = 8.dp)) {
                me.xdan.aperture.ui.component.LetterRail(letters = grid.letters, onLetter = jump::jumpTo)
            }
        }
    }
}

@Composable
private fun EpisodeRows(
    groups: List<ShowGroup>,
    onMediaClick: (Long, FocusRequester, Boolean) -> Unit,
    onMediaLongClick: (MediaEntity, FocusRequester, Boolean, Boolean, Boolean) -> Unit,
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    onContentFocused: (FocusRequester) -> Unit,
    onActiveMediaChanged: (Long) -> Unit
) {
    val screenFilter = me.xdan.aperture.ui.navigation.LocalScreenFilterQuery.current.trim()
    val filteredGroups = remember(groups, screenFilter) {
        if (screenFilter.isEmpty()) groups
        else groups.filter { g ->
            g.title.contains(screenFilter, ignoreCase = true) ||
                g.episodes.any { ep -> ep.episodeTitle?.contains(screenFilter, ignoreCase = true) == true }
        }
    }
    if (filteredGroups.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            ExpressiveEmptyState(
                icon = Icons.Rounded.Tv,
                title = "No matches",
                subtitle = "No TV shows match \"$screenFilter\".",
                seed = "shows-episodes-empty-filter",
            )
        }
        return
    }
    val firstEpisode = filteredGroups.first().episodes.first()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().graphicsLayer { clip = false },
        contentPadding = PaddingValues(horizontal = if (usesMouse) 24.dp else 32.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        if (!usesMouse) {
            item {
                Text(
                    "TV Shows",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = ApertureBrandFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
        filteredGroups.forEach { group ->
            item(key = "show:${group.title}") {
                Column(
                    modifier = Modifier.graphicsLayer { clip = false },
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        group.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = ApertureBrandFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    group.seasons
                        .forEach { (season, seasonEpisodes) ->
                            Text(
                                if (season > 0) "Season $season" else "Episodes",
                                style = MaterialTheme.typography.titleMedium,
                                color = ApertureTheme.colorScheme.primary,
                            )
                            DesktopAwareShelfRow(
                                modifier = Modifier.height(176.dp).graphicsLayer { clip = false },
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large)
                            ) {
                                itemsIndexed(seasonEpisodes, key = { _, episode -> episode.id }) { index, episode ->
                                    var isFocused by remember { mutableStateOf(false) }
                                    Box(modifier = Modifier.zIndex(if (isFocused) 1f else 0f).graphicsLayer { clip = false }) {
                                        AnimatedLibraryCard(episode.id) {
                                            Column(Modifier.width(220.dp).graphicsLayer { clip = false }) {
                                                MediaCard(
                                                    media = episode,
                                                    onClick = { onMediaClick(episode.id, it, true) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    aspectRatio = 16f / 9f,
                                                    preferEpisodeStill = true,
                                                    focusRequester = contentEntryFocusRequester.takeIf {
                                                        episode.id == firstEpisode.id
                                                    },
                                                    drawerFocusRequester = drawerFocusRequester.takeIf { index == 0 },
                                                    onFocused = { requester ->
                                                        isFocused = true
                                                        onContentFocused(requester)
                                                        onActiveMediaChanged(episode.id)
                                                    },
                                                    onLongClick = { requester, opensToRight ->
                                                        onMediaLongClick(episode, requester, false, opensToRight, true)
                                                    }
                                                )
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    episodeLabel(episode),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    DisposableEffect(Unit) {
                                        onDispose { isFocused = false }
                                    }
                                }
                            }
                        }
                }
            }
        }
    }
    PlatformVerticalScrollbar(
        state = listState,
        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 8.dp, horizontal = 4.dp),
    )
    }
}

@Composable
private fun AnimatedLibraryCard(key: Long, content: @Composable () -> Unit) {
    var visible by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.94f)
    ) { content() }
}

private fun episodeLabel(media: MediaEntity): String {
    val number = buildString {
        media.seasonNumber?.let { append("S$it") }
        media.episodeNumber?.let { append("E$it") }
    }
    return listOf(number.takeIf { it.isNotBlank() }, media.episodeTitle)
        .filterNotNull()
        .joinToString(" · ")
        .ifBlank { media.title }
}
