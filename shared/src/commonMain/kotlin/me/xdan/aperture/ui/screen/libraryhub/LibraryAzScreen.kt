package me.xdan.aperture.ui.screen.libraryhub

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.xdan.aperture.data.jellyfin.JellyfinCatalog
import me.xdan.aperture.data.jellyfin.isDiscover
import me.xdan.aperture.data.local.dao.JellyfinDao
import me.xdan.aperture.data.local.entity.MediaEntity
import me.xdan.aperture.domain.catalog.BrowseEntry
import me.xdan.aperture.domain.catalog.CatalogItem
import me.xdan.aperture.domain.catalog.JellyfinImages
import me.xdan.aperture.domain.hybrid.HybridIndexSource
import me.xdan.aperture.domain.model.MediaKey
import me.xdan.aperture.domain.repository.MediaRepository
import me.xdan.aperture.domain.repository.ProfileRepository
import me.xdan.aperture.domain.repository.UserPreferencesRepository
import me.xdan.aperture.ui.component.CatalogCard
import me.xdan.aperture.ui.component.LetterRail
import me.xdan.aperture.ui.component.MediaCard
import me.xdan.aperture.ui.component.SubpageTopBar
import me.xdan.aperture.ui.component.expressive.ExpressiveEmptyState
import me.xdan.aperture.ui.navigation.LocalScreenFilterQuery
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import me.xdan.aperture.ui.platform.desktopAdaptiveGridMinSizeDp
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureTheme

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryAzViewModel(
    private val filter: String,
    repository: MediaRepository,
    catalog: JellyfinCatalog,
    jellyfinDao: JellyfinDao,
    profiles: ProfileRepository,
    hybrid: HybridIndexSource,
    preferences: UserPreferencesRepository,
) : ViewModel() {

    private val remoteEntries = catalog.activeAccount.flatMapLatest { account ->
        if (account == null) {
            flowOf(emptyList())
        } else {
            val images = JellyfinImages(account.baseUrl)
            combine(
                jellyfinDao.libraries(account.id),
                jellyfinDao.itemsOfType(account.id, "MOVIE"),
                jellyfinDao.itemsOfType(account.id, "SERIES"),
                preferences.includeDiscoverInAllAz,
            ) { libs, movies, series, includeDiscover ->
                val allowedLibIds = libs
                    .filter { lib ->
                        val isMovieOrShow = lib.collectionType == "movies" || lib.collectionType == "tvshows"
                        isMovieOrShow && (includeDiscover || !lib.isDiscover)
                    }
                    .map { it.id }
                    .toSet()
                val raw = when (filter) {
                    "movies" -> movies
                    "shows" -> series
                    else -> movies + series
                }
                raw
                    .filter { it.libraryId != null && it.libraryId in allowedLibIds }
                    .map { BrowseEntry.Remote(images.item(it)) }
            }
        }
    }

    private val localEntries = repository.getAllMedia().map { all ->
        val visible = all.filterNot { it.isHidden || it.missingSince != null }
        val movies = if (filter == "shows") emptyList() else visible.filter { it.type == "MOVIE" }
        val shows = if (filter == "movies") {
            emptyList()
        } else {
            visible
                .filter { it.type == "EPISODE" }
                .groupBy { it.title }
                .values
                .map { eps ->
                    eps.minByOrNull { (it.seasonNumber ?: 999) * 1000 + (it.episodeNumber ?: 999) } ?: eps.first()
                }
        }
        (movies + shows).map { BrowseEntry.Local(it) }
    }

    val entries: StateFlow<List<BrowseEntry>?> = profiles.activeLibraryMode.flatMapLatest { mode ->
        combine(
            if (mode.usesLocal) localEntries else flowOf(emptyList()),
            if (mode.usesJellyfin) remoteEntries else flowOf(emptyList()),
            hybrid.index,
        ) { local, remote, index ->
            val duplicateRemoteIds = if (mode.usesLocal) index.duplicateRemoteItemIds else emptySet()
            val combined = local + remote.filterNot { entry ->
                (entry.item.key as? MediaKey.Jellyfin)?.itemId in duplicateRemoteIds
            }
            combined.sortedBy { sortTitle(it) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

private fun sortTitle(entry: BrowseEntry): String {
    val raw = when (entry) {
        is BrowseEntry.Local -> entry.media.title
        is BrowseEntry.Remote -> entry.item.title
    }.trim()
    val lowered = raw.lowercase()
    return when {
        lowered.startsWith("the ") -> lowered.removePrefix("the ")
        lowered.startsWith("an ") -> lowered.removePrefix("an ")
        lowered.startsWith("a ") -> lowered.removePrefix("a ")
        else -> lowered
    }
}

private fun buildLetterIndex(entries: List<BrowseEntry>): Map<Char, Int> {
    val map = linkedMapOf<Char, Int>()
    entries.forEachIndexed { idx, entry ->
        val first = sortTitle(entry).firstOrNull()?.uppercaseChar() ?: '#'
        val key = if (first in 'A'..'Z') first else '#'
        map.putIfAbsent(key, idx)
    }
    return map
}

@Composable
fun LibraryAzScreen(
    filter: String,
    viewModel: LibraryAzViewModel,
    parentLabel: String,
    onBack: () -> Unit,
    onMediaClick: (Long, FocusRequester) -> Unit,
    onMediaLongClick: (MediaEntity, FocusRequester, Boolean, Boolean) -> Unit,
    onRemoteClick: (CatalogItem, FocusRequester) -> Unit,
    contentEntryFocusRequester: FocusRequester,
    onContentFocused: (FocusRequester) -> Unit,
) {
    val rawEntries by viewModel.entries.collectAsState()
    val screenFilter = LocalScreenFilterQuery.current.trim()
    val entries = remember(rawEntries, screenFilter) {
        val list = rawEntries ?: return@remember null
        if (screenFilter.isEmpty()) list
        else list.filter { entry ->
            when (entry) {
                is BrowseEntry.Local -> entry.media.title.contains(screenFilter, ignoreCase = true) ||
                    entry.media.year?.toString()?.contains(screenFilter) == true
                is BrowseEntry.Remote -> entry.item.title.contains(screenFilter, ignoreCase = true) ||
                    entry.item.year?.toString()?.contains(screenFilter) == true
            }
        }
    }
    val letters = remember(entries) { entries?.let(::buildLetterIndex).orEmpty() }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val cardRequesters = remember { mutableMapOf<Int, FocusRequester>() }
    val backButtonRequester = remember { FocusRequester() }
    var pendingFocusIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(entries?.isNotEmpty()) {
        if (usesMouse) return@LaunchedEffect
        val target = if (!entries.isNullOrEmpty()) contentEntryFocusRequester else backButtonRequester
        repeat(24) {
            withFrameNanos { }
            if (runCatching { target.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
        }
    }

    LaunchedEffect(pendingFocusIndex) {
        val index = pendingFocusIndex ?: return@LaunchedEffect
        repeat(20) {
            withFrameNanos { }
            if (runCatching { cardRequesters[index]?.requestFocus() }.getOrNull() == true) {
                pendingFocusIndex = null
                return@LaunchedEffect
            }
        }
        pendingFocusIndex = null
    }

    val title = when (filter) {
        "movies" -> "Movies (A–Z)"
        "shows" -> "TV Shows (A–Z)"
        else -> "All Titles (A–Z)"
    }
    val countLabel = entries?.let { "%,d %s".format(it.size, if (it.size == 1) "title" else "titles") }

    Row(Modifier.fillMaxSize().graphicsLayer { clip = false }) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 32.dp, end = 16.dp, top = 24.dp)
                .graphicsLayer { clip = false }
        ) {
            SubpageTopBar(
                parentLabel = parentLabel,
                title = title,
                countLabel = countLabel,
                onBack = onBack,
                backFocusRequester = backButtonRequester,
                onBackFocused = onContentFocused,
            )

            Spacer(Modifier.height(ApertureTheme.spacing.large))

            when {
                entries == null -> me.xdan.aperture.ui.component.PosterGridSkeleton()
                entries.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.SortByAlpha,
                        title = "No titles found",
                        subtitle = if (screenFilter.isNotEmpty()) {
                            "Nothing in $title matches \"$screenFilter\"."
                        } else {
                            "No titles available for this view yet."
                        },
                        seed = "az-$filter",
                    )
                }
                else -> {
                    val columns = if (usesMouse) 6 else 5
                    Box(Modifier.weight(1f).fillMaxWidth().graphicsLayer { clip = false }) {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = if (usesMouse) GridCells.Adaptive(desktopAdaptiveGridMinSizeDp().dp) else GridCells.Fixed(columns),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp, end = if (usesMouse) 12.dp else 0.dp),
                            horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large),
                            verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { clip = false }
                                .focusRequester(contentEntryFocusRequester)
                                .focusRestorer(),
                        ) {
                            itemsIndexed(entries, key = { _, e -> e.key }) { index, entry ->
                                val requester = cardRequesters.getOrPut(index) { FocusRequester() }
                                var visible by remember(entry.key) { mutableStateOf(false) }
                                var isFocused by remember { mutableStateOf(false) }
                                LaunchedEffect(entry.key) { visible = true }
                                val onFocused: (FocusRequester) -> Unit = {
                                    isFocused = true
                                    onContentFocused(it)
                                }
                                Box(modifier = Modifier.zIndex(if (isFocused) 1f else 0f)) {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = visible,
                                        enter = fadeIn(tween(240)) + scaleIn(tween(240), initialScale = 0.94f),
                                    ) {
                                        when (entry) {
                                            is BrowseEntry.Local -> MediaCard(
                                                media = entry.media,
                                                onClick = { onMediaClick(entry.media.id, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                focusRequester = requester,
                                                drawerFocusRequester = null,
                                                onFocused = onFocused,
                                                onLongClick = { req, opensToRight ->
                                                    onMediaLongClick(entry.media, req, false, opensToRight)
                                                },
                                            )
                                            is BrowseEntry.Remote -> CatalogCard(
                                                item = entry.item,
                                                onClick = { onRemoteClick(entry.item, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                focusRequester = requester,
                                                drawerFocusRequester = null,
                                                onFocused = onFocused,
                                            )
                                        }
                                    }
                                }
                                DisposableEffect(Unit) { onDispose { isFocused = false } }
                            }
                        }
                        PlatformVerticalScrollbar(
                            state = gridState,
                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }

        if (!usesMouse && letters.size > 1) {
            Box(Modifier.padding(top = 72.dp, end = 8.dp, bottom = 16.dp)) {
                LetterRail(
                    letters = letters,
                    onLetter = { targetIndex ->
                        scope.launch {
                            gridState.scrollToItem(targetIndex)
                            pendingFocusIndex = targetIndex
                        }
                    },
                )
            }
        }
    }
}
