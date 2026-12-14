package me.xdan.aperture.ui.screen.categories

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
import me.xdan.aperture.data.local.entity.MediaEntity
import me.xdan.aperture.domain.catalog.BrowseEntry
import me.xdan.aperture.domain.catalog.CatalogItem
import me.xdan.aperture.ui.component.CatalogCard
import me.xdan.aperture.ui.component.MediaCard
import me.xdan.aperture.ui.component.artworkUrl
import me.xdan.aperture.ui.component.expressive.ExpressiveEmptyState
import me.xdan.aperture.ui.component.expressive.ExpressiveShapeMedallion
import me.xdan.aperture.ui.component.expressive.apertureExpressiveShape
import me.xdan.aperture.ui.component.expressive.navDestinationShape
import me.xdan.aperture.ui.navigation.LocalScreenFilterQuery
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import me.xdan.aperture.ui.platform.desktopAdaptiveGridMinSizeDp
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun CategoriesScreen(
    viewModel: CategoriesViewModel,
    onOpenCategory: (String) -> Unit,
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    onContentFocused: (FocusRequester) -> Unit,
) {
    val allCategories by viewModel.categories.collectAsState()
    val screenFilter = LocalScreenFilterQuery.current.trim()
    val categories = remember(allCategories, screenFilter) {
        if (screenFilter.isEmpty()) allCategories
        else allCategories.filter { it.name.contains(screenFilter, ignoreCase = true) }
    }

    LaunchedEffect(categories.isNotEmpty()) {
        if (!usesMouse && categories.isNotEmpty()) {
            runCatching { contentEntryFocusRequester.requestFocus() }
        }
    }

    if (categories.isEmpty()) {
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
                icon = Icons.Rounded.Category,
                title = if (allCategories.isNotEmpty() && screenFilter.isNotEmpty()) "No matching categories" else "No categories yet",
                subtitle = if (allCategories.isNotEmpty() && screenFilter.isNotEmpty()) {
                    "No categories match \"$screenFilter\"."
                } else {
                    "Genres appear automatically once your local or Jellyfin metadata has synced."
                },
                seed = "categories-empty",
            )
        }
        return
    }

    val gridState = rememberLazyGridState()
    val columns = if (usesMouse) GridCells.Adaptive(240.dp) else GridCells.Fixed(4)
    val tvColumnCount = 4

    Column(
        modifier = Modifier
            .fillMaxSize()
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
                    shape = navDestinationShape("categories"),
                    containerColor = ApertureTheme.colorScheme.primaryContainer,
                    contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                    size = 40.dp,
                ) {
                    Icon(Icons.Rounded.Category, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Text(
                    "Categories",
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
                        "${categories.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(ApertureTheme.spacing.medium))
        } else {
            Text(
                text = "${categories.size} ${if (categories.size == 1) "category" else "categories"}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = ApertureBrandFontFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = ApertureTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyVerticalGrid(
                state = gridState,
                columns = columns,
                modifier = Modifier.fillMaxSize().graphicsLayer { clip = false },
                contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp, end = if (usesMouse) 12.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                itemsIndexed(categories, key = { _, bucket -> bucket.name }) { index, bucket ->
                    val cardRequester = if (index == 0) contentEntryFocusRequester else remember(bucket.name) { FocusRequester() }
                    CategoryTile(
                        bucket = bucket,
                        onClick = { onOpenCategory(bucket.name) },
                        focusRequester = cardRequester,
                        drawerFocusRequester = drawerFocusRequester.takeIf { index % tvColumnCount == 0 },
                        onFocused = onContentFocused,
                    )
                }
            }
            PlatformVerticalScrollbar(
                state = gridState,
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 8.dp),
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CategoryTile(
    bucket: CategoryBucket,
    onClick: () -> Unit,
    focusRequester: FocusRequester,
    drawerFocusRequester: FocusRequester?,
    onFocused: (FocusRequester) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(24.dp)
    val context = LocalPlatformContext.current
    val backdropModel = remember(bucket.backdropPath, context) {
        bucket.backdropPath?.let { path ->
            ImageRequest.Builder(context)
                .data(artworkUrl(path, "w780"))
                .crossfade(180)
                .build()
        }
    }

    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = ApertureTheme.colorScheme.surfaceContainerHigh,
            focusedContainerColor = ApertureTheme.colorScheme.surfaceContainerHighest,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.35f)),
                shape = shape,
            ),
            focusedBorder = Border(
                border = BorderStroke(2.5.dp, ApertureTheme.colorScheme.primary),
                shape = shape,
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = if (usesMouse) 1.02f else 1.05f),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .zIndex(if (focused) 1f else 0f)
            .then(if (drawerFocusRequester != null) Modifier.focusProperties { left = drawerFocusRequester } else Modifier)
            .focusRequester(focusRequester)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused(focusRequester)
            }
            .then(if (usesMouse) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (backdropModel != null) {
                AsyncImage(
                    model = backdropModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.25f),
                            1f to Color.Black.copy(alpha = 0.84f),
                        )
                    )
            )
            ExpressiveShapeMedallion(
                shape = apertureExpressiveShape(bucket.name),
                containerColor = ApertureTheme.colorScheme.primaryContainer.copy(alpha = 0.90f),
                contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                size = 34.dp,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            ) {
                Icon(Icons.Rounded.Category, contentDescription = null, modifier = Modifier.size(17.dp))
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = bucket.name,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = ApertureBrandFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${bucket.entries.size} ${if (bucket.entries.size == 1) "title" else "titles"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    categoryName: String,
    viewModel: CategoriesViewModel,
    onBack: () -> Unit,
    onMediaClick: (Long, FocusRequester) -> Unit,
    onMediaLongClick: (MediaEntity, FocusRequester, Boolean, Boolean) -> Unit,
    onRemoteClick: (CatalogItem, FocusRequester) -> Unit,
    drawerFocusRequester: FocusRequester?,
    contentEntryFocusRequester: FocusRequester,
    onContentFocused: (FocusRequester) -> Unit,
) {
    val allCategories by viewModel.categories.collectAsState()
    val bucket = remember(allCategories, categoryName) {
        allCategories.firstOrNull { it.name.equals(categoryName, ignoreCase = true) }
    }
    val allEntries = bucket?.entries.orEmpty()
    val screenFilter = LocalScreenFilterQuery.current.trim()
    val entries = remember(allEntries, screenFilter) {
        if (screenFilter.isEmpty()) allEntries
        else allEntries.filter { entry ->
            when (entry) {
                is BrowseEntry.Local ->
                    entry.media.title.contains(screenFilter, ignoreCase = true) ||
                        entry.media.year?.toString()?.contains(screenFilter) == true
                is BrowseEntry.Remote ->
                    entry.item.title.contains(screenFilter, ignoreCase = true) ||
                        entry.item.year?.toString()?.contains(screenFilter) == true
            }
        }
    }

    LaunchedEffect(entries.isNotEmpty()) {
        if (!usesMouse && entries.isNotEmpty()) {
            runCatching { contentEntryFocusRequester.requestFocus() }
        }
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(screenFilter) { gridState.scrollToItem(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = if (usesMouse) 24.dp else 32.dp,
                end = 16.dp,
                top = if (usesMouse) 16.dp else 24.dp,
            )
            .graphicsLayer { clip = false }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (usesMouse) {
                M3Surface(
                    shape = CircleShape,
                    color = ApertureTheme.colorScheme.surfaceContainerHigh,
                    contentColor = ApertureTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Categories", modifier = Modifier.size(18.dp))
                    }
                }
            }
            Text(
                text = bucket?.name ?: categoryName,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = ApertureBrandFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            M3Surface(
                shape = CircleShape,
                color = ApertureTheme.colorScheme.surfaceContainerHigh,
                contentColor = ApertureTheme.colorScheme.onSurfaceVariant,
            ) {
                Text(
                    text = if (entries.size == allEntries.size) "${allEntries.size}" else "${entries.size} of ${allEntries.size}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        if (entries.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                ExpressiveEmptyState(
                    icon = Icons.Rounded.Category,
                    title = "No matches",
                    subtitle = if (screenFilter.isNotEmpty()) {
                        "Nothing in $categoryName matches \"$screenFilter\"."
                    } else {
                        "No titles in this category."
                    },
                    seed = "category-detail-empty",
                )
            }
            return@Column
        }

        Box(Modifier.weight(1f).fillMaxWidth().graphicsLayer { clip = false }) {
            LazyVerticalGrid(
                state = gridState,
                columns = if (usesMouse) GridCells.Adaptive(desktopAdaptiveGridMinSizeDp().dp) else GridCells.Fixed(5),
                modifier = Modifier.fillMaxSize().graphicsLayer { clip = false },
                contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp, end = if (usesMouse) 12.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large),
                horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large),
            ) {
                itemsIndexed(entries, key = { _, entry -> entry.key }) { index, entry ->
                    var visible by remember(entry.key) { mutableStateOf(false) }
                    var isFocused by remember { mutableStateOf(false) }
                    LaunchedEffect(entry.key) { visible = true }
                    val entryRequester = contentEntryFocusRequester.takeIf { index == 0 }
                    val onFocused: (FocusRequester) -> Unit = {
                        isFocused = true
                        onContentFocused(it)
                    }
                    Box(modifier = Modifier.zIndex(if (isFocused) 1f else 0f)) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = visible,
                            enter = fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.94f),
                        ) {
                            when (entry) {
                                is BrowseEntry.Local -> MediaCard(
                                    media = entry.media,
                                    onClick = { requester -> onMediaClick(entry.media.id, requester) },
                                    modifier = Modifier.fillMaxWidth(),
                                    focusRequester = entryRequester,
                                    drawerFocusRequester = drawerFocusRequester.takeIf { index % 5 == 0 },
                                    onFocused = onFocused,
                                    onLongClick = { requester, opensToRight ->
                                        onMediaLongClick(entry.media, requester, false, opensToRight)
                                    },
                                )
                                is BrowseEntry.Remote -> CatalogCard(
                                    item = entry.item,
                                    onClick = { requester -> onRemoteClick(entry.item, requester) },
                                    modifier = Modifier.fillMaxWidth(),
                                    focusRequester = entryRequester,
                                    drawerFocusRequester = drawerFocusRequester.takeIf { index % 5 == 0 },
                                    onFocused = onFocused,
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
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 8.dp),
            )
        }
    }
}
