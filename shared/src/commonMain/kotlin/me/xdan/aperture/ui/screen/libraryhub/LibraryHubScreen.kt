package me.xdan.aperture.ui.screen.libraryhub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.runtime.withFrameNanos
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.flow.first
import me.xdan.aperture.data.jellyfin.JellyfinCatalog
import me.xdan.aperture.domain.catalog.JellyfinImages
import me.xdan.aperture.ui.component.expressive.ExpressiveEmptyState
import me.xdan.aperture.ui.component.expressive.ExpressiveShapeMedallion
import me.xdan.aperture.ui.component.expressive.apertureExpressiveShape
import me.xdan.aperture.ui.navigation.Destination
import me.xdan.aperture.ui.navigation.LocalScreenFilterQuery
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme
import org.koin.compose.koinInject

data class LibraryHubEntry(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val destination: Destination,
    val libraryId: String? = null,
    val primaryImageTag: String? = null,
    val subtitle: String? = null,
)

/**
 * M3 Expressive "Library" hub showing sidebar entries the user chose to keep out of the main
 * sidebar (e.g., Discover, Home Media, Collections, My List, Categories), rendered as clean
 * preview cards with artwork thumbnails or expressive shape medallions
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LibraryHubScreen(
    entries: List<LibraryHubEntry>,
    onOpenDestination: (Destination) -> Unit,
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    onContentFocused: (FocusRequester) -> Unit,
) {
    val catalog: JellyfinCatalog = koinInject()
    val activeAccount by catalog.activeAccount.collectAsState(null)
    val screenFilter = LocalScreenFilterQuery.current.trim()

    val azEntries = remember {
        listOf(
            LibraryHubEntry(
                key = "az_all",
                label = "All Titles (A–Z)",
                icon = Icons.Rounded.SortByAlpha,
                destination = Destination.AllTitles("all"),
                subtitle = "Movies & TV Shows",
            ),
            LibraryHubEntry(
                key = "az_movies",
                label = "Movies (A–Z)",
                icon = Icons.Rounded.Movie,
                destination = Destination.AllTitles("movies"),
                subtitle = "Alphabetical index",
            ),
            LibraryHubEntry(
                key = "az_shows",
                label = "TV Shows (A–Z)",
                icon = Icons.Rounded.Tv,
                destination = Destination.AllTitles("shows"),
                subtitle = "Alphabetical index",
            ),
        )
    }

    val allEntries = remember(azEntries, entries) { azEntries + entries }

    val visibleEntries = remember(allEntries, screenFilter) {
        if (screenFilter.isEmpty()) allEntries
        else allEntries.filter { it.label.contains(screenFilter, ignoreCase = true) }
    }

    // resolve preview backdrop/poster artwork per Jellyfin library entry when available
    var previewArtwork by remember(activeAccount?.id, entries) { mutableStateOf<Map<String, String>>(emptyMap()) }
    LaunchedEffect(activeAccount?.id, entries) {
        val account = activeAccount ?: return@LaunchedEffect
        val images = JellyfinImages(account.baseUrl)
        val resolved = mutableMapOf<String, String>()
        entries.forEach { entry ->
            val libId = entry.libraryId
            if (libId != null) {
                val direct = entry.primaryImageTag?.let { tag ->
                    images.image(libId, "Primary", tag, 640)
                }
                val fromRecent = if (direct == null) {
                    runCatching { catalog.recentlyAdded(account, libId, limit = 1).first().firstOrNull() }.getOrNull()
                        ?.let { it.backdrop ?: it.thumb ?: it.poster }
                } else null
                (direct ?: fromRecent)?.let { resolved[entry.key] = it }
            }
        }
        previewArtwork = resolved
    }

    LaunchedEffect(visibleEntries.isNotEmpty()) {
        if (usesMouse || visibleEntries.isEmpty()) return@LaunchedEffect
        repeat(20) {
            withFrameNanos { }
            if (runCatching { contentEntryFocusRequester.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
        }
    }

    if (visibleEntries.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
                .then(if (drawerFocusRequester != null) Modifier.focusProperties { left = drawerFocusRequester } else Modifier)
                .focusRequester(contentEntryFocusRequester)
                .focusable()
                .onFocusChanged { if (it.isFocused) onContentFocused(contentEntryFocusRequester) },
            contentAlignment = Alignment.Center,
        ) {
            ExpressiveEmptyState(
                icon = Icons.Rounded.VideoLibrary,
                title = if (entries.isNotEmpty() && screenFilter.isNotEmpty()) "No matching libraries" else "Everything is in your sidebar",
                subtitle = if (entries.isNotEmpty() && screenFilter.isNotEmpty()) {
                    "Nothing in Library matches \"$screenFilter\"."
                } else {
                    "Hide any section in Settings › Sidebar to keep it neatly tucked here instead."
                },
                seed = "library-hub-empty",
            )
        }
        return
    }

    val gridState = rememberLazyGridState()
    val columns = if (usesMouse) 3 else 3

    Box(Modifier.fillMaxSize().graphicsLayer { clip = false }) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 32.dp, end = 24.dp, top = 24.dp)
                .graphicsLayer { clip = false }
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = ApertureBrandFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = "${visibleEntries.size} ${if (visibleEntries.size == 1) "section" else "sections"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }

            Spacer(Modifier.height(ApertureTheme.spacing.large))

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(top = 6.dp, bottom = 48.dp, end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize().graphicsLayer { clip = false },
            ) {
                itemsIndexed(visibleEntries, key = { _, e -> e.key }) { index, entry ->
                    val requester = if (index == 0) contentEntryFocusRequester else remember(entry.key) { FocusRequester() }
                    val isFirstCol = !usesMouse && index % columns == 0
                    LibraryHubCard(
                        entry = entry,
                        artworkUrl = previewArtwork[entry.key],
                        focusRequester = requester,
                        drawerFocusRequester = if (isFirstCol) drawerFocusRequester else null,
                        onFocused = onContentFocused,
                        onClick = { onOpenDestination(entry.destination) },
                    )
                }
            }
        }

        PlatformVerticalScrollbar(
            state = gridState,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 12.dp, horizontal = 4.dp),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun LibraryHubCard(
    entry: LibraryHubEntry,
    artworkUrl: String?,
    focusRequester: FocusRequester,
    drawerFocusRequester: FocusRequester?,
    onFocused: (FocusRequester) -> Unit,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(24.dp)
    val primary = ApertureTheme.colorScheme.primary
    val container = ApertureTheme.colorScheme.surfaceContainerHigh
    val context = LocalPlatformContext.current

    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = if (usesMouse) 1.02f else 1.045f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = container,
            focusedContainerColor = ApertureTheme.colorScheme.surfaceContainerHighest,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.35f)),
                shape = shape,
            ),
            focusedBorder = Border(
                border = BorderStroke(3.dp, primary),
                shape = shape,
            ),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .then(if (drawerFocusRequester != null) Modifier.focusProperties { left = drawerFocusRequester } else Modifier)
            .focusRequester(focusRequester)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused(focusRequester)
            }
            .then(if (usesMouse) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (!artworkUrl.isNullOrBlank()) {
                val request = remember(artworkUrl, context) {
                    ImageRequest.Builder(context)
                        .data(artworkUrl)
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.12f),
                                    0.55f to Color.Black.copy(alpha = 0.48f),
                                    1.0f to Color.Black.copy(alpha = 0.86f),
                                )
                            )
                        )
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    primary.copy(alpha = if (focused) 0.28f else 0.16f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.24f),
                                    container,
                                )
                            )
                        )
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ExpressiveShapeMedallion(
                    shape = apertureExpressiveShape(entry.key),
                    containerColor = if (focused) primary else ApertureTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f),
                    contentColor = if (focused) ApertureTheme.colorScheme.onPrimary else primary,
                    size = 44.dp,
                ) {
                    Icon(
                        imageVector = entry.icon,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = ApertureBrandFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = entry.subtitle ?: if (entry.libraryId != null) "Jellyfin library" else "Saved section",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.76f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
