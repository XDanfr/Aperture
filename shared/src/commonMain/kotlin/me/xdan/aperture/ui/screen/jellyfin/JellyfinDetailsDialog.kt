package me.xdan.aperture.ui.screen.jellyfin

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import me.xdan.aperture.ui.component.expressive.ExpressiveConnectedActionGroup
import me.xdan.aperture.ui.component.expressive.ExpressiveConnectedGroup
import me.xdan.aperture.ui.component.expressive.ExpressiveConnectedIconGroup
import me.xdan.aperture.ui.component.expressive.ExpressiveEpisodeListItem
import me.xdan.aperture.ui.component.expressive.ExpressiveFilledButton
import me.xdan.aperture.ui.component.expressive.ExpressiveIconAction
import me.xdan.aperture.ui.component.expressive.ExpressiveTonalIconButton
import me.xdan.aperture.ui.component.expressive.ExpressiveWatermarkShape
import me.xdan.aperture.ui.component.expressive.expressiveSeasonEntrance
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.tv.material3.*
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import me.xdan.aperture.domain.catalog.CatalogItem
import me.xdan.aperture.data.jellyfin.isDiscover
import me.xdan.aperture.ui.component.ArtworkFallback
import me.xdan.aperture.ui.component.MediaInfoDialog
import me.xdan.aperture.ui.component.TitleLogo
import me.xdan.aperture.ui.platform.Dialog
import me.xdan.aperture.ui.platform.edgeToEdgeDialogProperties
import me.xdan.aperture.ui.platform.onBackgroundClick
import me.xdan.aperture.ui.component.expressive.MorphOriginTracker
import me.xdan.aperture.ui.component.expressive.morphFromOrigin
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureTheme
import me.xdan.aperture.ui.theme.GlassBackground
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * A Jellyfin title's details, in the same side panel as local titles. Shows pick an episode;
 * my List and Watched change the server's state. Playback arrives with the player step.
 */
@Composable
fun JellyfinDetailsDialog(
    item: CatalogItem,
    onDismiss: () -> Unit,
    /** plays the title (or a show's chosen episode); true starts from the beginning */
    onPlay: (me.xdan.aperture.domain.model.MediaKey.Jellyfin, Boolean) -> Unit
) {
    val viewModel: JellyfinDetailsViewModel = koinViewModel(key = "details:${item.key.stableId}") {
        parametersOf(item.jellyfinId)
    }
    val state by viewModel.state.collectAsState()
    val info by viewModel.info.collectAsState()
    val message by viewModel.message.collectAsState()
    // the index's copy once it loads, so toggles show at once; the clicked card until then
    val shown = state.item ?: item
    // discover (request) titles aren't on the server yet: favouriting one asks for a download
    val libraries by org.koin.compose.koinInject<me.xdan.aperture.data.jellyfin.JellyfinCatalog>().libraries.collectAsState(emptyList())
    val isDiscover = libraries.firstOrNull { it.id == (shown.libraryId ?: item.libraryId) }?.isDiscover == true
    val target = state.target ?: shown
    var showEpisodes by remember { mutableStateOf(false) }
    val firstAction = remember { FocusRequester() }
    val episodeButton = remember { FocusRequester() }
    var returnToEpisodeButton by remember { mutableStateOf(false) }
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    val morphOrigin = remember(item.key) { if (usesMouse) MorphOriginTracker.consume() else null }

    LaunchedEffect(message) {
        if (message != null) {
            delay(3_000)
            viewModel.clearMessage()
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = edgeToEdgeDialogProperties()) {
        val windowInfo = LocalWindowInfo.current
        LaunchedEffect(windowInfo.isWindowFocused) {
            if (!windowInfo.isWindowFocused) return@LaunchedEffect
            repeat(30) {
                withFrameNanos { }
                if (runCatching { firstAction.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.78f)).onBackgroundClick(onClick = onDismiss)) {
            val isShow = shown.kind == CatalogItem.Kind.SHOW
            val hasInlineEpisodes = usesMouse && isShow && state.episodes.isNotEmpty()
            AnimatedVisibility(
                visibleState = visible,
                enter = when {
                    morphOrigin != null -> fadeIn(ApertureTheme.motion.brandFastEffects())
                    usesMouse -> fadeIn(ApertureTheme.motion.brandFastEffects()) +
                        scaleIn(initialScale = 0.94f, animationSpec = ApertureTheme.motion.brandFastSpatial())
                    else -> slideInHorizontally(ApertureTheme.motion.brandSpatial()) { it } + fadeIn(ApertureTheme.motion.brandFastEffects())
                },
                modifier = Modifier.align(if (usesMouse) Alignment.Center else Alignment.CenterEnd)
            ) {
                val jfPanelShape = if (usesMouse) RoundedCornerShape(28.dp) else RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
                Surface(
                    modifier = if (usesMouse) {
                        Modifier
                            .padding(24.dp)
                            .fillMaxWidth(0.84f)
                            .widthIn(max = 820.dp)
                            .then(
                                if (hasInlineEpisodes) {
                                    Modifier.fillMaxHeight(0.88f).heightIn(max = 820.dp)
                                } else {
                                    Modifier.wrapContentHeight().heightIn(max = 720.dp)
                                }
                            )
                            .morphFromOrigin(morphOrigin, visible = visible.targetState)
                    } else {
                        Modifier
                            .fillMaxHeight()
                            .width(520.dp)
                    },
                    colors = SurfaceDefaults.colors(containerColor = ApertureTheme.colorScheme.surfaceContainerLow),
                    shape = jfPanelShape,
                    border = Border.None
                ) {
                    val artwork = if (shown.kind == CatalogItem.Kind.EPISODE) shown.thumb ?: shown.backdrop else shown.backdrop
                    val showBannerLogo = shown.kind != CatalogItem.Kind.EPISODE && artwork != null && !shown.logo.isNullOrBlank()
                    val playable = if (isShow) state.episode else target
                    val inProgress = (playable?.progress ?: 0f) > 0f

                    if (usesMouse) {
                        // ---------- Desktop Centered Netflix-Style M3 Expressive Modal ----------
                        val listState = rememberLazyListState()
                        val seasons = remember(state.episodes) {
                            state.episodes.map { it.seasonNumber ?: 0 }.distinct().sorted()
                        }
                        var selectedSeason by remember(item.key, seasons) {
                            mutableStateOf(state.episode?.seasonNumber ?: seasons.firstOrNull() ?: 0)
                        }
                        var seasonSwitchCount by remember(item.key) { mutableIntStateOf(0) }
                        var seasonDirection by remember(item.key) { mutableIntStateOf(1) }
                        LaunchedEffect(state.episode?.seasonNumber) {
                            state.episode?.seasonNumber?.let { if (it in seasons) selectedSeason = it }
                        }
                        val seasonEpisodes = remember(state.episodes, selectedSeason) {
                            state.episodes.filter { (it.seasonNumber ?: 0) == selectedSeason }
                        }

                        Box(Modifier.fillMaxWidth().then(if (hasInlineEpisodes) Modifier.fillMaxHeight() else Modifier.wrapContentHeight())) {
                            ExpressiveWatermarkShape(
                                shape = MaterialShapes.SoftBurst.toShape(),
                                tint = ApertureTheme.colorScheme.primary.copy(alpha = 0.05f),
                                size = 220.dp,
                                rotationDegrees = 18f,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .graphicsLayer { translationX = 64f; translationY = 64f }
                            )

                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (hasInlineEpisodes) Modifier.fillMaxHeight() else Modifier.wrapContentHeight()),
                                contentPadding = PaddingValues(bottom = 28.dp),
                            ) {
                                // Edge-to-edge hero artwork fading into surfaceContainerLow
                                item(key = "hero") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(280.dp)
                                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                                    ) {
                                        if (artwork == null) {
                                            ArtworkFallback(
                                                title = shown.title,
                                                isFocused = false,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            AsyncImage(
                                                model = artwork,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colorStops = arrayOf(
                                                            0.0f to Color.Black.copy(alpha = 0.12f),
                                                            0.48f to Color.Black.copy(alpha = 0.28f),
                                                            0.85f to ApertureTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
                                                            1.0f to ApertureTheme.colorScheme.surfaceContainerLow
                                                        )
                                                    )
                                                )
                                        )
                                        if (showBannerLogo) {
                                            TitleLogo(
                                                logoPathOrUrl = shown.logo,
                                                title = shown.title,
                                                maxHeight = 76.dp,
                                                maxWidth = 360.dp,
                                                alignment = Alignment.BottomStart,
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(horizontal = 28.dp, vertical = 18.dp),
                                                fallback = {
                                                    Text(
                                                        shown.title,
                                                        style = MaterialTheme.typography.headlineLarge.copy(
                                                            fontFamily = ApertureBrandFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                        ),
                                                        color = Color.White,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            )
                                        } else {
                                            Text(
                                                text = shown.episodeTitle ?: shown.title,
                                                style = MaterialTheme.typography.headlineLarge.copy(
                                                    fontFamily = ApertureBrandFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = ApertureTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(horizontal = 28.dp, vertical = 16.dp),
                                            )
                                        }
                                    }
                                }

                                // metadata, actions, and synopsis
                                item(key = "meta_actions") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 28.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        // metadata & genre pills
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            val metaText = subheading(shown)
                                            if (metaText.isNotBlank()) {
                                                Text(
                                                    text = metaText,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                    color = ApertureTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        if (shown.genres.isNotEmpty()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                shown.genres.take(4).forEach { genre ->
                                                    Box(
                                                        modifier = Modifier
                                                            .background(ApertureTheme.colorScheme.surfaceContainerHigh, CircleShape)
                                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = genre,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                            color = ApertureTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // progress bar for in-progress movie / active episode
                                        val activeProgress = playable?.progress ?: 0f
                                        if (activeProgress > 0.02f && activeProgress < 0.96f) {
                                            LinearWavyProgressIndicator(
                                                progress = { activeProgress.coerceIn(0f, 1f) },
                                                waveSpeed = 0.dp,
                                                color = ApertureTheme.colorScheme.primary,
                                                trackColor = ApertureTheme.colorScheme.surfaceContainerHighest,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }

                                        // themed M3 Expressive action bar
                                        message?.let {
                                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (isDiscover) {
                                                ExpressiveFilledButton(
                                                    onClick = viewModel::toggleFavorite,
                                                    modifier = Modifier.focusRequester(firstAction),
                                                ) {
                                                    Icon(if (shown.isFavorite) Icons.Rounded.DownloadDone else Icons.Rounded.Download, null, Modifier.size(20.dp))
                                                    Text(
                                                        if (shown.isFavorite) "Requested" else "Download",
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontFamily = ApertureBrandFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                        ),
                                                    )
                                                }
                                                if (shown.isFavorite) {
                                                    Text(
                                                        "Select again to cancel",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = ApertureTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                ExpressiveTonalIconButton(
                                                    icon = Icons.Rounded.Info,
                                                    contentDescription = "Info",
                                                    onClick = viewModel::loadInfo,
                                                )
                                            } else {
                                                ExpressiveConnectedActionGroup(
                                                    onPrimaryClick = { playable?.let { onPlay(it.key as me.xdan.aperture.domain.model.MediaKey.Jellyfin, false) } },
                                                    primaryEnabled = playable != null,
                                                    primaryModifier = Modifier.focusRequester(firstAction),
                                                    primaryContent = {
                                                        Icon(
                                                            if (playable?.played == true && !inProgress) Icons.Rounded.Replay else Icons.Rounded.PlayArrow,
                                                            null,
                                                            Modifier.size(20.dp),
                                                        )
                                                        Text(
                                                            text = when {
                                                                isShow && inProgress && playable?.episodeLabel != null -> "Continue ${playable.episodeLabel}"
                                                                inProgress -> "Continue"
                                                                playable?.played == true -> "Rewatch"
                                                                isShow && playable?.episodeLabel != null -> "Play ${playable.episodeLabel}"
                                                                else -> "Play"
                                                            },
                                                            style = MaterialTheme.typography.titleSmall.copy(
                                                                fontFamily = ApertureBrandFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                            ),
                                                        )
                                                    },
                                                    secondaryIcon = if (inProgress) Icons.Rounded.Replay else null,
                                                    secondaryContentDescription = "Play from the beginning",
                                                    onSecondaryClick = if (inProgress) {
                                                        { playable?.let { onPlay(it.key as me.xdan.aperture.domain.model.MediaKey.Jellyfin, true) } }
                                                    } else null,
                                                )
                                                val watchedLabel = when {
                                                    isShow && target.played -> "Mark episode unwatched"
                                                    isShow -> "Mark episode watched"
                                                    target.played -> "Mark unwatched"
                                                    else -> "Mark watched"
                                                }
                                                ExpressiveConnectedIconGroup(
                                                    actions = listOf(
                                                        ExpressiveIconAction(
                                                            icon = if (shown.isFavorite) Icons.AutoMirrored.Rounded.PlaylistAddCheck else Icons.AutoMirrored.Rounded.PlaylistAdd,
                                                            contentDescription = if (shown.isFavorite) "Remove from My List" else "Add to My List",
                                                            selected = shown.isFavorite,
                                                            onClick = viewModel::toggleFavorite,
                                                        ),
                                                        ExpressiveIconAction(
                                                            icon = if (target.played) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                            contentDescription = watchedLabel,
                                                            selected = target.played,
                                                            onClick = viewModel::togglePlayed,
                                                        ),
                                                        ExpressiveIconAction(
                                                            icon = Icons.Rounded.Info,
                                                            contentDescription = "Info",
                                                            onClick = viewModel::loadInfo,
                                                        ),
                                                    ),
                                                )
                                            }
                                        }

                                        // synopsis
                                        Text(
                                            text = shown.overview ?: state.episode?.overview ?: "No synopsis available.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ApertureTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                        )
                                    }
                                }

                                // inline Season & Episode Selector for Shows
                                if (hasInlineEpisodes) {
                                    item(key = "episodes_header") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 28.dp, end = 28.dp, top = 22.dp, bottom = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Text(
                                                    text = "Episodes",
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontFamily = ApertureBrandFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                    color = ApertureTheme.colorScheme.onSurface,
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .background(ApertureTheme.colorScheme.primaryContainer, CircleShape)
                                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                                ) {
                                                    Text(
                                                        text = "${seasonEpisodes.size}",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = ApertureTheme.colorScheme.onPrimaryContainer,
                                                    )
                                                }
                                            }
                                            if (seasons.size > 1) {
                                                ExpressiveConnectedGroup(
                                                    options = seasons,
                                                    selectedOption = selectedSeason,
                                                    onSelect = { next ->
                                                        if (next != selectedSeason) {
                                                            seasonDirection = if (next >= selectedSeason) 1 else -1
                                                            seasonSwitchCount++
                                                            selectedSeason = next
                                                        }
                                                    },
                                                    label = { if (it == 0) "Specials" else "Season $it" },
                                                    scrollable = true,
                                                    minHeight = 40.dp,
                                                )
                                            }
                                        }
                                    }

                                    itemsIndexed(seasonEpisodes, key = { _, it -> "ep:$selectedSeason:${it.key.stableId}" }) { index, ep ->
                                        val isSelected = ep.key == state.episode?.key
                                        InlineJellyfinEpisodeRow(
                                            episode = ep,
                                            isSelected = isSelected,
                                            index = index,
                                            count = seasonEpisodes.size,
                                            onClick = {
                                                viewModel.selectEpisode(ep)
                                                onPlay(ep.key as me.xdan.aperture.domain.model.MediaKey.Jellyfin, false)
                                            },
                                            modifier = Modifier
                                                .padding(horizontal = 28.dp, vertical = 1.5.dp)
                                                .expressiveSeasonEntrance(
                                                    seasonKey = selectedSeason,
                                                    switchCount = seasonSwitchCount,
                                                    index = index,
                                                    direction = seasonDirection,
                                                ),
                                        )
                                    }
                                }
                            }

                            if (hasInlineEpisodes) {
                                PlatformVerticalScrollbar(
                                    state = listState,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxHeight()
                                        .padding(top = 64.dp, bottom = 16.dp, end = 6.dp),
                                )
                            }

                            // floating circular close button inside top-right corner
                            ExpressiveTonalIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Close",
                                onClick = onDismiss,
                                size = 40.dp,
                                iconSize = 20.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 16.dp, end = 16.dp)
                                    .zIndex(2f),
                            )
                        }
                    } else {
                        // ---------- TV Right-Anchored Slide-In Panel (M3 Expressive themed) ----------
                        Column(Modifier.fillMaxSize().padding(32.dp)) {
                            val artworkHeight = when {
                                showBannerLogo && isShow -> 160.dp
                                showBannerLogo -> 196.dp
                                isShow -> 120.dp
                                else -> 160.dp
                            }
                            if (artwork == null) {
                                ArtworkFallback(
                                    title = shown.title,
                                    isFocused = false,
                                    modifier = Modifier.fillMaxWidth().height(artworkHeight).clip(RoundedCornerShape(16.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(artworkHeight).clip(RoundedCornerShape(16.dp))
                                ) {
                                    AsyncImage(
                                        model = artwork,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (showBannerLogo) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colorStops = arrayOf(
                                                            0.0f to Color.Transparent,
                                                            0.38f to Color.Black.copy(alpha = 0.25f),
                                                            1.0f to Color.Black.copy(alpha = 0.84f)
                                                        )
                                                    )
                                                )
                                        )
                                        TitleLogo(
                                            logoPathOrUrl = shown.logo,
                                            title = shown.title,
                                            maxHeight = 68.dp,
                                            maxWidth = 320.dp,
                                            alignment = Alignment.BottomStart,
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(16.dp),
                                            fallback = {
                                                Text(
                                                    shown.title,
                                                    style = MaterialTheme.typography.headlineLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(top = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!showBannerLogo) {
                                    Text(
                                        shown.episodeTitle ?: shown.title,
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontFamily = ApertureBrandFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(subheading(shown), style = MaterialTheme.typography.bodyLarge, color = ApertureTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                if (shown.genres.isNotEmpty()) {
                                    Text(shown.genres.take(4).joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = ApertureTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                Text(
                                    (if (isShow) state.episode?.overview else null) ?: shown.overview ?: "No synopsis available.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ApertureTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                    maxLines = if (isShow) 3 else 5,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(12.dp))

                            if (isShow && state.episodes.isNotEmpty()) {
                                val episode = state.episode
                                val epCardShape = RoundedCornerShape(18.dp)
                                Surface(
                                    onClick = {
                                        returnToEpisodeButton = true
                                        showEpisodes = true
                                    },
                                    shape = ClickableSurfaceDefaults.shape(epCardShape),
                                    colors = ClickableSurfaceDefaults.colors(
                                        containerColor = ApertureTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = ApertureTheme.colorScheme.onSurface,
                                        focusedContainerColor = ApertureTheme.colorScheme.primary,
                                        focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                                        pressedContainerColor = lerp(ApertureTheme.colorScheme.primary, Color.Black, 0.08f),
                                        pressedContentColor = ApertureTheme.colorScheme.onPrimary,
                                    ),
                                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f, pressedScale = 0.98f),
                                    border = ClickableSurfaceDefaults.border(
                                        border = Border.None,
                                        focusedBorder = Border.None,
                                        pressedBorder = Border.None,
                                    ),
                                    modifier = Modifier.fillMaxWidth().focusRequester(episodeButton)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(episode?.episodeLabel ?: "Choose episode", style = MaterialTheme.typography.labelMedium)
                                            Text(
                                                episode?.episodeTitle ?: "Choose episode",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = ApertureBrandFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (episode?.played == true) Icon(Icons.Rounded.Check, contentDescription = "Watched", modifier = Modifier.size(18.dp))
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Choose episode")
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                            }

                            message?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.height(8.dp))
                            }
                            Row(
                                modifier = Modifier.heightIn(min = 52.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isDiscover) {
                                    ExpressiveFilledButton(onClick = viewModel::toggleFavorite, modifier = Modifier.focusRequester(firstAction)) {
                                        Icon(if (shown.isFavorite) Icons.Rounded.DownloadDone else Icons.Rounded.Download, null, Modifier.size(20.dp))
                                        Text(if (shown.isFavorite) "Requested" else "Download")
                                    }
                                    if (shown.isFavorite) {
                                        Text(
                                            "Select again to cancel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ApertureTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    ExpressiveTonalIconButton(
                                        icon = Icons.Rounded.Info,
                                        contentDescription = "Info",
                                        onClick = viewModel::loadInfo,
                                    )
                                    return@Row
                                }
                                ExpressiveConnectedActionGroup(
                                    onPrimaryClick = { playable?.let { onPlay(it.key as me.xdan.aperture.domain.model.MediaKey.Jellyfin, false) } },
                                    primaryEnabled = playable != null,
                                    primaryModifier = Modifier.focusRequester(firstAction),
                                    primaryContent = {
                                        Icon(if (playable?.played == true && !inProgress) Icons.Rounded.Replay else Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                                        Text(
                                            when {
                                                inProgress -> "Continue"
                                                playable?.played == true -> "Rewatch"
                                                else -> "Play"
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = ApertureBrandFontFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                        )
                                    },
                                    secondaryIcon = if (inProgress) Icons.Rounded.Replay else null,
                                    secondaryContentDescription = "Play from the beginning",
                                    onSecondaryClick = if (inProgress) {
                                        { playable?.let { onPlay(it.key as me.xdan.aperture.domain.model.MediaKey.Jellyfin, true) } }
                                    } else null,
                                )
                                val watchedLabel = when {
                                    isShow && target.played -> "Mark episode unwatched"
                                    isShow -> "Mark episode watched"
                                    target.played -> "Mark unwatched"
                                    else -> "Mark watched"
                                }
                                ExpressiveConnectedIconGroup(
                                    actions = listOf(
                                        ExpressiveIconAction(
                                            icon = if (shown.isFavorite) Icons.AutoMirrored.Rounded.PlaylistAddCheck else Icons.AutoMirrored.Rounded.PlaylistAdd,
                                            contentDescription = if (shown.isFavorite) "Remove from My List" else "Add to My List",
                                            selected = shown.isFavorite,
                                            onClick = viewModel::toggleFavorite,
                                        ),
                                        ExpressiveIconAction(
                                            icon = if (target.played) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = watchedLabel,
                                            selected = target.played,
                                            onClick = viewModel::togglePlayed,
                                        ),
                                        ExpressiveIconAction(
                                            icon = Icons.Rounded.Info,
                                            contentDescription = "Info",
                                            onClick = viewModel::loadInfo,
                                        ),
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        // back on the episode button once the picker closes, rather than the first action
        LaunchedEffect(showEpisodes) {
            if (showEpisodes || !returnToEpisodeButton) return@LaunchedEffect
            returnToEpisodeButton = false
            repeat(30) {
                withFrameNanos { }
                if (runCatching { episodeButton.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        if (showEpisodes) {
            EpisodePicker(
                episodes = state.episodes,
                selected = state.episode,
                onSelect = {
                    viewModel.selectEpisode(it)
                    showEpisodes = false
                },
                onDismiss = { showEpisodes = false }
            )
        }
        info?.let { current ->
            MediaInfoDialog(
                title = target.episodeLabel?.let { "${target.title} · $it" } ?: target.title,
                info = (current as? JellyfinDetailsViewModel.InfoState.Ready)?.info,
                error = "Couldn't load the details from the server.".takeIf { current is JellyfinDetailsViewModel.InfoState.Failed },
                onDismiss = viewModel::dismissInfo
            )
        }
    }
}

private fun subheading(item: CatalogItem): String = listOfNotNull(
    if (item.kind == CatalogItem.Kind.EPISODE) listOfNotNull(item.title, item.episodeLabel).joinToString(" · ") else null,
    item.year?.toString().takeIf { item.kind != CatalogItem.Kind.EPISODE },
    item.runtimeMs?.takeIf { it > 0 && item.kind != CatalogItem.Kind.SHOW }?.let(::runtimeLabel),
    item.officialRating,
    item.rating?.let { "★ %.1f".format(it) },
    "Watched".takeIf { item.played && item.kind != CatalogItem.Kind.SHOW }
).joinToString("  ·  ")

private fun runtimeLabel(ms: Long): String {
    val minutes = ms / 60_000
    return when {
        minutes >= 60 -> "${minutes / 60} hr ${minutes % 60} min"
        minutes == 0L -> "Under 1 min"
        else -> "$minutes min"
    }
}

@Composable
private fun EpisodePicker(
    episodes: List<CatalogItem>,
    selected: CatalogItem?,
    onSelect: (CatalogItem) -> Unit,
    onDismiss: () -> Unit
) {
    val seasons = remember(episodes) { episodes.map { it.seasonNumber ?: 0 }.distinct().sorted() }
    var season by remember(episodes) { mutableStateOf(selected?.seasonNumber ?: seasons.firstOrNull() ?: 0) }
    val entry = remember { FocusRequester() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.width(780.dp).height(650.dp),
            shape = RoundedCornerShape(28.dp),
            colors = SurfaceDefaults.colors(containerColor = ApertureTheme.colorScheme.surfaceContainerLow),
            border = Border.None,
        ) {
            Column(Modifier.padding(28.dp)) {
                Text(
                    "Choose an episode",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = ApertureBrandFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ApertureTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(16.dp))
                if (seasons.size > 1) {
                    ExpressiveConnectedGroup(
                        options = seasons,
                        selectedOption = season,
                        onSelect = { season = it },
                        label = { if (it == 0) "Specials" else "Season $it" },
                        scrollable = true,
                        minHeight = 42.dp,
                    )
                    Spacer(Modifier.height(16.dp))
                }
                val seasonEffects = ApertureTheme.motion.brandEffects<Float>()
                val seasonFastEffects = ApertureTheme.motion.brandFastEffects<Float>()
                val seasonSpatial = ApertureTheme.motion.brandFastSpatial<androidx.compose.ui.unit.IntOffset>()
                AnimatedContent(
                    targetState = season,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (slideInHorizontally(seasonSpatial) { if (forward) it / 8 else -it / 8 } + fadeIn(seasonEffects)) togetherWith
                            (slideOutHorizontally(seasonSpatial) { if (forward) -it / 8 else it / 8 } + fadeOut(seasonFastEffects))
                    },
                    label = "jfEpisodeSeasonContent",
                ) { activeSeason ->
                    val seasonEpisodes = episodes.filter { (it.seasonNumber ?: 0) == activeSeason }
                    val entryIndex = seasonEpisodes.indexOfFirst { it.key == selected?.key }.coerceAtLeast(0)
                    val listState = rememberLazyListState()

                    LaunchedEffect(activeSeason, seasonEpisodes.size) {
                        if (seasonEpisodes.isEmpty()) return@LaunchedEffect
                        listState.scrollToItem(entryIndex)
                        if (activeSeason == season) {
                            repeat(30) {
                                withFrameNanos { }
                                if (runCatching { entry.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
                            }
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        itemsIndexed(seasonEpisodes, key = { _, it -> it.key.stableId }) { index, episode ->
                            val isSelected = episode.key == selected?.key
                            ExpressiveEpisodeListItem(
                                index = index,
                                count = seasonEpisodes.size,
                                selected = isSelected,
                                onClick = { onSelect(episode) },
                                modifier = Modifier
                                    .then(if (activeSeason == season && episode == seasonEpisodes.getOrNull(entryIndex)) Modifier.focusRequester(entry) else Modifier),
                            ) { _, thumbnailScale ->
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    episode.thumb?.let { url ->
                                        Box(
                                            modifier = Modifier
                                                .width(132.dp)
                                                .height(74.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        ) {
                                            AsyncImage(
                                                model = url,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer {
                                                        scaleX = thumbnailScale
                                                        scaleY = thumbnailScale
                                                    }
                                            )
                                        }
                                        Spacer(Modifier.width(14.dp))
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "Episode ${episode.episodeNumber ?: "?"}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = ApertureBrandFontFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = ApertureTheme.colorScheme.primary,
                                        )
                                        Text(
                                            episode.episodeTitle ?: "Episode ${episode.episodeNumber ?: "?"}",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = ApertureBrandFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            episode.overview ?: "No synopsis available.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ApertureTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (episode.played) {
                                        Spacer(Modifier.width(10.dp))
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Watched",
                                            tint = ApertureTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                ExpressiveFilledButton(
                    tonal = true,
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(
                        "Close",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = ApertureBrandFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun InlineJellyfinEpisodeRow(
    episode: CatalogItem,
    isSelected: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val thumbUrl = episode.thumb ?: episode.backdrop
    ExpressiveEpisodeListItem(
        index = index,
        count = count,
        selected = isSelected,
        onClick = onClick,
        modifier = modifier,
    ) { _, thumbnailScale ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .height(76.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ApertureTheme.colorScheme.surfaceContainerHighest)
            ) {
                if (thumbUrl != null) {
                    AsyncImage(
                        model = thumbUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = thumbnailScale
                                scaleY = thumbnailScale
                            }
                    )
                } else {
                    ArtworkFallback(
                        title = episode.episodeTitle ?: episode.title,
                        isFocused = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play episode",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (episode.progress > 0.02f && episode.progress < 0.96f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.Black.copy(alpha = 0.55f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(episode.progress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(ApertureTheme.colorScheme.primary)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                if (isSelected) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.surfaceContainerHighest,
                                CircleShape,
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "E${episode.episodeNumber ?: "?"}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ApertureBrandFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (isSelected) ApertureTheme.colorScheme.onPrimary else ApertureTheme.colorScheme.primary,
                        )
                    }
                    episode.runtimeMs?.takeIf { it > 0 }?.let { ms ->
                        Text(
                            text = runtimeLabel(ms),
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = episode.episodeTitle ?: "Episode ${episode.episodeNumber ?: "?"}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = ApertureBrandFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = ApertureTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                episode.overview?.takeIf { it.isNotBlank() }?.let { overview ->
                    Text(
                        text = overview,
                        style = MaterialTheme.typography.bodySmall,
                        color = ApertureTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (episode.played) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Watched",
                    tint = ApertureTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

