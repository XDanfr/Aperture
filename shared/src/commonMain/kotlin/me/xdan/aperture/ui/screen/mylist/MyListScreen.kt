package me.xdan.aperture.ui.screen.mylist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import me.xdan.aperture.ui.component.expressive.ExpressiveEmptyState
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import me.xdan.aperture.ui.platform.desktopAdaptiveGridMinSizeDp
import me.xdan.aperture.ui.platform.usesMouse
import androidx.compose.foundation.focusable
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import me.xdan.aperture.ui.component.MediaCard
import me.xdan.aperture.ui.theme.ApertureTheme
import me.xdan.aperture.data.local.entity.MediaEntity

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MyListScreen(
    viewModel: MyListViewModel,
    onMediaClick: (Long, FocusRequester) -> Unit,
    onMediaLongClick: (MediaEntity, FocusRequester, Boolean, Boolean) -> Unit,
    onRemoteClick: (me.xdan.aperture.domain.catalog.CatalogItem, FocusRequester) -> Unit = { _, _ -> },
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    onContentFocused: (FocusRequester) -> Unit
) {
    val allMedia by viewModel.entries.collectAsState()
    val screenFilter = me.xdan.aperture.ui.navigation.LocalScreenFilterQuery.current.trim()
    val media = remember(allMedia, screenFilter) {
        if (screenFilter.isEmpty()) allMedia
        else allMedia.filter { entry ->
            when (entry) {
                is me.xdan.aperture.domain.catalog.BrowseEntry.Local ->
                    entry.media.title.contains(screenFilter, ignoreCase = true) ||
                        entry.media.year?.toString()?.contains(screenFilter) == true ||
                        entry.media.genres?.contains(screenFilter, ignoreCase = true) == true
                is me.xdan.aperture.domain.catalog.BrowseEntry.Remote ->
                    entry.item.title.contains(screenFilter, ignoreCase = true) ||
                        entry.item.year?.toString()?.contains(screenFilter) == true ||
                        entry.item.genres.any { it.contains(screenFilter, ignoreCase = true) }
            }
        }
    }

    // focus Pull (TV only — desktop shouldn't snap focus on open)
    LaunchedEffect(media.isNotEmpty()) {
        if (!usesMouse && media.isNotEmpty()) {
            contentEntryFocusRequester.requestFocus()
        }
    }

    if (media.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
                .then(
                    if (drawerFocusRequester != null) {
                        Modifier.focusProperties { left = drawerFocusRequester }
                    } else Modifier
                )
                .focusRequester(contentEntryFocusRequester)
                .focusable()
                .onFocusChanged {
                    if (it.isFocused) onContentFocused(contentEntryFocusRequester)
                },
            contentAlignment = Alignment.Center
        ) {
            ExpressiveEmptyState(
                icon = Icons.Rounded.BookmarkBorder,
                title = if (allMedia.isNotEmpty() && screenFilter.isNotEmpty()) "No matches" else "Your List is empty",
                subtitle = if (allMedia.isNotEmpty() && screenFilter.isNotEmpty()) {
                    "Nothing in My List matches \"$screenFilter\"."
                } else {
                    "Bookmark movies and shows from their details panel to keep them handy here."
                },
                seed = "mylist-empty",
            )
        }
        return
    }

    val gridState = rememberLazyGridState()
    Box(modifier = Modifier.fillMaxSize().graphicsLayer { clip = false }) {
        LazyVerticalGrid(
            state = gridState,
            columns = if (usesMouse) GridCells.Adaptive(desktopAdaptiveGridMinSizeDp().dp) else GridCells.Fixed(5),
            modifier = Modifier.fillMaxSize().graphicsLayer { clip = false },
            contentPadding = PaddingValues(top = ApertureTheme.spacing.huge, bottom = ApertureTheme.spacing.large, start = 32.dp, end = if (usesMouse) 28.dp else 32.dp),
            verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large),
            horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large)
        ) {
            itemsIndexed(media, key = { _, entry -> entry.key }) { index, entry ->
                var visible by remember(entry.key) { mutableStateOf(false) }
                var isFocused by remember { mutableStateOf(false) }
                LaunchedEffect(entry.key) { visible = true }
                val entryRequester = contentEntryFocusRequester.takeIf { entry.key == media.first().key }
                val onFocused: (FocusRequester) -> Unit = {
                    isFocused = true
                    onContentFocused(it)
                }
                Box(modifier = Modifier.zIndex(if (isFocused) 1f else 0f)) {
                    AnimatedVisibility(
                        visible = visible,
                        enter = fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.94f)
                    ) {
                        when (entry) {
                            is me.xdan.aperture.domain.catalog.BrowseEntry.Local -> MediaCard(
                                media = entry.media,
                                onClick = { requester -> onMediaClick(entry.media.id, requester) },
                                modifier = Modifier.fillMaxWidth(),
                                focusRequester = entryRequester,
                                drawerFocusRequester = drawerFocusRequester.takeIf { index % 5 == 0 },
                                onFocused = onFocused,
                                onLongClick = { requester, opensToRight -> onMediaLongClick(entry.media, requester, false, opensToRight) }
                            )
                            is me.xdan.aperture.domain.catalog.BrowseEntry.Remote -> me.xdan.aperture.ui.component.CatalogCard(
                                item = entry.item,
                                onClick = { requester -> onRemoteClick(entry.item, requester) },
                                modifier = Modifier.fillMaxWidth(),
                                focusRequester = entryRequester,
                                drawerFocusRequester = drawerFocusRequester.takeIf { index % 5 == 0 },
                                onFocused = onFocused
                            )
                        }
                    }
                }
                DisposableEffect(Unit) {
                    onDispose { isFocused = false }
                }
            }
        }
        PlatformVerticalScrollbar(
            state = gridState,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 12.dp, horizontal = 6.dp),
        )
    }
}
