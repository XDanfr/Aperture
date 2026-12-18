package me.xdan.aperture.ui.screen.jellyfin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.flow.first
import me.xdan.aperture.data.jellyfin.JellyfinCatalog
import me.xdan.aperture.domain.catalog.CatalogItem
import me.xdan.aperture.ui.component.CatalogCard
import me.xdan.aperture.ui.component.expressive.ExpressiveEmptyState
import me.xdan.aperture.ui.navigation.LocalScreenFilterQuery
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import me.xdan.aperture.ui.platform.desktopAdaptiveGridMinSizeDp
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme
import org.koin.compose.koinInject

/**
 * displays the titles inside a Jellyfin Collection (BoxSet)
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun JellyfinCollectionScreen(
    collectionId: String,
    collectionTitle: String,
    onBack: () -> Unit,
    onItemClick: (CatalogItem, FocusRequester) -> Unit,
    drawerFocusRequester: FocusRequester? = null,
    contentEntryFocusRequester: FocusRequester = FocusRequester.Default,
    onContentFocused: (FocusRequester) -> Unit = {},
) {
    val catalog: JellyfinCatalog = koinInject()
    val account by catalog.activeAccount.collectAsState(null)
    var rawItems by remember(collectionId) { mutableStateOf<List<CatalogItem>?>(null) }

    LaunchedEffect(account?.id, collectionId) {
        val current = account ?: catalog.activeAccount.first()
        rawItems = if (current == null) emptyList() else catalog.collectionItems(current, collectionId)
    }

    val screenFilter = LocalScreenFilterQuery.current.trim()
    val items = remember(rawItems, screenFilter) {
        val list = rawItems ?: return@remember null
        if (screenFilter.isEmpty()) list
        else list.filter { item ->
            item.title.contains(screenFilter, ignoreCase = true) ||
                item.year?.toString()?.contains(screenFilter) == true
        }
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(items?.isNotEmpty()) {
        if (!usesMouse && !items.isNullOrEmpty()) {
            runCatching { contentEntryFocusRequester.requestFocus() }
        }
    }

    Box(Modifier.fillMaxSize().graphicsLayer { clip = false }) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 32.dp, end = 24.dp, top = 24.dp)
                .graphicsLayer { clip = false }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (usesMouse) {
                    M3Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = ApertureTheme.colorScheme.surfaceContainerHigh,
                        contentColor = ApertureTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.size(38.dp).pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Text(
                    text = collectionTitle,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = ApertureBrandFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (items != null) {
                    Text(
                        text = "%,d %s".format(items.size, if (items.size == 1) "title" else "titles"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(ApertureTheme.spacing.large))

            when {
                items == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LoadingIndicator(color = ApertureTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                }
                items.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.CollectionsBookmark,
                        title = if (screenFilter.isNotEmpty()) "No matching titles" else "Empty collection",
                        subtitle = if (screenFilter.isNotEmpty()) {
                            "No titles in $collectionTitle match \"$screenFilter\"."
                        } else {
                            "This Jellyfin collection doesn't have any indexed titles yet."
                        },
                        seed = "collection-$collectionId",
                    )
                }
                else -> {
                    val columns = if (usesMouse) 6 else 5
                    LazyVerticalGrid(
                        state = gridState,
                        columns = if (usesMouse) GridCells.Adaptive(minSize = desktopAdaptiveGridMinSizeDp().dp) else GridCells.Fixed(columns),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 48.dp, end = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.medium),
                        verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large),
                        modifier = Modifier.fillMaxSize().graphicsLayer { clip = false },
                    ) {
                        itemsIndexed(items, key = { _, item -> item.key.toString() }) { index, item ->
                            val isFirstCol = !usesMouse && index % columns == 0
                            val requester = if (index == 0) contentEntryFocusRequester else remember(item.key) { FocusRequester() }
                            CatalogCard(
                                item = item,
                                onClick = { from -> onItemClick(item, from) },
                                focusRequester = requester,
                                drawerFocusRequester = if (isFirstCol) drawerFocusRequester else null,
                                onFocused = onContentFocused,
                            )
                        }
                    }
                }
            }
        }

        PlatformVerticalScrollbar(
            state = gridState,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 12.dp, horizontal = 4.dp),
        )
    }
}
