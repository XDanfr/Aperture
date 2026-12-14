package me.xdan.aperture.mobile.ui.screens

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import me.xdan.aperture.companion.protocol.CompanionMediaType
import me.xdan.aperture.mobile.data.Library
import me.xdan.aperture.mobile.data.LibraryEntry
import me.xdan.aperture.mobile.data.progressFraction
import me.xdan.aperture.mobile.ui.components.EmptyState
import me.xdan.aperture.mobile.ui.components.ExpressiveConnectedGroup
import me.xdan.aperture.mobile.ui.components.LocalDeviceNoun
import me.xdan.aperture.mobile.ui.components.PosterCard
import me.xdan.aperture.mobile.ui.components.PosterGridMinSize
import me.xdan.aperture.mobile.ui.components.SectionTitle
import me.xdan.aperture.mobile.ui.theme.CompanionMotion

internal enum class SearchFilter(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    SHOWS("TV shows"),
    MY_LIST("My List"),
    DISCOVER("Discover")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchOverlay(
    library: Library?,
    onDismiss: () -> Unit,
    onOpen: (LibraryEntry) -> Unit,
    initialFilter: SearchFilter = SearchFilter.ALL,
) {
    val state = rememberTextFieldState()
    val query = state.text.toString()
    var filter by rememberSaveable(initialFilter) { mutableStateOf(initialFilter) }
    val focusRequester = remember { FocusRequester() }
    val haptics = LocalHapticFeedback.current

    val backProgress = remember { Animatable(0f) }
    var backEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var isExiting by remember { mutableStateOf(false) }
    var releaseProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = !isExiting) { events ->
        try {
            events.collect { event ->
                backEdge = event.swipeEdge
                backProgress.snapTo(event.progress)
            }
            releaseProgress = backProgress.value
            isExiting = true
            backProgress.animateTo(1f, tween(durationMillis = 200, easing = CompanionMotion.emphasized))
            onDismiss()
        } catch (_: CancellationException) {
            backProgress.animateTo(0f, CompanionMotion.brandFastSpatial())
        }
    }

    LaunchedEffect(Unit) {
        delay(80)
        runCatching { focusRequester.requestFocus() }
    }

    val rawResults = remember(library, query) {
        if (library == null) emptyList() else library.search(query)
    }
    val results = remember(library, rawResults, filter) {
        if (library == null) emptyList()
        else when (filter) {
            SearchFilter.ALL -> rawResults
            SearchFilter.MOVIES -> rawResults.filter {
                it is LibraryEntry.Movie && !library.isDiscover(it.media) && it.media.type != CompanionMediaType.TV_SHOW
            }
            SearchFilter.SHOWS -> rawResults.filter {
                it is LibraryEntry.Show || (it is LibraryEntry.Movie && !library.isDiscover(it.media) && it.media.type == CompanionMediaType.TV_SHOW)
            }
            SearchFilter.MY_LIST -> rawResults.filter { entry ->
                when (entry) {
                    is LibraryEntry.Movie -> entry.media.isFavorite
                    is LibraryEntry.Show -> entry.group.episodes.any { it.isFavorite }
                }
            }
            SearchFilter.DISCOVER -> rawResults.filter {
                it is LibraryEntry.Movie && library.isDiscover(it.media)
            }
        }
    }

    val p = backProgress.value
    val cornerDp = (28f * (p * 2.5f).coerceIn(0f, 1f)).dp
    val scale = 1f - 0.12f * p
    val alpha = if (isExiting) {
        ((1f - p) / (1f - releaseProgress).coerceAtLeast(0.05f)).coerceIn(0f, 1f)
    } else 1f
    val slideSign = if (backEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = (12f * p).dp,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
                translationX = slideSign * (p * size.width * 0.16f + (p * p) * size.width * 0.18f)
                shape = RoundedCornerShape(cornerDp)
                clip = p > 0.001f
            }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SearchBarDefaults.InputField(
                    state = state,
                    onSearch = {},
                    expanded = false,
                    onExpandedChange = {},
                    placeholder = { Text("Search your library", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    trailingIcon = {
                        AnimatedVisibility(
                            visible = query.isNotEmpty(),
                            enter = fadeIn(CompanionMotion.brandFastEffects()),
                            exit = fadeOut(CompanionMotion.brandFastEffects())
                        ) {
                            IconButton(onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                state.clearText()
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .clip(SearchBarDefaults.inputFieldShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                )
            }

            if (library != null) {
                val availableFilters = remember(library.hasDiscover) {
                    SearchFilter.entries.filter { it != SearchFilter.DISCOVER || library.hasDiscover }
                }
                ExpressiveConnectedGroup(
                    options = availableFilters,
                    selectedOption = filter,
                    onSelect = { filter = it },
                    label = { it.label },
                    minHeight = 40.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            when {
                library == null -> {
                    EmptyState(
                        title = "Nothing paired",
                        message = "Pair with Aperture on your ${LocalDeviceNoun.current} to search your library."
                    )
                }
                query.isBlank() -> {
                    Column(Modifier.fillMaxSize()) {
                        if (library.recentlyAdded.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            SectionTitle("Recently added")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(library.recentlyAdded.take(12), key = { it.key }) { entry ->
                                    PosterCard(
                                        title = entry.title,
                                        posterPath = entry.posterPath,
                                        subtitle = when (entry) {
                                            is LibraryEntry.Movie -> entry.media.year?.toString() ?: "Movie"
                                            is LibraryEntry.Show -> "TV show"
                                        },
                                        onClick = { onOpen(entry) },
                                        modifier = Modifier.width(116.dp)
                                    )
                                }
                            }
                        }
                        if (library.favourites.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            SectionTitle("My List")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(library.favourites.take(12), key = { it.key }) { entry ->
                                    PosterCard(
                                        title = entry.title,
                                        posterPath = entry.posterPath,
                                        subtitle = when (entry) {
                                            is LibraryEntry.Movie -> entry.media.year?.toString() ?: "Movie"
                                            is LibraryEntry.Show -> "TV show"
                                        },
                                        onClick = { onOpen(entry) },
                                        modifier = Modifier.width(116.dp)
                                    )
                                }
                            }
                        }
                        if (library.recentlyAdded.isEmpty() && library.favourites.isEmpty()) {
                            EmptyState(
                                title = "Find something to watch",
                                message = "Search movies, shows and episode titles on your ${LocalDeviceNoun.current}."
                            )
                        }
                    }
                }
                results.isEmpty() -> {
                    EmptyState(
                        title = "No matches",
                        message = "Nothing in ${if (filter == SearchFilter.ALL) "your library" else filter.label} matches “$query”."
                    )
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(PosterGridMinSize),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                if (results.size == 1) "1 result" else "${results.size} results",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(results, key = { it.key }) { entry ->
                            val isDiscover = (entry as? LibraryEntry.Movie)?.media?.let { library.isDiscover(it) } == true
                            PosterCard(
                                title = entry.title,
                                posterPath = entry.posterPath,
                                subtitle = when (entry) {
                                    is LibraryEntry.Movie -> entry.media.year?.toString() ?: if (isDiscover) "Discover" else "Movie"
                                    is LibraryEntry.Show -> "TV show"
                                },
                                badge = if (entry is LibraryEntry.Movie && isDiscover) {
                                    if (entry.media.isFavorite) "Requested" else "Discover"
                                } else null,
                                progress = if (entry is LibraryEntry.Movie && !isDiscover) {
                                    entry.media.progressFraction.takeIf { it > 0f && !entry.media.completed }
                                } else null,
                                onClick = { onOpen(entry) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }
}
