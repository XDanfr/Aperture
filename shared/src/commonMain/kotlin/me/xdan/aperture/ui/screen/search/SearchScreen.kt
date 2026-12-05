package me.xdan.aperture.ui.screen.search

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import me.xdan.aperture.ui.platform.desktopAdaptiveGridMinSizeDp
import me.xdan.aperture.ui.platform.usesMouse
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.*
import me.xdan.aperture.ui.component.MediaCard
import me.xdan.aperture.ui.component.expressive.ExpressiveEmptyState
import me.xdan.aperture.ui.theme.ApertureTheme
import me.xdan.aperture.data.local.entity.MediaEntity

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onMediaClick: (Long, FocusRequester) -> Unit,
    onMediaLongClick: (MediaEntity, FocusRequester, Boolean, Boolean) -> Unit,
    onRemoteClick: (me.xdan.aperture.domain.catalog.CatalogItem, FocusRequester) -> Unit = { _, _ -> },
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    onContentFocused: (FocusRequester) -> Unit,
    showInlineSearchBar: Boolean = !usesMouse,
) {
    val query by viewModel.query.collectAsState()
    val results by viewModel.results.collectAsState()
    // the field keeps its own cursor so text typed from elsewhere (below) lands at the end
    var fieldValue by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }
    LaunchedEffect(query) {
        if (query != fieldValue.text) fieldValue = TextFieldValue(query, TextRange(query.length))
    }
    var fieldFocused by remember { mutableStateOf(false) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    // focus Pull (TV only — desktop keeps focus in the top workspace search bar)
    LaunchedEffect(results.isNotEmpty()) {
        if (!usesMouse && results.isNotEmpty()) {
            contentEntryFocusRequester.requestFocus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (usesMouse) 24.dp else 16.dp, vertical = 16.dp)
            .graphicsLayer { clip = false }
            // desktop: typing goes to the search field even while a result has focus
            .onPreviewKeyEvent { event ->
                if (!usesMouse || !showInlineSearchBar || fieldFocused || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (event.isCtrlPressed || event.isMetaPressed || event.isAltPressed) return@onPreviewKeyEvent false
                val codePoint = event.utf16CodePoint
                if (codePoint < 32 || codePoint == 127) return@onPreviewKeyEvent false
                val text = fieldValue.text + codePoint.toChar()
                fieldValue = TextFieldValue(text, TextRange(text.length))
                viewModel.onQueryChange(text)
                runCatching { contentEntryFocusRequester.requestFocus() }
                true
            }
    ) {
        if (showInlineSearchBar) {
        val searchBorderColor by animateColorAsState(
            targetValue = if (fieldFocused) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.45f),
            animationSpec = ApertureTheme.motion.brandFastEffects(),
            label = "searchBorder",
        )
        val searchBg by animateColorAsState(
            targetValue = if (fieldFocused) ApertureTheme.colorScheme.surfaceContainerHighest else ApertureTheme.colorScheme.surfaceContainerHigh,
            animationSpec = ApertureTheme.motion.brandFastEffects(),
            label = "searchBg",
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            border = Border(BorderStroke(if (fieldFocused) 2.dp else 1.dp, searchBorderColor), shape = CircleShape),
            colors = SurfaceDefaults.colors(containerColor = searchBg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = if (fieldFocused) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                BasicTextField(
                    value = fieldValue,
                    onValueChange = {
                        fieldValue = it
                        if (it.text != query) viewModel.onQueryChange(it.text)
                    },
                    cursorBrush = SolidColor(ApertureTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (drawerFocusRequester != null) {
                                Modifier.focusProperties { left = drawerFocusRequester }
                            } else Modifier
                        )
                        .focusRequester(contentEntryFocusRequester)
                        .onFocusChanged {
                            fieldFocused = it.isFocused
                            if (it.isFocused) onContentFocused(contentEntryFocusRequester)
                        }
                        // down leaves the field for the results, rather than the field keeping it
                        .onPreviewKeyEvent { event ->
                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown &&
                                focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)
                        }
                        .textInputFocusTracking(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = ApertureTheme.colorScheme.onSurface),
                    decorationBox = { innerTextField ->
                        if (query.isEmpty()) {
                            Text("Search movies and shows…", color = ApertureTheme.colorScheme.onSurfaceVariant)
                        }
                        innerTextField()
                    }
                )
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            fieldValue = TextFieldValue("")
                            viewModel.onQueryChange("")
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = ApertureTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(ApertureTheme.spacing.large))
        } else if (query.isNotBlank()) {
            Text(
                text = "${results.size} ${if (results.size == 1) "result" else "results"} for \"$query\"",
                style = MaterialTheme.typography.labelLarge,
                color = ApertureTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        
        val gridState = rememberLazyGridState()
        Box(Modifier.weight(1f).fillMaxWidth()) {
        if (results.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                ExpressiveEmptyState(
                    icon = Icons.Rounded.Search,
                    title = if (query.isBlank()) "Search your library" else "No results for \"$query\"",
                    subtitle = if (query.isBlank()) {
                        "Find local movies, TV shows, or Jellyfin titles instantly."
                    } else {
                        "Check the spelling or try a shorter title."
                    },
                    seed = if (query.isBlank()) "search-idle" else "search-empty",
                )
            }
        } else {
        LazyVerticalGrid(
            state = gridState,
            columns = if (usesMouse) GridCells.Adaptive(desktopAdaptiveGridMinSizeDp().dp) else GridCells.Fixed(5),
            contentPadding = PaddingValues(top = ApertureTheme.spacing.large, bottom = ApertureTheme.spacing.large, end = if (usesMouse) 12.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.medium),
            modifier = Modifier.fillMaxSize().graphicsLayer { clip = false }
        ) {
            itemsIndexed(results, key = { _, result -> result.key }) { index, result ->
                var isFocused by remember { mutableStateOf(false) }
                Box(modifier = Modifier.zIndex(if (isFocused) 1f else 0f)) {
                    when (result) {
                        is me.xdan.aperture.domain.catalog.BrowseEntry.Local -> MediaCard(
                            media = result.media,
                            onClick = { requester -> onMediaClick(result.media.id, requester) },
                            modifier = Modifier.fillMaxWidth(),
                            drawerFocusRequester = drawerFocusRequester.takeIf { index % 5 == 0 },
                            onFocused = {
                                isFocused = true
                                onContentFocused(it)
                            },
                            onLongClick = { requester, opensToRight -> onMediaLongClick(result.media, requester, false, opensToRight) }
                        )
                        is me.xdan.aperture.domain.catalog.BrowseEntry.Remote -> me.xdan.aperture.ui.component.CatalogCard(
                            item = result.item,
                            onClick = { requester -> onRemoteClick(result.item, requester) },
                            modifier = Modifier.fillMaxWidth(),
                            drawerFocusRequester = drawerFocusRequester.takeIf { index % 5 == 0 },
                            onFocused = {
                                isFocused = true
                                onContentFocused(it)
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
    }
}
