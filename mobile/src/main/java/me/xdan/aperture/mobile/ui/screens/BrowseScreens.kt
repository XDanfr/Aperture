package me.xdan.aperture.mobile.ui.screens

import me.xdan.aperture.ui.theme.LocalSeasonalSnowState
import me.xdan.aperture.ui.theme.SeasonalSnowState
import me.xdan.aperture.ui.theme.seasonalSnowCap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.xdan.aperture.companion.protocol.CompanionCollection
import me.xdan.aperture.mobile.data.Library
import me.xdan.aperture.mobile.data.LibraryCategory
import me.xdan.aperture.mobile.data.LibraryEntry
import me.xdan.aperture.mobile.data.LibraryPageIds
import me.xdan.aperture.mobile.data.progressFraction
import me.xdan.aperture.mobile.data.resolveLibraryCategories
import me.xdan.aperture.mobile.ui.components.Artwork
import me.xdan.aperture.mobile.ui.components.CollectionIcons
import me.xdan.aperture.mobile.ui.components.CompanionEmphasizedType
import me.xdan.aperture.mobile.ui.components.CompanionShapes
import me.xdan.aperture.mobile.ui.components.EmptyState
import me.xdan.aperture.mobile.ui.components.ExpressiveConnectedGroup
import me.xdan.aperture.mobile.ui.components.ExpressiveShapeMedallion
import me.xdan.aperture.mobile.ui.components.ExpressiveWatermarkShape
import me.xdan.aperture.mobile.ui.components.LocalDeviceNoun
import me.xdan.aperture.mobile.ui.components.PosterCard
import me.xdan.aperture.mobile.ui.components.PosterGridMinSize
import me.xdan.aperture.mobile.ui.components.ScreenHeader
import me.xdan.aperture.mobile.ui.components.categoryExpressiveShape
import me.xdan.aperture.mobile.ui.components.pressScale
import me.xdan.aperture.mobile.ui.theme.CompanionMotion

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibraryLoading(modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "mobileSkeletonPulse")
    val shimmerAlpha by pulse.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mobileSkeletonAlpha",
    )
    val barColor = MaterialTheme.colorScheme.onSurface.copy(alpha = shimmerAlpha)

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // hero card skeleton
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.width(110.dp).height(12.dp).clip(CircleShape).background(barColor))
                    Box(Modifier.width(190.dp).height(26.dp).clip(RoundedCornerShape(10.dp)).background(barColor))
                    Box(Modifier.width(120.dp).height(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = shimmerAlpha + 0.08f)))
                }
            }
            // shelf skeleton
            Box(Modifier.width(140.dp).height(18.dp).clip(CircleShape).background(barColor))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(barColor)
                    )
                }
            }
            Box(Modifier.width(160.dp).height(18.dp).clip(CircleShape).background(barColor))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(barColor)
                    )
                }
            }
        }

        ContainedLoadingIndicator(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            indicatorColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
                .align(Alignment.Center)
                .size(52.dp),
        )
    }
}

enum class MovieSort(val label: String, val defaultDescending: Boolean) {
    TITLE("A–Z", false),
    RECENT("Added", true),
    YEAR("Year", true)
}

/** header info hoisted to Classic framed top chrome when a Library subpage is active */
data class ClassicSubpageHeader(
    val title: String,
    val subtitle: String? = null,
    val onBack: () -> Unit,
)

/**
 * the Library tab: each category renders as a rich preview card with a horizontal
 * thumbnail carousel and opens its own animated grid with predictive back
 */
@Composable
fun LibraryScreen(
    library: Library,
    libraryOrder: List<String>?,
    contentPadding: PaddingValues,
    onOpen: (LibraryEntry) -> Unit,
    onOpenSearch: () -> Unit,
    onCustomizeLibrary: () -> Unit,
    showHeader: Boolean = true,
    onSubpageHeaderChange: ((ClassicSubpageHeader?) -> Unit)? = null,
) {
    var activePage by rememberSaveable { mutableStateOf<String?>(null) }
    var isExiting by remember { mutableStateOf(false) }
    var gestureEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var releaseProgress by remember { mutableFloatStateOf(0f) }

    val enterProgress = remember { Animatable(if (activePage != null) 1f else 0f) }
    val backProgress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    fun openPage(id: String) {
        if (activePage != null && !isExiting) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        activePage = id
        isExiting = false
        releaseProgress = 0f
        gestureEdge = BackEventCompat.EDGE_LEFT
        scope.launch {
            backProgress.snapTo(0f)
            enterProgress.snapTo(0f)
            enterProgress.animateTo(1f, CompanionMotion.brandSpatial())
        }
    }

    suspend fun commitBack() {
        if (isExiting || activePage == null) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        releaseProgress = backProgress.value
        isExiting = true
        try {
            backProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = CompanionMotion.emphasized)
            )
        } finally {
            activePage = null
            isExiting = false
            releaseProgress = 0f
            backProgress.snapTo(0f)
            enterProgress.snapTo(0f)
        }
    }

    PredictiveBackHandler(enabled = activePage != null && !isExiting) { events ->
        try {
            events.collect { event ->
                gestureEdge = event.swipeEdge
                backProgress.snapTo(event.progress)
            }
            commitBack()
        } catch (_: CancellationException) {
            backProgress.animateTo(0f, CompanionMotion.brandFastSpatial())
        }
    }

    val current = activePage
    val p = backProgress.value
    val e = enterProgress.value

    val subpageBack: () -> Unit = { if (!isExiting) scope.launch { commitBack() } }
    LaunchedEffect(current, library, showHeader) {
        if (showHeader || current == null) {
            onSubpageHeaderChange?.invoke(null)
        } else {
            val (subTitle, count) = when (current) {
                LibraryPageIds.MY_LIST -> "My List" to library.favourites.size
                LibraryPageIds.DISCOVER -> "Discover" to library.discover.size
                else -> {
                    val col = library.collections.firstOrNull { it.key == current }
                    (col?.name ?: "Library") to library.entriesIn(current).size
                }
            }
            val subCount = if (count == 0) null else if (count == 1) "1 title" else "$count titles"
            onSubpageHeaderChange?.invoke(ClassicSubpageHeader(subTitle, subCount, subpageBack))
        }
    }
    DisposableEffect(Unit) {
        onDispose { onSubpageHeaderChange?.invoke(null) }
    }

    Box(Modifier.fillMaxSize()) {
        // base layer stays composed so scroll position is preserved on return,
        // but pauses snow registration while a subpage covers it so hidden cards never draw over subpages.
        val parentSnow = LocalSeasonalSnowState.current
        CompositionLocalProvider(
            LocalSeasonalSnowState provides if (current != null) SeasonalSnowState.Disabled else parentSnow
        ) {
            LibraryIndex(
                library = library,
                libraryOrder = libraryOrder,
                contentPadding = contentPadding,
                onSelect = ::openPage,
                onOpenEntry = onOpen,
                onOpenSearch = onOpenSearch,
                onCustomizeLibrary = onCustomizeLibrary,
                showHeader = showHeader,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (current != null) {
                            val reveal = if (p > 0f) p else (1f - e).coerceIn(0f, 1f)
                            val scale = 0.92f + 0.08f * reveal
                            scaleX = scale
                            scaleY = scale
                            alpha = 0.45f + 0.55f * reveal
                            translationX = (-24f * (1f - reveal)).dp.toPx()
                        }
                    }
            )
        }

        if (current != null && !isExiting) {
            // absorb any pointer event on empty space so it never leaks to LibraryIndex underneath
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    }
            )
        }

        if (current != null) {
            val dir = if (gestureEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
            val cornerProgress = (p * 2.5f).coerceIn(0f, 1f)
            val cornerDp = (28f * cornerProgress).dp
            val pageAlpha = if (isExiting) {
                ((1f - p) / (1f - releaseProgress).coerceAtLeast(0.05f)).coerceIn(0f, 1f)
            } else if (p > 0f) {
                1f
            } else {
                e.coerceIn(0f, 1f)
            }
            val safeOpen: (LibraryEntry) -> Unit = { entry -> if (!isExiting) onOpen(entry) }
            val safeBack: () -> Unit = { if (!isExiting) scope.launch { commitBack() } }
            val safeSearch: () -> Unit = { if (!isExiting) onOpenSearch() }

            val subpageSnow = if (isExiting) SeasonalSnowState.Disabled else parentSnow
            CompositionLocalProvider(LocalSeasonalSnowState provides subpageSnow) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = (12f * p).dp,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (p > 0f) {
                            val scale = 1f - 0.16f * p
                            scaleX = scale
                            scaleY = scale
                            translationX = dir * (p * size.width * 0.18f + (p * p) * size.width * 0.20f)
                            shape = RoundedCornerShape(cornerDp)
                            clip = true
                        } else {
                            translationX = (1f - e) * size.width * 0.22f
                        }
                        alpha = pageAlpha
                    }
            ) {
                when (current) {
                    LibraryPageIds.MY_LIST -> EntryGrid(
                        title = "My List",
                        entries = library.favourites,
                        contentPadding = contentPadding,
                        onOpen = safeOpen,
                        emptyMessage = "Add titles to My List from their details, here or on your ${LocalDeviceNoun.current}.",
                        onBack = safeBack,
                        onOpenSearch = safeSearch,
                        showHeader = showHeader,
                    )
                    LibraryPageIds.DISCOVER -> DiscoverScreen(
                        library = library,
                        contentPadding = contentPadding,
                        onOpen = safeOpen,
                        onOpenSearch = safeSearch,
                        onBack = safeBack,
                        showHeader = showHeader,
                    )
                    else -> {
                        val collection = library.collections.firstOrNull { it.key == current }
                        EntryGrid(
                            title = collection?.name ?: "Library",
                            entries = library.entriesIn(current),
                            contentPadding = contentPadding,
                            onOpen = safeOpen,
                            emptyMessage = "Nothing here yet. Titles your ${LocalDeviceNoun.current} finds will appear here.",
                            onBack = safeBack,
                            onOpenSearch = safeSearch,
                            showHeader = showHeader,
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun LibraryIndex(
    library: Library,
    libraryOrder: List<String>?,
    contentPadding: PaddingValues,
    onSelect: (String) -> Unit,
    onOpenEntry: (LibraryEntry) -> Unit,
    onOpenSearch: () -> Unit,
    onCustomizeLibrary: () -> Unit,
    showHeader: Boolean = true,
    modifier: Modifier = Modifier
) {
    val categories = remember(libraryOrder, library) {
        resolveLibraryCategories(libraryOrder, library)
    }

    LazyColumn(
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + if (showHeader) 0.dp else 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
    ) {
        if (showHeader) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ScreenHeader(
                    title = "Library",
                    actions = {
                        IconButton(onClick = onCustomizeLibrary) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = "Reorder library")
                        }
                    }
                )
                Surface(
                    onClick = onOpenSearch,
                    shape = SearchBarDefaults.inputFieldShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(52.dp)
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Search your library",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        }
        }

        items(categories, key = { it.id }) { category ->
            val entries = remember(library, category.id) {
                when {
                    category.isMyList -> library.favourites.sortedByDescending { it.dateAdded }
                    category.isDiscover -> library.discover
                    else -> library.entriesIn(category.id).sortedByDescending { it.dateAdded }
                }
            }
            CategoryPreviewCard(
                category = category,
                entries = entries,
                isDiscover = category.isDiscover,
                onOpenCategory = { onSelect(category.id) },
                onOpenEntry = onOpenEntry,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .animateItem(
                        fadeInSpec = CompanionMotion.brandEffects(),
                        placementSpec = CompanionMotion.brandSpatial()
                    )
            )
        }
    }
}

@Composable
private fun CategoryPreviewCard(
    category: LibraryCategory,
    entries: List<LibraryEntry>,
    isDiscover: Boolean,
    onOpenCategory: () -> Unit,
    onOpenEntry: (LibraryEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryShape = categoryExpressiveShape(category.id)
    val watermarkTint = if (category.isMyList) {
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f)
    } else if (category.isDiscover) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
    }
    val medallionBg = if (category.isMyList) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else if (category.isDiscover) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val medallionFg = if (category.isMyList) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else if (category.isDiscover) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .seasonalSnowCap(cornerInset = 22.dp, maxHeight = 6.5.dp, seedBias = category.hashCode(), catchChance = 0.56f)
    ) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))) {
            ExpressiveWatermarkShape(
                shape = categoryShape,
                tint = watermarkTint,
                size = 116.dp,
                rotationDegrees = 18f,
                modifier = Modifier.align(Alignment.TopEnd).graphicsLayer {
                    translationX = 28.dp.toPx()
                    translationY = (-30).dp.toPx()
                },
            )
            Column(Modifier.padding(vertical = 12.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenCategory)
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveShapeMedallion(
                        shape = categoryShape,
                        containerColor = medallionBg,
                        contentColor = medallionFg,
                        size = 44.dp,
                    ) {
                        Icon(
                            CollectionIcons.forId(category.iconId),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            category.name,
                            style = CompanionEmphasizedType.titleMediumEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (entries.size == 1) "1 title" else "${entries.size} titles",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Open ${category.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (entries.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    val preview = remember(entries) { entries.take(10) }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(preview, key = { it.key }) { entry ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val requested = isDiscover && (entry as? LibraryEntry.Movie)?.media?.isFavorite == true
                        Box(
                            Modifier
                                .width(90.dp)
                                .pressScale(interactionSource)
                                .clip(CompanionShapes.posterSmall)
                                .clickable(interactionSource = interactionSource, indication = null) {
                                    onOpenEntry(entry)
                                }
                        ) {
                            Artwork(
                                path = entry.posterPath,
                                size = "w185",
                                contentDescription = entry.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f / 3f)
                                    .clip(CompanionShapes.posterSmall)
                                    .border(
                                        width = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                        shape = CompanionShapes.posterSmall
                                    )
                            )
                            if (requested) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                                ) {
                                    Text(
                                        "Req",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (entries.size > 6) {
                        item(key = "see_all:${category.id}") {
                            Surface(
                                onClick = onOpenCategory,
                                shape = CompanionShapes.posterSmall,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .width(90.dp)
                                    .aspectRatio(2f / 3f)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "See all",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

/** discover: titles that can be requested. Selecting one offers Download. */
@Composable
fun DiscoverScreen(
    library: Library,
    contentPadding: PaddingValues,
    onOpen: (LibraryEntry) -> Unit,
    onOpenSearch: () -> Unit,
    onBack: (() -> Unit)? = null,
    showHeader: Boolean = true,
) {
    EntryGrid(
        title = "Discover",
        entries = library.discover,
        contentPadding = contentPadding,
        onOpen = onOpen,
        emptyMessage = "Nothing to discover right now.",
        sortable = true,
        defaultSort = MovieSort.RECENT,
        onBack = onBack,
        onOpenSearch = onOpenSearch,
        showHeader = showHeader,
        subtitle = { entry ->
            if ((entry as? LibraryEntry.Movie)?.media?.isFavorite == true) "Requested"
            else (entry as? LibraryEntry.Movie)?.media?.year?.toString()
        },
        badge = { entry ->
            if ((entry as? LibraryEntry.Movie)?.media?.isFavorite == true) "Requested" else null
        }
    )
}

/** A pinned server collection rendered as its own top-level tab */
@Composable
fun CollectionTabScreen(
    collection: CompanionCollection,
    library: Library,
    contentPadding: PaddingValues,
    onOpen: (LibraryEntry) -> Unit,
    onOpenSearch: () -> Unit,
    showHeader: Boolean = true,
) {
    EntryGrid(
        title = collection.name,
        entries = library.entriesIn(collection.key),
        contentPadding = contentPadding,
        onOpen = onOpen,
        emptyMessage = "Nothing here yet. Titles your ${LocalDeviceNoun.current} finds will appear here.",
        onOpenSearch = onOpenSearch,
        showHeader = showHeader,
    )
}

/** my List pinned as its own top-level tab */
@Composable
fun MyListTabScreen(
    library: Library,
    contentPadding: PaddingValues,
    onOpen: (LibraryEntry) -> Unit,
    onOpenSearch: () -> Unit,
    showHeader: Boolean = true,
) {
    EntryGrid(
        title = "My List",
        entries = library.favourites,
        contentPadding = contentPadding,
        onOpen = onOpen,
        emptyMessage = "Add titles to My List from their details, here or on your ${LocalDeviceNoun.current}.",
        onOpenSearch = onOpenSearch,
        showHeader = showHeader,
    )
}

/** A grid of films and shows, sortable by title, date added or year, with direction toggle */
@Composable
private fun EntryGrid(
    title: String,
    entries: List<LibraryEntry>,
    contentPadding: PaddingValues,
    onOpen: (LibraryEntry) -> Unit,
    emptyMessage: String,
    sortable: Boolean = true,
    defaultSort: MovieSort = MovieSort.TITLE,
    onBack: (() -> Unit)? = null,
    onOpenSearch: (() -> Unit)? = null,
    showHeader: Boolean = true,
    subtitle: (LibraryEntry) -> String? = { entry ->
        when (entry) {
            is LibraryEntry.Movie -> entry.media.year?.toString()
            is LibraryEntry.Show -> "${entry.group.episodes.size} episode${if (entry.group.episodes.size == 1) "" else "s"}"
        }
    },
    badge: (LibraryEntry) -> String? = { null }
) {
    var sort by rememberSaveable(title) { mutableStateOf(defaultSort) }
    var descending by rememberSaveable(title) { mutableStateOf(defaultSort.defaultDescending) }
    val haptics = LocalHapticFeedback.current
    val sorted = remember(entries, sort, descending) {
        val base = when (sort) {
            MovieSort.TITLE -> entries.sortedBy { it.title.lowercase() }
            MovieSort.RECENT -> entries.sortedBy { it.dateAdded }
            MovieSort.YEAR -> entries.sortedBy { it.year ?: 0 }
        }
        if (descending) base.asReversed() else base
    }
    PosterGrid(
        title = title,
        subtitle = if (entries.isEmpty()) null else if (entries.size == 1) "1 title" else "${entries.size} titles",
        contentPadding = contentPadding,
        empty = entries.isEmpty(),
        emptyMessage = emptyMessage,
        onBack = onBack,
        onOpenSearch = onOpenSearch,
        showHeader = showHeader,
        header = if (!sortable || entries.isEmpty()) null else {
            {
                ExpressiveConnectedGroup(
                    options = MovieSort.entries,
                    selectedOption = sort,
                    onSelect = { option ->
                        if (sort == option) {
                            descending = !descending
                        } else {
                            sort = option
                            descending = option.defaultDescending
                        }
                    },
                    label = { it.label },
                    icon = { option ->
                        if (sort == option) {
                            if (descending) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward
                        } else null
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    ) {
        items(sorted, key = { it.key }) { entry ->
            PosterCard(
                title = entry.title,
                posterPath = entry.posterPath,
                subtitle = subtitle(entry),
                badge = badge(entry),
                progress = (entry as? LibraryEntry.Movie)?.media?.let { m ->
                    m.progressFraction.takeIf { it > 0f && !m.completed }
                },
                onClick = { onOpen(entry) },
                modifier = Modifier.animateItem(
                    fadeInSpec = CompanionMotion.brandFastEffects(),
                    placementSpec = CompanionMotion.brandSpatial()
                )
            )
        }
    }
}

private val LibraryEntry.dateAdded: Long
    get() = when (this) {
        is LibraryEntry.Movie -> media.dateAdded
        is LibraryEntry.Show -> group.episodes.maxOf { it.dateAdded }
    }

private val LibraryEntry.year: Int?
    get() = when (this) {
        is LibraryEntry.Movie -> media.year
        is LibraryEntry.Show -> group.year
    }

@Composable
private fun PosterGrid(
    title: String,
    subtitle: String?,
    contentPadding: PaddingValues,
    empty: Boolean,
    emptyMessage: String,
    onBack: (() -> Unit)? = null,
    onOpenSearch: (() -> Unit)? = null,
    showHeader: Boolean = true,
    header: (@Composable () -> Unit)? = null,
    content: androidx.compose.foundation.lazy.grid.LazyGridScope.() -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(PosterGridMinSize),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + if (showHeader) 0.dp else 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showHeader || header != null) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            // bleed header edge-to-edge across the grid's 16.dp horizontal contentPadding
            Column(
                Modifier.layout { measurable, constraints ->
                    val bleedPx = 16.dp.roundToPx()
                    val widened = if (constraints.maxWidth != androidx.compose.ui.unit.Constraints.Infinity) {
                        constraints.copy(
                            minWidth = constraints.minWidth + bleedPx * 2,
                            maxWidth = constraints.maxWidth + bleedPx * 2
                        )
                    } else constraints
                    val placeable = measurable.measure(widened)
                    layout(constraints.maxWidth.coerceAtMost(placeable.width), placeable.height) {
                        placeable.place(-bleedPx, 0)
                    }
                },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showHeader) {
                    ScreenHeader(
                        title = title,
                        subtitle = subtitle,
                        onBack = onBack,
                        actions = {
                            if (onOpenSearch != null) {
                                IconButton(onClick = onOpenSearch) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Search")
                                }
                            }
                        }
                    )
                }
                header?.invoke()
            }
        }
        }
        if (empty) {
            item(span = { GridItemSpan(maxLineSpan) }) { EmptyState("Nothing here yet", emptyMessage) }
        } else {
            content()
        }
    }
}
