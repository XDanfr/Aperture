package me.xdan.aperture.ui.screen.details

import androidx.compose.ui.zIndex
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.platform.onBackgroundClick
import androidx.compose.material.icons.rounded.Close
import androidx.tv.material3.textInputFocusTracking
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.graphics.graphicsLayer
import me.xdan.aperture.ui.component.expressive.ExpressiveWatermarkShape
import me.xdan.aperture.ui.component.expressive.MorphOriginTracker
import me.xdan.aperture.ui.component.expressive.morphFromOrigin
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed as lazyItemsIndexed
import androidx.compose.ui.graphics.Brush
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
import me.xdan.aperture.ui.component.expressive.expressiveSeasonEntrance
import me.xdan.aperture.ui.platform.PlatformVerticalScrollbar
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.xdan.aperture.ui.platform.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.*
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.delay
import me.xdan.aperture.data.local.entity.MediaEntity
import me.xdan.aperture.data.remote.api.TmdbApi
import me.xdan.aperture.data.remote.dto.TmdbResult
import me.xdan.aperture.ui.component.ArtworkFallback
import me.xdan.aperture.ui.component.TitleLogo
import me.xdan.aperture.ui.theme.GlassBackground

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MediaDetailsModal(
    mediaId: Long?,
    episodeOnly: Boolean = false,
    isPlaybackActive: Boolean = false,
    viewModel: MediaDetailsViewModel,
    onPlay: (Long, Boolean) -> Unit,
    onClose: () -> Unit,
    restoreFocus: () -> Unit = {}
) {
    val media by viewModel.media.collectAsState()
    val playbackProgress by viewModel.progress.collectAsState()
    val episodes by viewModel.episodes.collectAsState()
    val assetCandidates by viewModel.assetCandidates.collectAsState()
    val isLoadingAssets by viewModel.isLoadingAssets.collectAsState()
    val info by viewModel.info.collectAsState()
    val availability by viewModel.availability.collectAsState()
    val infoOpen by viewModel.infoOpen.collectAsState()
    val playButtonFocusRequester = remember { FocusRequester() }
    val episodeButtonFocusRequester = remember { FocusRequester() }
    var ignoreNextPlayFocus by remember { mutableStateOf(true) }
    var waitForLeftRelease by remember { mutableStateOf(false) }
    var restoreFocusAfterClose by remember { mutableStateOf(false) }
    var displayedMedia by remember { mutableStateOf<MediaEntity?>(null) }
    var panelMediaId by remember { mutableStateOf<Long?>(null) }
    var returningFromPlayback by remember { mutableStateOf(false) }
    var showAssetPicker by remember { mutableStateOf(false) }
    var showEpisodePicker by remember { mutableStateOf(false) }
    var restoreEpisodeButtonAfterPicker by remember { mutableStateOf(false) }
    val isVisible = mediaId != null && displayedMedia != null && !isPlaybackActive
    val hasActiveProgress = playbackProgress?.let { progress ->
        progress.duration > 0 &&
            progress.position >= progress.duration * 0.05 &&
            progress.position < progress.duration * 0.95
    } == true
    val hasBeenCompleted = playbackProgress?.let { progress ->
        progress.isCompleted ||
            (progress.duration > 0 && progress.position >= progress.duration * 0.95)
    } == true
    val closeModal = {
        restoreFocusAfterClose = true
        onClose()
    }

    LaunchedEffect(mediaId, episodeOnly, isPlaybackActive) {
        if (isPlaybackActive) {
            returningFromPlayback = true
            return@LaunchedEffect
        }
        val preservePlayedEpisode = returningFromPlayback
        returningFromPlayback = false
        if (mediaId != null) {
            // reopen on the episode selected in this panel, then refresh progress
            val resumeMediaId = if (panelMediaId == mediaId) displayedMedia?.id ?: mediaId else mediaId
            if (panelMediaId != mediaId) {
                displayedMedia = null
                showEpisodePicker = false
                showAssetPicker = false
            }
            panelMediaId = mediaId
            viewModel.loadMedia(resumeMediaId, preferActiveEpisode = !episodeOnly && !preservePlayedEpisode)
        } else if (displayedMedia != null) {
            delay(320)
            displayedMedia = null
            panelMediaId = null
        }
    }

    LaunchedEffect(media, mediaId) {
        if (mediaId != null && (media?.id == mediaId || (episodes.any { it.id == mediaId } && episodes.any { it.id == media?.id }))) {
            displayedMedia = media
        }
    }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            restoreFocusAfterClose = false
            ignoreNextPlayFocus = true
            waitForLeftRelease = false
            delay(48)
            playButtonFocusRequester.requestFocus()
        }
    }

    LaunchedEffect(isVisible, restoreFocusAfterClose) {
        if (!isVisible && restoreFocusAfterClose) {
            delay(380)
            restoreFocus()
            restoreFocusAfterClose = false
        }
    }

    LaunchedEffect(showEpisodePicker, isVisible) {
        if (!showEpisodePicker && isVisible && restoreEpisodeButtonAfterPicker) {
            delay(100)
            runCatching { episodeButtonFocusRequester.requestFocus() }
            restoreEpisodeButtonAfterPicker = false
        }
    }

    if (!isPlaybackActive && (mediaId != null || displayedMedia != null)) {
        val morphOrigin = remember(panelMediaId) {
            if (usesMouse && panelMediaId != null) MorphOriginTracker.consume() else null
        }
        Dialog(
            onDismissRequest = { if (mediaId != null) closeModal() },
            properties = me.xdan.aperture.ui.platform.edgeToEdgeDialogProperties()
        ) {
            // desktop: a click on the dimmed page beside the panel closes it, like any popup
            Box(modifier = Modifier.fillMaxSize().onBackgroundClick { if (mediaId != null) closeModal() }) {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(animationSpec = ApertureTheme.motion.brandEffects()),
                    exit = fadeOut(animationSpec = ApertureTheme.motion.brandFastEffects()),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.8f))
                    )
                }

                AnimatedVisibility(
                    visible = isVisible,
                    enter = when {
                        morphOrigin != null -> fadeIn(ApertureTheme.motion.brandFastEffects())
                        usesMouse -> fadeIn(ApertureTheme.motion.brandFastEffects()) +
                            scaleIn(initialScale = 0.94f, animationSpec = ApertureTheme.motion.brandFastSpatial())
                        else -> slideInHorizontally(
                            initialOffsetX = { it },
                            animationSpec = ApertureTheme.motion.brandSpatial()
                        ) + fadeIn(ApertureTheme.motion.brandFastEffects())
                    },
                    exit = when {
                        morphOrigin != null -> fadeOut(ApertureTheme.motion.brandFastEffects())
                        usesMouse -> fadeOut(ApertureTheme.motion.brandFastEffects()) +
                            scaleOut(targetScale = 0.95f, animationSpec = ApertureTheme.motion.brandFastSpatial())
                        else -> slideOutHorizontally(
                            targetOffsetX = { it },
                            animationSpec = ApertureTheme.motion.brandFastSpatial()
                        ) + fadeOut(ApertureTheme.motion.brandFastEffects())
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        displayedMedia?.let { m ->
                            val showEpisodeSelector = episodes.isNotEmpty() && !episodeOnly
                            val artworkPath = if (episodeOnly && !m.stillPath.isNullOrBlank()) {
                                m.stillPath
                            } else {
                                m.backdropPath
                            }
                            val heading = if (episodeOnly) {
                                m.episodeTitle ?: "Episode ${m.episodeNumber ?: "?"}"
                            } else {
                                m.title
                            }
                            val subheading = if (episodeOnly) {
                                buildString {
                                    append(m.title)
                                    m.seasonNumber?.let { append(" · Season $it") }
                                    m.episodeNumber?.let { append(" Episode $it") }
                                }
                            } else {
                                m.year?.toString().orEmpty()
                            }
                            val showBannerLogo = !episodeOnly && !artworkPath.isNullOrBlank() && !m.logoPath.isNullOrBlank()
                            val artworkHeight = when {
                                showBannerLogo && showEpisodeSelector -> 160.dp
                                showBannerLogo -> 196.dp
                                showEpisodeSelector -> 120.dp
                                else -> 160.dp
                            }
                            val panelShape = if (usesMouse) {
                                RoundedCornerShape(28.dp)
                            } else {
                                RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
                            }
                            val progressFraction = playbackProgress?.let { p ->
                                if (p.duration > 0L) (p.position.toFloat() / p.duration.toFloat()).coerceIn(0f, 1f) else 0f
                            } ?: 0f
                            val hasInlineEpisodes = usesMouse && showEpisodeSelector
                            Surface(
                                modifier = if (usesMouse) {
                                    Modifier
                                        .align(Alignment.Center)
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
                                        .morphFromOrigin(morphOrigin, visible = isVisible)
                                        .focusProperties { canFocus = true }
                                } else {
                                    Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxHeight()
                                        .width(520.dp)
                                        .focusProperties { canFocus = true }
                                },
                                colors = SurfaceDefaults.colors(containerColor = ApertureTheme.colorScheme.surfaceContainerLow),
                                shape = panelShape,
                                border = Border.None
                            ) {
                                if (usesMouse) {
                                    val listState = rememberLazyListState()
                                    val seasons = remember(episodes) {
                                        episodes.map { it.seasonNumber ?: 0 }.distinct().sorted()
                                    }
                                    var selectedSeason by remember(m.id, seasons) {
                                        mutableStateOf(m.seasonNumber ?: seasons.firstOrNull() ?: 0)
                                    }
                                    var seasonSwitchCount by remember(m.id) { mutableIntStateOf(0) }
                                    var seasonDirection by remember(m.id) { mutableIntStateOf(1) }
                                    val seasonEpisodes = remember(episodes, selectedSeason) {
                                        episodes.filter { (it.seasonNumber ?: 0) == selectedSeason }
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
                                            item(key = "hero") {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(280.dp)
                                                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                                                ) {
                                                    if (artworkPath.isNullOrBlank()) {
                                                        ArtworkFallback(
                                                            title = heading,
                                                            isFocused = false,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    } else {
                                                        AsyncImage(
                                                            model = ImageRequest.Builder(LocalPlatformContext.current)
                                                                .data(TmdbApi.IMAGE_BASE_URL + "w780" + artworkPath)
                                                                .crossfade(false)
                                                                .build(),
                                                            contentDescription = null,
                                                            modifier = Modifier.fillMaxSize(),
                                                            contentScale = ContentScale.Crop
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
                                                            logoPathOrUrl = m.logoPath,
                                                            title = heading,
                                                            maxHeight = 76.dp,
                                                            maxWidth = 360.dp,
                                                            alignment = Alignment.BottomStart,
                                                            modifier = Modifier
                                                                .align(Alignment.BottomStart)
                                                                .padding(horizontal = 28.dp, vertical = 18.dp),
                                                            fallback = {
                                                                Text(
                                                                    text = heading,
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
                                                            text = heading,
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
                                            item(key = "meta_actions") {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 28.dp),
                                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                                ) {
                                                    if (subheading.isNotBlank() || availability != null) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        ) {
                                                            if (subheading.isNotBlank()) {
                                                                Text(
                                                                    text = subheading,
                                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                                    color = ApertureTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                            availability?.let {
                                                                androidx.compose.material3.Surface(
                                                                    shape = CircleShape,
                                                                    color = ApertureTheme.colorScheme.primaryContainer,
                                                                    contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                                                                ) {
                                                                    Text(
                                                                        text = it,
                                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    if (hasActiveProgress && progressFraction > 0f) {
                                                        LinearWavyProgressIndicator(
                                                            progress = { progressFraction },
                                                            waveSpeed = 0.dp,
                                                            color = ApertureTheme.colorScheme.primary,
                                                            trackColor = ApertureTheme.colorScheme.surfaceContainerHighest,
                                                            modifier = Modifier.fillMaxWidth(),
                                                        )
                                                    }
                                                    if (m.missingSince != null) {
                                                        Text(
                                                            "This file is missing. If it was moved or renamed, Aperture finds it again on the next scan.",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = ApertureTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        if (m.missingSince != null) {
                                                            ExpressiveFilledButton(
                                                                onClick = {
                                                                    viewModel.removeMissing(m.id)
                                                                    closeModal()
                                                                },
                                                                modifier = Modifier.focusRequester(playButtonFocusRequester),
                                                            ) {
                                                                Icon(Icons.Rounded.Delete, null, Modifier.size(20.dp))
                                                                Text("Remove from library")
                                                            }
                                                        } else {
                                                            ExpressiveConnectedActionGroup(
                                                                onPrimaryClick = { onPlay(m.id, false) },
                                                                primaryModifier = Modifier.focusRequester(playButtonFocusRequester),
                                                                primaryContent = {
                                                                    Icon(
                                                                        if (hasBeenCompleted && !hasActiveProgress) Icons.Rounded.Replay else Icons.Rounded.PlayArrow,
                                                                        null,
                                                                        Modifier.size(20.dp),
                                                                    )
                                                                    Text(
                                                                        text = when {
                                                                            hasActiveProgress -> "Continue"
                                                                            hasBeenCompleted -> "Rewatch"
                                                                            else -> "Play"
                                                                        },
                                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                                            fontFamily = ApertureBrandFontFamily,
                                                                            fontWeight = FontWeight.Bold,
                                                                        ),
                                                                    )
                                                                },
                                                                secondaryIcon = if (hasActiveProgress) Icons.Rounded.Replay else null,
                                                                secondaryContentDescription = "Restart",
                                                                onSecondaryClick = if (hasActiveProgress) {
                                                                    { onPlay(m.id, true) }
                                                                } else null,
                                                            )
                                                            val watched = hasBeenCompleted
                                                            ExpressiveConnectedIconGroup(
                                                                actions = listOf(
                                                                    ExpressiveIconAction(
                                                                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                                                        contentDescription = if (m.isFavorite) "Remove from My List" else "Add to My List",
                                                                        selected = m.isFavorite,
                                                                        onClick = { viewModel.toggleFavorite(m.id) },
                                                                    ),
                                                                    ExpressiveIconAction(
                                                                        icon = if (watched) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                                        contentDescription = when {
                                                                            m.type == "EPISODE" && watched -> "Mark episode unwatched"
                                                                            m.type == "EPISODE" -> "Mark episode watched"
                                                                            watched -> "Mark unwatched"
                                                                            else -> "Mark watched"
                                                                        },
                                                                        selected = watched,
                                                                        onClick = { viewModel.toggleWatched(m.id) },
                                                                    ),
                                                                    ExpressiveIconAction(
                                                                        icon = Icons.Rounded.ImageSearch,
                                                                        contentDescription = "Select artwork",
                                                                        onClick = {
                                                                            showAssetPicker = true
                                                                            viewModel.findAssetCandidates()
                                                                        },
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
                                                    Text(
                                                        text = m.overview ?: m.episodeOverview ?: "No synopsis available.",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = ApertureTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                                    )
                                                }
                                            }
                                            if (hasInlineEpisodes) {
                                                item(key = "local_episodes_header") {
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
                                                lazyItemsIndexed(seasonEpisodes, key = { _, it -> "local_ep:$selectedSeason:${it.id}" }) { index, ep ->
                                                    val isSelected = ep.id == m.id
                                                    ExpressiveEpisodeListItem(
                                                        index = index,
                                                        count = seasonEpisodes.size,
                                                        selected = isSelected,
                                                        onClick = {
                                                            viewModel.selectEpisode(ep.id)
                                                            onPlay(ep.id, false)
                                                        },
                                                        modifier = Modifier
                                                            .padding(horizontal = 28.dp, vertical = 1.5.dp)
                                                            .expressiveSeasonEntrance(
                                                                seasonKey = selectedSeason,
                                                                switchCount = seasonSwitchCount,
                                                                index = index,
                                                                direction = seasonDirection,
                                                            ),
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
                                                                val still = ep.stillPath ?: ep.backdropPath
                                                                if (!still.isNullOrBlank()) {
                                                                    AsyncImage(
                                                                        model = TmdbApi.IMAGE_BASE_URL + "w300" + still,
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
                                                                        title = ep.episodeTitle ?: ep.title,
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
                                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play episode", tint = Color.White, modifier = Modifier.size(18.dp))
                                                                }
                                                            }
                                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .background(
                                                                            if (isSelected) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.surfaceContainerHighest,
                                                                            CircleShape,
                                                                        )
                                                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                                                ) {
                                                                    Text(
                                                                        text = "E${ep.episodeNumber ?: "?"}",
                                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                                            fontFamily = ApertureBrandFontFamily,
                                                                            fontWeight = FontWeight.Bold,
                                                                        ),
                                                                        color = if (isSelected) ApertureTheme.colorScheme.onPrimary else ApertureTheme.colorScheme.primary,
                                                                    )
                                                                }
                                                                Text(
                                                                    text = ep.episodeTitle ?: "Episode ${ep.episodeNumber ?: "?"}",
                                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                                        fontFamily = ApertureBrandFontFamily,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                    ),
                                                                    color = ApertureTheme.colorScheme.onSurface,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                                ep.episodeOverview?.takeIf { it.isNotBlank() }?.let { overview ->
                                                                    Text(
                                                                        text = overview,
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        color = ApertureTheme.colorScheme.onSurfaceVariant,
                                                                        maxLines = 2,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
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
                                        ExpressiveTonalIconButton(
                                            icon = Icons.Rounded.Close,
                                            contentDescription = "Close",
                                            onClick = { if (mediaId != null) closeModal() },
                                            size = 40.dp,
                                            iconSize = 20.dp,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 16.dp, end = 16.dp)
                                                .zIndex(2f),
                                        )
                                    }
                                } else {
                                Box(Modifier.fillMaxSize()) {
                                    ExpressiveWatermarkShape(
                                        shape = MaterialShapes.SoftBurst.toShape(),
                                        tint = ApertureTheme.colorScheme.primary.copy(alpha = 0.06f),
                                        size = 200.dp,
                                        rotationDegrees = 18f,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .graphicsLayer { translationX = 56f; translationY = 56f }
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(if (usesMouse) 24.dp else 32.dp)
                                    ) {
                                        val heroShape = RoundedCornerShape(20.dp)
                                        if (artworkPath.isNullOrBlank()) {
                                            ArtworkFallback(
                                                title = heading,
                                                isFocused = false,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(if (usesMouse) 268.dp else artworkHeight)
                                                    .clip(heroShape)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(if (usesMouse) 268.dp else artworkHeight)
                                                    .clip(heroShape)
                                            ) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(LocalPlatformContext.current)
                                                        .data(TmdbApi.IMAGE_BASE_URL + "w780" + artworkPath)
                                                        .crossfade(false)
                                                        .build(),
                                                    contentDescription = null,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                                if (showBannerLogo) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(
                                                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                                                    colorStops = arrayOf(
                                                                        0.0f to Color.Transparent,
                                                                        0.38f to Color.Black.copy(alpha = 0.25f),
                                                                        1.0f to Color.Black.copy(alpha = 0.84f)
                                                                    )
                                                                )
                                                            )
                                                    )
                                                    TitleLogo(
                                                        logoPathOrUrl = m.logoPath,
                                                        title = heading,
                                                        maxHeight = 72.dp,
                                                        maxWidth = 340.dp,
                                                        alignment = Alignment.BottomStart,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(16.dp),
                                                        fallback = {
                                                            Text(
                                                                text = heading,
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
                                                }
                                            }
                                        }

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .padding(top = 16.dp)
                                                .then(if (usesMouse) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            if (!showBannerLogo) {
                                                Text(
                                                    text = heading,
                                                    style = MaterialTheme.typography.headlineLarge.copy(
                                                        fontFamily = ApertureBrandFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                )
                                            }
                                            if (subheading.isNotBlank() || availability != null) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    if (subheading.isNotBlank()) {
                                                        Text(
                                                            text = subheading,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = ApertureTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    availability?.let {
                                                        androidx.compose.material3.Surface(
                                                            shape = CircleShape,
                                                            color = ApertureTheme.colorScheme.primaryContainer,
                                                            contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                                                        ) {
                                                            Text(
                                                                text = it,
                                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (hasActiveProgress && progressFraction > 0f) {
                                                LinearWavyProgressIndicator(
                                                    progress = { progressFraction },
                                                    waveSpeed = 0.dp,
                                                    color = ApertureTheme.colorScheme.primary,
                                                    trackColor = ApertureTheme.colorScheme.surfaceContainerHighest,
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                )
                                            }
                                            Text(
                                                text = m.episodeOverview ?: m.overview ?: "No synopsis available.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = ApertureTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                                maxLines = if (usesMouse) Int.MAX_VALUE else if (showEpisodeSelector) 2 else 4,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                    if (showEpisodeSelector) {
                                        val epCardShape = RoundedCornerShape(18.dp)
                                        Surface(
                                            onClick = {
                                                restoreEpisodeButtonAfterPicker = true
                                                showEpisodePicker = true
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
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(episodeButtonFocusRequester)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        buildString {
                                                            m.seasonNumber?.let { append("Season $it") }
                                                            if (isNotEmpty() && m.episodeNumber != null) append(" · ")
                                                            m.episodeNumber?.let { append("Episode $it") }
                                                        }.ifBlank { "Choose episode" },
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                    Text(
                                                        m.episodeTitle ?: "Choose episode",
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontFamily = ApertureBrandFontFamily,
                                                            fontWeight = FontWeight.SemiBold,
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Choose episode")
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                    }

                                    if (m.missingSince != null) {
                                        Text(
                                            "This file is missing. If it was moved or renamed, Aperture finds it again on the next scan.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ApertureTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(10.dp))
                                    }
                                    Row(
                                        modifier = Modifier.heightIn(min = 52.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // A missing file can't play: its one action is removing it
                                        if (m.missingSince != null) {
                                            ExpressiveFilledButton(
                                                onClick = {
                                                    viewModel.removeMissing(m.id)
                                                    closeModal()
                                                },
                                                modifier = Modifier.focusRequester(playButtonFocusRequester)
                                            ) {
                                                Icon(Icons.Rounded.Delete, null, Modifier.size(20.dp))
                                                Text("Remove from library")
                                            }
                                            return@Row
                                        }
                                        ExpressiveConnectedActionGroup(
                                            onPrimaryClick = { onPlay(m.id, false) },
                                            primaryModifier = Modifier
                                                .focusRequester(playButtonFocusRequester)
                                                .focusProperties {
                                                    if (showEpisodeSelector) up = episodeButtonFocusRequester
                                                }
                                                .onFocusChanged { focusState ->
                                                    if (focusState.isFocused) {
                                                        if (ignoreNextPlayFocus) {
                                                            ignoreNextPlayFocus = false
                                                        } else {
                                                            waitForLeftRelease = true
                                                        }
                                                    }
                                                }
                                                .onKeyEvent { keyEvent ->
                                                    if (showEpisodeSelector && keyEvent.key == Key.DirectionUp) {
                                                        if (keyEvent.type == KeyEventType.KeyDown) {
                                                            episodeButtonFocusRequester.requestFocus()
                                                        }
                                                        true
                                                    } else if (keyEvent.key != Key.DirectionLeft) {
                                                        false
                                                    } else if (waitForLeftRelease) {
                                                        if (keyEvent.type == KeyEventType.KeyUp) waitForLeftRelease = false
                                                        true
                                                    } else when (keyEvent.type) {
                                                        KeyEventType.KeyDown -> true
                                                        KeyEventType.KeyUp -> {
                                                            closeModal()
                                                            true
                                                        }
                                                        else -> false
                                                    }
                                                },
                                            primaryContent = {
                                                Icon(
                                                    if (hasBeenCompleted && !hasActiveProgress) Icons.Rounded.Replay else Icons.Rounded.PlayArrow,
                                                    null,
                                                    Modifier.size(20.dp),
                                                )
                                                Text(
                                                    when {
                                                        hasActiveProgress -> "Continue"
                                                        hasBeenCompleted -> "Rewatch"
                                                        else -> "Play"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = ApertureBrandFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                )
                                            },
                                            secondaryIcon = if (hasActiveProgress) Icons.Rounded.Replay else null,
                                            secondaryContentDescription = "Restart",
                                            onSecondaryClick = if (hasActiveProgress) {
                                                { onPlay(m.id, true) }
                                            } else null,
                                        )
                                        // watched, as on a Jellyfin title's panel
                                        val watched = hasBeenCompleted
                                        ExpressiveConnectedIconGroup(
                                            actions = listOf(
                                                ExpressiveIconAction(
                                                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                                    contentDescription = if (m.isFavorite) "Remove from My List" else "Add to My List",
                                                    selected = m.isFavorite,
                                                    onClick = { viewModel.toggleFavorite(m.id) },
                                                ),
                                                ExpressiveIconAction(
                                                    icon = if (watched) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = when {
                                                        m.type == "EPISODE" && watched -> "Mark episode unwatched"
                                                        m.type == "EPISODE" -> "Mark episode watched"
                                                        watched -> "Mark unwatched"
                                                        else -> "Mark watched"
                                                    },
                                                    selected = watched,
                                                    onClick = { viewModel.toggleWatched(m.id) },
                                                ),
                                                ExpressiveIconAction(
                                                    icon = Icons.Rounded.ImageSearch,
                                                    contentDescription = "Select artwork",
                                                    onClick = {
                                                        showAssetPicker = true
                                                        viewModel.findAssetCandidates()
                                                    },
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
                    }
                }

                if (showAssetPicker) {
                    AssetPickerDialog(
                        candidates = assetCandidates,
                        loading = isLoadingAssets,
                        onSelect = {
                            viewModel.selectAssetCandidate(it)
                            showAssetPicker = false
                        },
                        onQueryChange = viewModel::findAssetCandidates,
                        onDismiss = { showAssetPicker = false }
                    )
                }
                if (infoOpen) {
                    displayedMedia?.let { m ->
                        me.xdan.aperture.ui.component.MediaInfoDialog(
                            title = if (m.type == "EPISODE") listOfNotNull(m.title, m.episodeTitle).joinToString(" · ") else m.title,
                            info = info,
                            onDismiss = viewModel::dismissInfo
                        )
                    }
                }
                if (showEpisodePicker && displayedMedia != null) {
                    EpisodePickerDialog(
                        episodes = episodes,
                        selectedEpisodeId = displayedMedia!!.id,
                        onSelectEpisode = { episodeId ->
                            viewModel.selectEpisode(episodeId)
                            showEpisodePicker = false
                        },
                        onDismiss = { showEpisodePicker = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodePickerDialog(
    episodes: List<MediaEntity>,
    selectedEpisodeId: Long,
    onSelectEpisode: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val seasons = remember(episodes) {
        episodes.mapNotNull { it.seasonNumber }.distinct().sorted()
    }
    val selectedEpisode = episodes.firstOrNull { it.id == selectedEpisodeId }
    var selectedSeason by remember(episodes) {
        mutableStateOf(selectedEpisode?.seasonNumber ?: seasons.firstOrNull() ?: 0)
    }
    LaunchedEffect(selectedEpisode?.seasonNumber) {
        selectedEpisode?.seasonNumber?.let { selectedSeason = it }
    }

    val episodeFocusRequester = remember { FocusRequester() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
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
                        selectedOption = selectedSeason,
                        onSelect = { selectedSeason = it },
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
                    targetState = selectedSeason,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (slideInHorizontally(seasonSpatial) { if (forward) it / 8 else -it / 8 } + fadeIn(seasonEffects)) togetherWith
                            (slideOutHorizontally(seasonSpatial) { if (forward) -it / 8 else it / 8 } + fadeOut(seasonFastEffects))
                    },
                    label = "localEpisodeSeasonContent",
                ) { activeSeason ->
                    val seasonEpisodes = episodes.filter { (it.seasonNumber ?: 0) == activeSeason }
                    val selectedIndex = seasonEpisodes.indexOfFirst { it.id == selectedEpisodeId }.coerceAtLeast(0)
                    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

                    LaunchedEffect(activeSeason, seasonEpisodes.map { it.id }) {
                        if (seasonEpisodes.isNotEmpty()) {
                            listState.scrollToItem(selectedIndex)
                            if (activeSeason == selectedSeason) {
                                delay(80)
                                runCatching { episodeFocusRequester.requestFocus() }
                            }
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        lazyItemsIndexed(seasonEpisodes, key = { _, it -> it.id }) { index, episode ->
                            val isEntryEpisode = activeSeason == selectedSeason && episode.id == seasonEpisodes.getOrNull(selectedIndex)?.id
                            val isSelected = episode.id == selectedEpisodeId
                            ExpressiveEpisodeListItem(
                                index = index,
                                count = seasonEpisodes.size,
                                selected = isSelected,
                                onClick = { onSelectEpisode(episode.id) },
                                modifier = Modifier
                                    .then(if (isEntryEpisode) Modifier.focusRequester(episodeFocusRequester) else Modifier),
                            ) { _, thumbnailScale ->
                                Row(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!episode.stillPath.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .width(132.dp)
                                                .height(74.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        ) {
                                            AsyncImage(
                                                model = TmdbApi.IMAGE_BASE_URL + "w300" + episode.stillPath,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer {
                                                        scaleX = thumbnailScale
                                                        scaleY = thumbnailScale
                                                    },
                                                contentScale = ContentScale.Crop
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
                                            episode.episodeTitle
                                                ?: episode.filePath.substringAfterLast('/').substringBeforeLast('.'),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = ApertureBrandFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            episode.episodeOverview ?: "No synopsis available.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ApertureTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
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

@Composable
private fun AssetPickerDialog(
    candidates: List<TmdbResult>,
    loading: Boolean,
    onSelect: (TmdbResult) -> Unit,
    onQueryChange: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    LaunchedEffect(query) {
        if (query.isBlank()) return@LaunchedEffect
        delay(400)
        onQueryChange(query)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            shape = RoundedCornerShape(28.dp),
            colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(28.dp)) {
                Text("Choose artwork and metadata", style = MaterialTheme.typography.headlineMedium)
                Text("Correct the title, then select the matching TMDB result.")
                Spacer(Modifier.height(12.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().textInputFocusTracking(),
                    singleLine = true,
                    label = { androidx.compose.material3.Text("Search title") },
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Spacer(Modifier.height(20.dp))
                when {
                    loading -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.LoadingIndicator(
                            color = me.xdan.aperture.ui.theme.ApertureTheme.colorScheme.primary,
                            modifier = Modifier.size(72.dp),
                        )
                    }
                    candidates.isEmpty() -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No matching artwork found.")
                    }
                    else -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(120.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        gridItems(candidates, key = { it.id }) { candidate ->
                            Surface(
                                onClick = { onSelect(candidate) },
                                modifier = Modifier.aspectRatio(2f / 3f),
                                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                                scale = ClickableSurfaceDefaults.scale(
                                    focusedScale = 1.04f,
                                    pressedScale = 0.98f
                                ),
                                border = ClickableSurfaceDefaults.border(
                                    focusedBorder = Border(
                                        border = androidx.compose.foundation.BorderStroke(3.dp, Color.White),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                )
                            ) {
                                Box(Modifier.fillMaxSize()) {
                                    if (candidate.posterPath.isNullOrBlank()) {
                                        ArtworkFallback(
                                            title = candidate.title ?: candidate.name ?: "Unknown",
                                            isFocused = false,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        AsyncImage(
                                            model = TmdbApi.IMAGE_BASE_URL + "w342" + candidate.posterPath,
                                            contentDescription = candidate.title ?: candidate.name,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Text(
                                        candidate.title ?: candidate.name ?: "Unknown",
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.78f))
                                            .padding(8.dp),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Cancel")
                }
            }
        }
    }
}
@Composable
private fun DetailsCloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(40.dp),
        colors = IconButtonDefaults.colors(
            containerColor = Color.Black.copy(alpha = 0.55f),
            contentColor = Color.White,
            focusedContainerColor = MaterialTheme.colorScheme.primary,
            focusedContentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(22.dp))
    }
}
