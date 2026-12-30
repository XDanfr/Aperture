package me.xdan.aperture.ui.screen.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.*
import me.xdan.aperture.data.subtitles.OpenSubtitlesSessionState
import me.xdan.aperture.ui.component.expressive.ExpressiveConnectedGroup
import me.xdan.aperture.ui.component.expressive.ExpressiveShapeMedallion
import me.xdan.aperture.ui.component.expressive.ExpressiveWatermarkShape
import me.xdan.aperture.ui.component.expressive.apertureExpressiveShape
import me.xdan.aperture.ui.component.expressive.bentoGroupShape
import me.xdan.aperture.ui.platform.BackHandler
import me.xdan.aperture.ui.platform.Dialog
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.screen.settings.SubtitleAppearanceDialog
import me.xdan.aperture.ui.screen.settings.SettingsViewModel
import me.xdan.aperture.ui.screen.settings.SubtitleAppearanceSettings
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme
import java.util.Locale

private enum class QuickMenuSubtitleSubPage {
    MAIN,
    SYNC,
    OPENSUBTITLES
}

private enum class QuickMenuSubtitleFocusTarget {
    SYNC,
    CUSTOMISE,
    OPENSUBTITLES
}

private enum class DesktopQuickTab(val label: String, val icon: ImageVector) {
    SUBTITLES("Subtitles", Icons.Rounded.Subtitles),
    AUDIO("Audio", Icons.Rounded.Audiotrack),
    PLAYBACK("Playback", Icons.Rounded.Tune),
    VIDEO("Video", Icons.Rounded.AspectRatio),
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QuickMenuPages(
    player: PlayerEngine,
    settingsViewModel: SettingsViewModel,
    focusRequester: FocusRequester,
    subtitleDelayMs: Long,
    onSubtitleDelayDecrease: () -> Unit,
    onSubtitleDelayIncrease: () -> Unit,
    onSubtitleDelayReset: () -> Unit,
    videoZoomSettings: VideoZoomSettings,
    onVideoZoomModeSelected: (VideoZoomMode) -> Unit,
    onOpenManualZoom: () -> Unit,
    isManualZoomVisible: Boolean = false,
    onClose: () -> Unit,
    onLeavePlayerToOpenSubtitles: () -> Unit = {}
) {
    val playerViewModel: PlayerViewModel = org.koin.compose.viewmodel.koinViewModel()
    val onlineSubtitleState by playerViewModel.onlineSubtitles.collectAsState()
    val openSubtitlesSession by playerViewModel.openSubtitlesSession.collectAsState()
    val subtitleAppearance by settingsViewModel.subtitleAppearance.collectAsState()

    var desktopActiveTab by remember { mutableStateOf(DesktopQuickTab.SUBTITLES) }
    var page by remember { mutableStateOf<QuickMenuPage>(QuickMenuPage.Categories) }
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    var restoreManualFocus by remember { mutableStateOf(false) }

    LaunchedEffect(isManualZoomVisible) {
        if (isManualZoomVisible) {
            restoreManualFocus = true
        }
    }

    if (usesMouse) {
        if (!isManualZoomVisible) {
            DesktopQuickMenuSheet(
                activeTab = desktopActiveTab,
                onTabSelected = { desktopActiveTab = it },
                player = player,
                subtitleDelayMs = subtitleDelayMs,
                onSubtitleDelayDecrease = onSubtitleDelayDecrease,
                onSubtitleDelayIncrease = onSubtitleDelayIncrease,
                onSubtitleDelayReset = onSubtitleDelayReset,
                videoZoomSettings = videoZoomSettings,
                onVideoZoomModeSelected = onVideoZoomModeSelected,
                onOpenManualZoom = onOpenManualZoom,
                onlineSubtitleState = onlineSubtitleState,
                openSubtitlesSession = openSubtitlesSession,
                subtitleAppearance = subtitleAppearance,
                onSaveSubtitleAppearance = settingsViewModel::setSubtitleAppearance,
                onSearchOnline = playerViewModel::searchOpenSubtitles,
                onDownloadOnline = playerViewModel::downloadOpenSubtitle,
                onLeavePlayerToOpenSubtitles = onLeavePlayerToOpenSubtitles,
                onClose = onClose,
            )
        }
        return
    }

    val pageFocusRequester = remember { FocusRequester() }
    val manualFocusRequester = remember { FocusRequester() }
    val categoryFocusRequesters = remember {
        listOf(focusRequester) + List(quickMenuCategories.size - 1) { FocusRequester() }
    }

    BackHandler(enabled = !isManualZoomVisible) {
        if (page == QuickMenuPage.Categories) onClose()
        else page = QuickMenuPage.Categories
    }

    LaunchedEffect(page, selectedCategoryIndex, isManualZoomVisible) {
        if (isManualZoomVisible) return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        if (page == QuickMenuPage.Categories) {
            categoryFocusRequesters[selectedCategoryIndex].requestFocus()
        } else if (page == QuickMenuPage.Video && restoreManualFocus) {
            restoreManualFocus = false
            manualFocusRequester.requestFocus()
        } else {
            pageFocusRequester.requestFocus()
        }
    }

    if (isManualZoomVisible) return

    val sheetShape = RoundedCornerShape(32.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.62f)
            .padding(horizontal = 32.dp, vertical = 20.dp),
        shape = sheetShape,
        colors = SurfaceDefaults.colors(
            containerColor = ApertureTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.97f)
        ),
        border = Border(
            border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.30f)),
            shape = sheetShape,
        )
    ) {
        Box(Modifier.fillMaxSize()) {
            ExpressiveWatermarkShape(
                shape = MaterialShapes.SoftBurst.toShape(),
                tint = ApertureTheme.colorScheme.primary.copy(alpha = 0.06f),
                size = 200.dp,
                rotationDegrees = 18f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer { translationX = 50f; translationY = -50f }
            )
            AnimatedContent(
                targetState = page,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    ContentTransform(
                        targetContentEnter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) + slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 4 },
                        initialContentExit = fadeOut(spring(stiffness = Spring.StiffnessMediumLow)) + slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 6 }
                    )
                },
                label = "quickMenuPageTransition"
            ) { currentPage ->
                when (currentPage) {
                    QuickMenuPage.Categories -> QuickMenuCategories(
                        focusRequesters = categoryFocusRequesters,
                        onSelected = { index, selectedPage ->
                            selectedCategoryIndex = index
                            page = selectedPage
                        },
                        onClose = onClose
                    )
                    QuickMenuPage.Audio -> QuickMenuTrackPage("Audio", TrackTypes.AUDIO, player, pageFocusRequester, "No audio tracks available.", onClose)
                    QuickMenuPage.Subtitles -> QuickMenuSubtitlesPage(
                        player = player,
                        firstFocusRequester = pageFocusRequester,
                        subtitleDelayMs = subtitleDelayMs,
                        onSubtitleDelayDecrease = onSubtitleDelayDecrease,
                        onSubtitleDelayIncrease = onSubtitleDelayIncrease,
                        onSubtitleDelayReset = onSubtitleDelayReset,
                        onClose = onClose,
                        onlineSubtitleState = onlineSubtitleState,
                        openSubtitlesSession = openSubtitlesSession,
                        subtitleAppearance = subtitleAppearance,
                        onSaveSubtitleAppearance = settingsViewModel::setSubtitleAppearance,
                        onSearchOnline = playerViewModel::searchOpenSubtitles,
                        onDownloadOnline = playerViewModel::downloadOpenSubtitle,
                        onLeavePlayerToOpenSubtitles = onLeavePlayerToOpenSubtitles
                    )
                    QuickMenuPage.Playback -> QuickMenuPlaybackPage(player, pageFocusRequester, onClose)
                    QuickMenuPage.Video -> QuickMenuVideoPage(
                        zoomSettings = videoZoomSettings,
                        firstFocusRequester = pageFocusRequester,
                        manualFocusRequester = manualFocusRequester,
                        onSelected = onVideoZoomModeSelected,
                        onOpenManualZoom = onOpenManualZoom,
                        onClose = onClose
                    )
                    QuickMenuPage.Other -> QuickMenuOtherPage(pageFocusRequester, onClose)
                }
            }
        }
    }
}

/**
 * native desktop Material 3 Expressive player Quick Menu: connected spring-morphing tab strip
 * across Subtitles, Audio, Playback, and Video, with direct bento track rows, inline subtitle
 * sync controls, and a crisp close button
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalTvMaterial3Api::class)
@Composable
private fun DesktopQuickMenuSheet(
    activeTab: DesktopQuickTab,
    onTabSelected: (DesktopQuickTab) -> Unit,
    player: PlayerEngine,
    subtitleDelayMs: Long,
    onSubtitleDelayDecrease: () -> Unit,
    onSubtitleDelayIncrease: () -> Unit,
    onSubtitleDelayReset: () -> Unit,
    videoZoomSettings: VideoZoomSettings,
    onVideoZoomModeSelected: (VideoZoomMode) -> Unit,
    onOpenManualZoom: () -> Unit,
    onlineSubtitleState: OnlineSubtitleState,
    openSubtitlesSession: OpenSubtitlesSessionState,
    subtitleAppearance: SubtitleAppearanceSettings,
    onSaveSubtitleAppearance: (SubtitleAppearanceSettings) -> Unit,
    onSearchOnline: () -> Unit,
    onDownloadOnline: (OnlineSubtitleOption) -> Unit,
    onLeavePlayerToOpenSubtitles: () -> Unit,
    onClose: () -> Unit,
) {
    var showCustomise by remember { mutableStateOf(false) }
    var showLeavePlayerPrompt by remember { mutableStateOf(false) }
    val tracks by player.tracks.collectAsState()
    val isPlaying by player.isPlaying.collectAsState()
    val volume by player.volume.collectAsState()
    val isMuted by player.isMuted.collectAsState()

    val sheetShape = RoundedCornerShape(32.dp)
    Surface(
        modifier = Modifier
            .widthIn(max = 820.dp)
            .fillMaxWidth(0.92f)
            .heightIn(min = 380.dp, max = 500.dp)
            .padding(bottom = 24.dp),
        shape = sheetShape,
        colors = SurfaceDefaults.colors(
            containerColor = ApertureTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f)
        ),
        border = Border(
            border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.34f)),
            shape = sheetShape,
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            ExpressiveWatermarkShape(
                shape = MaterialShapes.SoftBurst.toShape(),
                tint = ApertureTheme.colorScheme.primary.copy(alpha = 0.06f),
                size = 180.dp,
                rotationDegrees = 16f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer { translationX = 48f; translationY = -48f }
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // header: Connected tab strip + Close pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ExpressiveConnectedGroup(
                        options = DesktopQuickTab.entries,
                        selectedOption = activeTab,
                        onSelect = onTabSelected,
                        label = { it.label },
                        icon = { it.icon },
                        minHeight = 40.dp,
                    )
                    androidx.compose.material3.Surface(
                        onClick = onClose,
                        shape = CircleShape,
                        color = ApertureTheme.colorScheme.surfaceContainerHigh,
                        contentColor = ApertureTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.28f)),
                        modifier = Modifier.size(40.dp).pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close quick menu", modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // active Tab Body with directional M3 Expressive spring slide
                val tabEffects = ApertureTheme.motion.brandEffects<Float>()
                val tabFastEffects = ApertureTheme.motion.brandFastEffects<Float>()
                val tabSpatial = ApertureTheme.motion.brandSpatial<androidx.compose.ui.unit.IntOffset>()
                val tabFastSpatial = ApertureTheme.motion.brandFastSpatial<androidx.compose.ui.unit.IntOffset>()
                AnimatedContent(
                    targetState = activeTab,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val enterOffset: (Int) -> Int = { if (forward) it / 8 else -it / 8 }
                        val exitOffset: (Int) -> Int = { if (forward) -it / 10 else it / 10 }
                        (fadeIn(tabEffects) + slideInHorizontally(tabSpatial, enterOffset)) togetherWith
                            (fadeOut(tabFastEffects) + slideOutHorizontally(tabFastSpatial, exitOffset))
                    },
                    label = "desktopQuickTabBody",
                ) { tab ->
                    when (tab) {
                        DesktopQuickTab.SUBTITLES -> {
                            val subItems = getQuickMenuTrackItems(tracks, TrackTypes.TEXT).filter { it.isSupported }
                            val selectedSub = subItems.firstOrNull { it.isSelected }
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                // left: All subtitle tracks
                                Column(
                                    modifier = Modifier.weight(1.1f).fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        "Tracks",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = ApertureBrandFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = ApertureTheme.colorScheme.onSurfaceVariant,
                                    )
                                    LazyColumn(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        val totalRows = subItems.size + 1
                                        item(key = "sub-off") {
                                            DesktopQuickTrackRow(
                                                label = "Off",
                                                selected = selectedSub == null,
                                                shape = bentoGroupShape(0, totalRows, outer = 20.dp, inner = 6.dp),
                                                onClick = {
                                                    player.setTrackTypeDisabled(TrackTypes.TEXT, true)
                                                    player.clearTrackOverrides(TrackTypes.TEXT)
                                                },
                                            )
                                        }
                                        itemsIndexed(subItems, key = { _, it -> "${it.track.groupId}-${it.index}" }) { idx, item ->
                                            DesktopQuickTrackRow(
                                                label = item.name,
                                                selected = item.isSelected,
                                                shape = bentoGroupShape(idx + 1, totalRows, outer = 20.dp, inner = 6.dp),
                                                onClick = {
                                                    player.setTrackTypeDisabled(TrackTypes.TEXT, false)
                                                    player.selectTrack(item.track)
                                                },
                                            )
                                        }
                                    }
                                }

                                // right: Sync, Style & OpenSubtitles
                                Column(
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        "Timing & Appearance",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = ApertureBrandFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = ApertureTheme.colorScheme.onSurfaceVariant,
                                    )
                                    // inline sync stepper card
                                    androidx.compose.material3.Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = ApertureTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.24f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    "Subtitle sync",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = ApertureBrandFontFamily,
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                )
                                                Text(
                                                    formatQuickMenuDelay(subtitleDelayMs),
                                                    style = ApertureTheme.typography.numericLabel.copy(fontWeight = FontWeight.Bold),
                                                    color = ApertureTheme.colorScheme.primary,
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                DesktopPillAction(
                                                    label = "Earlier",
                                                    icon = Icons.Rounded.FastRewind,
                                                    onClick = onSubtitleDelayDecrease,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                DesktopPillAction(
                                                    label = "Reset",
                                                    icon = Icons.Rounded.Refresh,
                                                    onClick = onSubtitleDelayReset,
                                                    modifier = Modifier.weight(0.9f),
                                                )
                                                DesktopPillAction(
                                                    label = "Later",
                                                    icon = Icons.Rounded.FastForward,
                                                    onClick = onSubtitleDelayIncrease,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        DesktopPillAction(
                                            label = "Customise style",
                                            icon = Icons.Rounded.FormatColorText,
                                            onClick = { showCustomise = true },
                                            modifier = Modifier.weight(1f),
                                        )
                                        val signedIn = openSubtitlesSession is OpenSubtitlesSessionState.SignedIn
                                        DesktopPillAction(
                                            label = if (signedIn && onlineSubtitleState is OnlineSubtitleState.Loading) "Searching…" else "OpenSubtitles",
                                            icon = Icons.Rounded.CloudDownload,
                                            onClick = { if (signedIn) onSearchOnline() else showLeavePlayerPrompt = true },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    when (val st = onlineSubtitleState) {
                                        is OnlineSubtitleState.Results -> {
                                            if (st.options.isEmpty()) {
                                                Text("No online subtitles found.", style = MaterialTheme.typography.bodySmall, color = ApertureTheme.colorScheme.onSurfaceVariant)
                                            } else {
                                                LazyColumn(
                                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    itemsIndexed(st.options, key = { _, o -> o.fileId }) { idx, opt ->
                                                        DesktopQuickTrackRow(
                                                            label = listOfNotNull(opt.label, opt.language?.uppercase()).joinToString(" · "),
                                                            selected = false,
                                                            shape = bentoGroupShape(idx, st.options.size, outer = 16.dp, inner = 6.dp),
                                                            onClick = { onDownloadOnline(opt) },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        is OnlineSubtitleState.Downloading -> Text("Downloading ${st.label}…", style = MaterialTheme.typography.bodySmall, color = ApertureTheme.colorScheme.primary)
                                        is OnlineSubtitleState.Attached -> Text("Attached ${st.label}", style = MaterialTheme.typography.bodySmall, color = ApertureTheme.colorScheme.primary)
                                        is OnlineSubtitleState.Error -> Text(st.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                        else -> Unit
                                    }
                                }
                            }
                        }

                        DesktopQuickTab.AUDIO -> {
                            val audioItems = getQuickMenuTrackItems(tracks, TrackTypes.AUDIO).filter { it.isSupported }
                            if (audioItems.isEmpty()) {
                                QuickMenuEmptyMessage("No compatible audio tracks available.")
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    itemsIndexed(audioItems, key = { _, it -> "${it.track.groupId}-${it.index}" }) { idx, item ->
                                        DesktopQuickTrackRow(
                                            label = item.name,
                                            selected = item.isSelected,
                                            shape = bentoGroupShape(idx, audioItems.size, outer = 22.dp, inner = 6.dp),
                                            onClick = {
                                                player.setTrackTypeDisabled(TrackTypes.AUDIO, false)
                                                player.selectTrack(item.track)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        DesktopQuickTab.PLAYBACK -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    DesktopQuickTile(
                                        label = "Restart",
                                        icon = Icons.Rounded.Replay,
                                        onClick = { player.seekTo(0) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    DesktopQuickTile(
                                        label = "Back 10s",
                                        icon = Icons.Rounded.FastRewind,
                                        onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    DesktopQuickTile(
                                        label = if (isPlaying) "Pause" else "Play",
                                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        highlighted = true,
                                        onClick = { if (isPlaying) player.pause() else player.play() },
                                        modifier = Modifier.weight(1f),
                                    )
                                    DesktopQuickTile(
                                        label = "Forward 10s",
                                        icon = Icons.Rounded.FastForward,
                                        onClick = {
                                            val duration = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                            player.seekTo((player.currentPosition + 10_000L).coerceAtMost(duration))
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                // volume bento card
                                androidx.compose.material3.Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = ApertureTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.24f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        DesktopPillAction(
                                            label = if (isMuted) "Unmute" else "Mute",
                                            icon = if (isMuted || volume <= 0.01f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                            onClick = { player.setMuted(!isMuted) },
                                        )
                                        me.xdan.aperture.ui.component.expressive.ExpressiveSlider(
                                            value = if (isMuted) 0f else volume,
                                            onValueChange = { next ->
                                                if (isMuted && next > 0f) player.setMuted(false)
                                                player.setVolume(next.coerceIn(0f, 1f))
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${((if (isMuted) 0f else volume) * 100).toInt()}%",
                                            style = ApertureTheme.typography.numericLabel.copy(fontWeight = FontWeight.Bold),
                                            color = ApertureTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        DesktopQuickTab.VIDEO -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                val rows = listOf(
                                    listOf(VideoZoomMode.ORIGINAL, VideoZoomMode.FIT, VideoZoomMode.FILL),
                                    listOf(VideoZoomMode.MANUAL, VideoZoomMode.STRETCH),
                                )
                                rows.forEach { rowModes ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        rowModes.forEach { option ->
                                            val selected = option == videoZoomSettings.mode
                                            val tileShape = RoundedCornerShape(24.dp)
                                            val description = if (option == VideoZoomMode.MANUAL) {
                                                if (selected || !videoZoomSettings.manual.isDefault()) {
                                                    "${videoZoomSettings.manual.summary()} · Click to adjust"
                                                } else {
                                                    option.description
                                                }
                                            } else option.description
                                            val icon = when (option) {
                                                VideoZoomMode.ORIGINAL -> Icons.Rounded.CenterFocusStrong
                                                VideoZoomMode.FIT -> Icons.Rounded.FitScreen
                                                VideoZoomMode.FILL -> Icons.Rounded.CropFree
                                                VideoZoomMode.MANUAL -> Icons.Rounded.Tune
                                                VideoZoomMode.STRETCH -> Icons.Rounded.AspectRatio
                                            }
                                            androidx.compose.material3.Surface(
                                                onClick = {
                                                    if (option == VideoZoomMode.MANUAL) onOpenManualZoom()
                                                    else onVideoZoomModeSelected(option)
                                                },
                                                shape = tileShape,
                                                color = if (selected) ApertureTheme.colorScheme.primaryContainer else ApertureTheme.colorScheme.surfaceContainerHigh,
                                                contentColor = if (selected) ApertureTheme.colorScheme.onPrimaryContainer else ApertureTheme.colorScheme.onSurface,
                                                border = BorderStroke(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.25f),
                                                ),
                                                modifier = Modifier.weight(1f).fillMaxHeight().pointerHoverIcon(PointerIcon.Hand),
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxSize().padding(18.dp),
                                                    verticalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        ExpressiveShapeMedallion(
                                                            shape = apertureExpressiveShape(option.label),
                                                            containerColor = if (selected) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.surfaceContainerHighest,
                                                            contentColor = if (selected) ApertureTheme.colorScheme.onPrimary else ApertureTheme.colorScheme.onSurface,
                                                            size = 38.dp,
                                                        ) {
                                                            Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
                                                        }
                                                        if (selected) {
                                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = ApertureTheme.colorScheme.primary)
                                                        }
                                                    }
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Text(
                                                            option.label,
                                                            style = MaterialTheme.typography.titleMedium.copy(
                                                                fontFamily = ApertureBrandFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                            ),
                                                        )
                                                        Text(
                                                            description,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (selected) ApertureTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                            else ApertureTheme.colorScheme.onSurfaceVariant,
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
            }
        }
    }

    if (showCustomise) {
        SubtitleAppearanceDialog(
            initial = subtitleAppearance,
            onSave = { onSaveSubtitleAppearance(it); showCustomise = false },
            onDismiss = { showCustomise = false }
        )
    }
    if (showLeavePlayerPrompt) {
        LeavePlayerForSubtitlesDialog(
            onDismiss = { showLeavePlayerPrompt = false },
            onConfirm = { showLeavePlayerPrompt = false; onLeavePlayerToOpenSubtitles() }
        )
    }
}

@Composable
private fun DesktopQuickTrackRow(
    label: String,
    selected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) ApertureTheme.colorScheme.primaryContainer else ApertureTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) ApertureTheme.colorScheme.onPrimaryContainer else ApertureTheme.colorScheme.onSurface,
        border = if (selected) BorderStroke(1.5.dp, ApertureTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = ApertureBrandFontFamily,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = "Selected", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun DesktopPillAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = CircleShape,
        color = ApertureTheme.colorScheme.surfaceContainerHighest,
        contentColor = ApertureTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.25f)),
        modifier = modifier.heightIn(min = 38.dp).pointerHoverIcon(PointerIcon.Hand),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = ApertureBrandFontFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DesktopQuickTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tileShape = RoundedCornerShape(24.dp)
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = tileShape,
        color = if (highlighted) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (highlighted) ApertureTheme.colorScheme.onPrimary else ApertureTheme.colorScheme.onSurface,
        border = if (!highlighted) BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.24f)) else null,
        modifier = modifier.height(104.dp).pointerHoverIcon(PointerIcon.Hand),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = ApertureBrandFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }
}

private fun Modifier.closeQuickMenuOnUp(onClose: () -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
            onClose()
            true
        } else false
    }

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuCategories(
    focusRequesters: List<FocusRequester>,
    onSelected: (Int, QuickMenuPage) -> Unit,
    onClose: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(
            "Quick Menu",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = ApertureBrandFontFamily,
                fontWeight = FontWeight.Bold,
            ),
        )
        Text("Choose a category", style = MaterialTheme.typography.bodyLarge, color = ApertureTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            quickMenuCategories.forEachIndexed { index, category ->
                val cardShape = RoundedCornerShape(24.dp)
                Surface(
                    onClick = { onSelected(index, category.page) },
                    modifier = Modifier.weight(1f).focusRequester(focusRequesters[index]).closeQuickMenuOnUp(onClose).focusProperties {
                        left = if (index == 0) focusRequesters[index] else focusRequesters[index - 1]
                        right = if (index == quickMenuCategories.lastIndex) focusRequesters[index] else focusRequesters[index + 1]
                    },
                    shape = ClickableSurfaceDefaults.shape(cardShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = ApertureTheme.colorScheme.surfaceContainerHigh,
                        contentColor = ApertureTheme.colorScheme.onSurface,
                        focusedContainerColor = ApertureTheme.colorScheme.primary,
                        focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                        pressedContainerColor = ApertureTheme.colorScheme.primary,
                        pressedContentColor = ApertureTheme.colorScheme.onPrimary
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.24f)), shape = cardShape),
                        focusedBorder = Border.None,
                    )
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ExpressiveShapeMedallion(
                            shape = apertureExpressiveShape(category.title),
                            containerColor = ApertureTheme.colorScheme.primaryContainer,
                            contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                            size = 42.dp,
                        ) {
                            Icon(category.icon, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            category.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ApertureBrandFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuTrackPage(title: String, type: Int, player: PlayerEngine, firstFocusRequester: FocusRequester, emptyLabel: String, onClose: () -> Unit) {
    val tracks by player.tracks.collectAsState()
    val items = getQuickMenuTrackItems(tracks, type).filter { it.isSupported }
    val selectedItem = items.firstOrNull { it.isSelected }
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ApertureBrandFontFamily, fontWeight = FontWeight.Bold))
        if (items.isEmpty()) { QuickMenuEmptyMessage(emptyLabel); return }
        Text("Selected: ${selectedItem?.name ?: "None"}", style = MaterialTheme.typography.bodyLarge, color = ApertureTheme.colorScheme.onSurfaceVariant)
        LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentPadding = PaddingValues(vertical = 14.dp, horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { "${it.track.groupId}-${it.index}" }) { item ->
                val isFirstRow = items.indexOf(item) < 3
                Surface(
                    onClick = {
                        player.setTrackTypeDisabled(type, false)
                        player.selectTrack(item.track)
                    },
                    modifier = Modifier.then(if (item == items.firstOrNull()) Modifier.focusRequester(firstFocusRequester) else Modifier).then(if (isFirstRow) Modifier.closeQuickMenuOnUp(onClose) else Modifier),
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(20.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (item.isSelected) ApertureTheme.colorScheme.primaryContainer else ApertureTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (item.isSelected) ApertureTheme.colorScheme.onPrimaryContainer else ApertureTheme.colorScheme.onSurface,
                        focusedContainerColor = ApertureTheme.colorScheme.primary,
                        focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                        pressedContainerColor = ApertureTheme.colorScheme.primary,
                        pressedContentColor = ApertureTheme.colorScheme.onPrimary
                    )
                ) { Text(item.name, modifier = Modifier.padding(18.dp), maxLines = 2, fontWeight = if (item.isSelected) FontWeight.Bold else FontWeight.Medium) }
            }
        }
    }
}

private fun formatQuickMenuDelay(delayMs: Long): String = when {
    delayMs == 0L -> "0 ms"
    kotlin.math.abs(delayMs) < 1_000L -> String.format(Locale.getDefault(), "%+d ms", delayMs)
    else -> String.format(Locale.getDefault(), "%+.1f s", delayMs / 1_000f)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuSubtitlesPage(
    player: PlayerEngine,
    firstFocusRequester: FocusRequester,
    subtitleDelayMs: Long,
    onSubtitleDelayDecrease: () -> Unit,
    onSubtitleDelayIncrease: () -> Unit,
    onSubtitleDelayReset: () -> Unit,
    onClose: () -> Unit,
    onlineSubtitleState: OnlineSubtitleState,
    openSubtitlesSession: OpenSubtitlesSessionState,
    subtitleAppearance: SubtitleAppearanceSettings,
    onSaveSubtitleAppearance: (SubtitleAppearanceSettings) -> Unit,
    onSearchOnline: () -> Unit,
    onDownloadOnline: (OnlineSubtitleOption) -> Unit,
    onLeavePlayerToOpenSubtitles: () -> Unit
) {
    val syncFocusRequester = remember { FocusRequester() }
    val customiseFocusRequester = remember { FocusRequester() }
    val openSubtitlesFocusRequester = remember { FocusRequester() }
    val trackFocusRequester = remember { FocusRequester() }
    val firstTrackFocusRequester = remember { FocusRequester() }
    val emptyFocusRequester = remember { FocusRequester() }
    val syncEarlierFocusRequester = remember { FocusRequester() }
    val syncResetFocusRequester = remember { FocusRequester() }
    val syncLaterFocusRequester = remember { FocusRequester() }
    val openSearchFocusRequester = remember { FocusRequester() }
    val openFirstResultFocusRequester = remember { FocusRequester() }
    var subPage by remember { mutableStateOf(QuickMenuSubtitleSubPage.MAIN) }
    var mainFocusTarget by remember { mutableStateOf(QuickMenuSubtitleFocusTarget.SYNC) }
    var showCustomise by remember { mutableStateOf(false) }

    BackHandler(enabled = subPage != QuickMenuSubtitleSubPage.MAIN) {
        mainFocusTarget = when (subPage) {
            QuickMenuSubtitleSubPage.SYNC -> QuickMenuSubtitleFocusTarget.SYNC
            QuickMenuSubtitleSubPage.OPENSUBTITLES -> QuickMenuSubtitleFocusTarget.OPENSUBTITLES
            QuickMenuSubtitleSubPage.MAIN -> QuickMenuSubtitleFocusTarget.SYNC
        }
        subPage = QuickMenuSubtitleSubPage.MAIN
    }

    LaunchedEffect(subPage, mainFocusTarget, showCustomise) {
        if (showCustomise) return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        when (subPage) {
            QuickMenuSubtitleSubPage.MAIN -> when (mainFocusTarget) {
                QuickMenuSubtitleFocusTarget.SYNC -> syncFocusRequester.requestFocus()
                QuickMenuSubtitleFocusTarget.CUSTOMISE -> customiseFocusRequester.requestFocus()
                QuickMenuSubtitleFocusTarget.OPENSUBTITLES -> openSubtitlesFocusRequester.requestFocus()
            }
            QuickMenuSubtitleSubPage.SYNC -> syncEarlierFocusRequester.requestFocus()
            QuickMenuSubtitleSubPage.OPENSUBTITLES -> openSearchFocusRequester.requestFocus()
        }
    }

    AnimatedContent(targetState = subPage, modifier = Modifier.fillMaxSize(), transitionSpec = {
        ContentTransform(
            targetContentEnter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) + slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 5 },
            initialContentExit = fadeOut(spring(stiffness = Spring.StiffnessMediumLow)) + slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 7 }
        )
    }, label = "quickMenuSubtitlePageTransition") { currentPage ->
        when (currentPage) {
            QuickMenuSubtitleSubPage.MAIN -> QuickMenuSubtitlesMainPage(
                player = player,
                syncFocusRequester = syncFocusRequester,
                customiseFocusRequester = customiseFocusRequester,
                openSubtitlesFocusRequester = openSubtitlesFocusRequester,
                trackFocusRequester = trackFocusRequester,
                firstTrackFocusRequester = firstTrackFocusRequester,
                emptyFocusRequester = emptyFocusRequester,
                onSync = { mainFocusTarget = QuickMenuSubtitleFocusTarget.SYNC; subPage = QuickMenuSubtitleSubPage.SYNC },
                onCustomise = { mainFocusTarget = QuickMenuSubtitleFocusTarget.CUSTOMISE; showCustomise = true },
                onOpenSubtitles = { mainFocusTarget = QuickMenuSubtitleFocusTarget.OPENSUBTITLES; subPage = QuickMenuSubtitleSubPage.OPENSUBTITLES },
                onClose = onClose
            )
            QuickMenuSubtitleSubPage.SYNC -> QuickMenuSubtitleSyncPage(
                earlierFocusRequester = syncEarlierFocusRequester,
                resetFocusRequester = syncResetFocusRequester,
                laterFocusRequester = syncLaterFocusRequester,
                subtitleDelayMs = subtitleDelayMs,
                onDecrease = onSubtitleDelayDecrease,
                onIncrease = onSubtitleDelayIncrease,
                onReset = onSubtitleDelayReset,
                onClose = onClose
            )
            QuickMenuSubtitleSubPage.OPENSUBTITLES -> QuickMenuOpenSubtitlesPage(
                searchFocusRequester = openSearchFocusRequester,
                firstResultFocusRequester = openFirstResultFocusRequester,
                state = onlineSubtitleState,
                session = openSubtitlesSession,
                onSearch = onSearchOnline,
                onDownload = onDownloadOnline,
                onLeavePlayerToOpenSubtitles = onLeavePlayerToOpenSubtitles,
                onClose = onClose
            )
        }
    }

    if (showCustomise) {
        SubtitleAppearanceDialog(
            initial = subtitleAppearance,
            onSave = { onSaveSubtitleAppearance(it); showCustomise = false },
            onDismiss = { showCustomise = false }
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuSubtitlesMainPage(
    player: PlayerEngine,
    syncFocusRequester: FocusRequester,
    customiseFocusRequester: FocusRequester,
    openSubtitlesFocusRequester: FocusRequester,
    trackFocusRequester: FocusRequester,
    firstTrackFocusRequester: FocusRequester,
    emptyFocusRequester: FocusRequester,
    onSync: () -> Unit,
    onCustomise: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onClose: () -> Unit
) {
    val tracks by player.tracks.collectAsState()
    val items = getQuickMenuTrackItems(tracks, TrackTypes.TEXT).filter { it.isSupported }
    val selectedItem = items.firstOrNull { it.isSelected }
    var showAllTracks by remember { mutableStateOf(false) }
    val secondTrackFocusRequester = remember { FocusRequester() }
    val moreFocusRequester = remember { FocusRequester() }

    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Subtitles", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ApertureBrandFontFamily, fontWeight = FontWeight.Bold))
        Text(
            "Selected: ${selectedItem?.name ?: "None"}",
            style = MaterialTheme.typography.bodyLarge,
            color = ApertureTheme.colorScheme.onSurfaceVariant
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickMenuAction(
                "Sync",
                Icons.Rounded.Sync,
                onSync,
                focusRequester = syncFocusRequester,
                onClose = onClose,
                closeOnUp = true,
                modifier = Modifier.weight(1f).focusProperties {
                    left = syncFocusRequester
                    right = customiseFocusRequester
                    down = if (items.isEmpty()) emptyFocusRequester else trackFocusRequester
                }
            )
            QuickMenuAction(
                "Customise",
                Icons.Rounded.FormatColorText,
                onCustomise,
                focusRequester = customiseFocusRequester,
                onClose = onClose,
                closeOnUp = true,
                modifier = Modifier.weight(1f).focusProperties {
                    left = syncFocusRequester
                    right = openSubtitlesFocusRequester
                    down = if (items.isEmpty()) emptyFocusRequester else trackFocusRequester
                }
            )
            QuickMenuAction(
                "OpenSubtitles",
                Icons.Rounded.CloudDownload,
                onOpenSubtitles,
                focusRequester = openSubtitlesFocusRequester,
                onClose = onClose,
                closeOnUp = true,
                modifier = Modifier.weight(1f).focusProperties {
                    left = customiseFocusRequester
                    right = openSubtitlesFocusRequester
                    down = if (items.isEmpty()) emptyFocusRequester else trackFocusRequester
                }
            )
        }

        if (items.isEmpty()) {
            Surface(
                onClick = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .focusRequester(emptyFocusRequester)
                    .focusProperties { up = syncFocusRequester },
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(20.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = ApertureTheme.colorScheme.surfaceContainerHigh,
                    focusedContainerColor = ApertureTheme.colorScheme.primary,
                    focusedContentColor = ApertureTheme.colorScheme.onPrimary
                )
            ) {
                Box(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text("No local subtitles available", style = MaterialTheme.typography.titleMedium)
                }
            }
        } else {
            val previewItems = items.take(2)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = {
                        player.setTrackTypeDisabled(TrackTypes.TEXT, true)
                        player.clearTrackOverrides(TrackTypes.TEXT)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(72.dp)
                        .focusRequester(trackFocusRequester)
                        .focusProperties {
                            up = syncFocusRequester
                            down = firstTrackFocusRequester
                        },
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(20.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (selectedItem == null) ApertureTheme.colorScheme.primaryContainer else ApertureTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (selectedItem == null) ApertureTheme.colorScheme.onPrimaryContainer else ApertureTheme.colorScheme.onSurface,
                        focusedContainerColor = ApertureTheme.colorScheme.primary,
                        focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                        pressedContainerColor = ApertureTheme.colorScheme.primary,
                        pressedContentColor = ApertureTheme.colorScheme.onPrimary
                    )
                ) {
                    Box(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text("Off", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                }

                previewItems.forEachIndexed { index, item ->
                    val itemFocusRequester = if (index == 0) firstTrackFocusRequester else secondTrackFocusRequester
                    val nextFocusRequester = when {
                        index == 0 && previewItems.size > 1 -> secondTrackFocusRequester
                        items.size > 2 -> moreFocusRequester
                        else -> itemFocusRequester
                    }
                    Surface(
                        onClick = {
                            player.setTrackTypeDisabled(TrackTypes.TEXT, false)
                            player.selectTrack(item.track)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .focusRequester(itemFocusRequester)
                            .focusProperties {
                                up = trackFocusRequester
                                down = nextFocusRequester
                            },
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(20.dp)),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = if (item.isSelected) ApertureTheme.colorScheme.primaryContainer else ApertureTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (item.isSelected) ApertureTheme.colorScheme.onPrimaryContainer else ApertureTheme.colorScheme.onSurface,
                            focusedContainerColor = ApertureTheme.colorScheme.primary,
                            focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                            pressedContainerColor = ApertureTheme.colorScheme.primary,
                            pressedContentColor = ApertureTheme.colorScheme.onPrimary
                        )
                    ) {
                        Box(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text(
                                item.name,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 2
                            )
                        }
                    }
                }

                if (items.size > 2) {
                    QuickMenuAction(
                        label = "More",
                        icon = Icons.Rounded.MoreHoriz,
                        onClick = { showAllTracks = true },
                        focusRequester = moreFocusRequester,
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .focusProperties { up = trackFocusRequester }
                    )
                }
            }
        }
    }

    if (showAllTracks) {
        QuickMenuSubtitleTrackPicker(
            items = items,
            onSelect = { item ->
                player.setTrackTypeDisabled(TrackTypes.TEXT, false)
                player.selectTrack(item.track)
                showAllTracks = false
            },
            onDismiss = { showAllTracks = false }
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuSubtitleTrackPicker(
    items: List<QuickMenuTrackItem>,
    onSelect: (QuickMenuTrackItem) -> Unit,
    onDismiss: () -> Unit
) {
    val firstFocusRequester = remember { FocusRequester() }
    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.width(640.dp).fillMaxHeight(0.72f),
            shape = RoundedCornerShape(28.dp),
            colors = SurfaceDefaults.colors(
                containerColor = ApertureTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Column(
                Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Choose subtitle", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ApertureBrandFontFamily, fontWeight = FontWeight.Bold))
                Text("Select a subtitle track.", style = MaterialTheme.typography.bodyLarge, color = ApertureTheme.colorScheme.onSurfaceVariant)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(items) { index, item ->
                        Surface(
                            onClick = { onSelect(item) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (index == 0) Modifier.focusRequester(firstFocusRequester) else Modifier),
                            shape = ClickableSurfaceDefaults.shape(bentoGroupShape(index, items.size, outer = 20.dp, inner = 6.dp)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (item.isSelected) ApertureTheme.colorScheme.primaryContainer else ApertureTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (item.isSelected) ApertureTheme.colorScheme.onPrimaryContainer else ApertureTheme.colorScheme.onSurface,
                                focusedContainerColor = ApertureTheme.colorScheme.primary,
                                focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                                pressedContainerColor = ApertureTheme.colorScheme.primary,
                                pressedContentColor = ApertureTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(item.name, modifier = Modifier.padding(18.dp), maxLines = 2)
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        firstFocusRequester.requestFocus()
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuSubtitleSyncPage(
    earlierFocusRequester: FocusRequester,
    resetFocusRequester: FocusRequester,
    laterFocusRequester: FocusRequester,
    subtitleDelayMs: Long,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Subtitle sync", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ApertureBrandFontFamily, fontWeight = FontWeight.Bold))
        Text("Adjust the subtitle timing for this video.", color = ApertureTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            QuickMenuAction("Earlier", Icons.Rounded.FastRewind, onDecrease, focusRequester = earlierFocusRequester, onClose = onClose, closeOnUp = true, modifier = Modifier.weight(1f).focusProperties { left = earlierFocusRequester; right = resetFocusRequester })
            Surface(onClick = onReset, modifier = Modifier.weight(1f).height(72.dp).focusRequester(resetFocusRequester).focusProperties { left = earlierFocusRequester; right = laterFocusRequester }, shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(20.dp)), colors = ClickableSurfaceDefaults.colors(containerColor = ApertureTheme.colorScheme.surfaceContainerHigh, focusedContainerColor = ApertureTheme.colorScheme.primary, focusedContentColor = ApertureTheme.colorScheme.onPrimary)) {
                Box(contentAlignment = Alignment.Center) { Text(formatQuickMenuDelay(subtitleDelayMs), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) }
            }
            QuickMenuAction("Later", Icons.Rounded.FastForward, onIncrease, focusRequester = laterFocusRequester, onClose = onClose, modifier = Modifier.weight(1f).focusProperties { left = resetFocusRequester; right = laterFocusRequester })
        }
        Text("Negative values show subtitles earlier.", color = ApertureTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuOpenSubtitlesPage(
    searchFocusRequester: FocusRequester,
    firstResultFocusRequester: FocusRequester,
    state: OnlineSubtitleState,
    session: OpenSubtitlesSessionState,
    onSearch: () -> Unit,
    onDownload: (OnlineSubtitleOption) -> Unit,
    onLeavePlayerToOpenSubtitles: () -> Unit,
    onClose: () -> Unit
) {
    var showLeavePlayerPrompt by remember { mutableStateOf(false) }
    val signedIn = session is OpenSubtitlesSessionState.SignedIn
    val hasResults = state is OnlineSubtitleState.Results && state.options.isNotEmpty()
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text("OpenSubtitles", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ApertureBrandFontFamily, fontWeight = FontWeight.Bold))
        }
        Text(when (session) {
            is OpenSubtitlesSessionState.SignedIn -> "Signed in as ${session.username}"
            OpenSubtitlesSessionState.SigningIn -> "Signing in…"
            else -> "Sign in from Settings to search and download subtitles."
        }, color = ApertureTheme.colorScheme.onSurfaceVariant)
        val searchAction: () -> Unit = if (signedIn) onSearch else ({ showLeavePlayerPrompt = true })
        QuickMenuAction(
            if (signedIn && state is OnlineSubtitleState.Loading) "Searching…" else "Search for subtitles",
            Icons.Rounded.CloudDownload,
            searchAction,
            focusRequester = searchFocusRequester,
            onClose = onClose,
            closeOnUp = true,
            modifier = Modifier.focusProperties { down = if (hasResults) firstResultFocusRequester else searchFocusRequester }
        )
        when {
            !signedIn -> Unit
            state is OnlineSubtitleState.Results && state.options.isEmpty() -> QuickMenuEmptyMessage("No subtitles found.")
            state is OnlineSubtitleState.Downloading -> QuickMenuEmptyMessage("Downloading ${state.label}…")
            state is OnlineSubtitleState.Attached -> QuickMenuEmptyMessage("Attached ${state.label}")
            state is OnlineSubtitleState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            state is OnlineSubtitleState.Results -> {
                LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.options, key = { it.fileId }) { option ->
                        val index = state.options.indexOf(option)
                        Surface(onClick = { onDownload(option) }, modifier = Modifier.then(if (index == 0) Modifier.focusRequester(firstResultFocusRequester) else Modifier).focusProperties { if (index == 0) up = searchFocusRequester }, shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(20.dp)), colors = ClickableSurfaceDefaults.colors(containerColor = ApertureTheme.colorScheme.surfaceContainerHigh, focusedContainerColor = ApertureTheme.colorScheme.primary, focusedContentColor = ApertureTheme.colorScheme.onPrimary)) {
                            Column(Modifier.padding(18.dp)) {
                                Text(option.label, style = MaterialTheme.typography.titleMedium)
                                option.language?.let { Text(it.uppercase(), style = MaterialTheme.typography.bodySmall, color = ApertureTheme.colorScheme.onSurfaceVariant) }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showLeavePlayerPrompt) {
        LeavePlayerForSubtitlesDialog(onDismiss = { showLeavePlayerPrompt = false }, onConfirm = { showLeavePlayerPrompt = false; onLeavePlayerToOpenSubtitles() })
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun LeavePlayerForSubtitlesDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val cancelRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { withFrameNanos { }; runCatching { cancelRequester.requestFocus() } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.width(640.dp), shape = ApertureTheme.shapes.dialog, colors = SurfaceDefaults.colors(containerColor = ApertureTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.padding(ApertureTheme.spacing.huge), verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.medium)) {
                Text("OpenSubtitles sign-in required", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ApertureBrandFontFamily, fontWeight = FontWeight.Bold))
                Text("You need to sign into OpenSubtitles to do that. Leave the player to sign in?", color = ApertureTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.medium)) {
                    me.xdan.aperture.ui.component.expressive.ExpressiveOutlinedButton(onClick = onDismiss, modifier = Modifier.focusRequester(cancelRequester)) { Text("Stay here") }
                    me.xdan.aperture.ui.component.expressive.ExpressiveFilledButton(onClick = onConfirm) { Text("Leave player") }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuEmptyMessage(
    message: String,
    focusRequester: FocusRequester? = null,
    focusUpRequester: FocusRequester? = null
) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .then(
                if (focusRequester != null) {
                    Modifier
                        .focusRequester(focusRequester)
                        .focusable()
                        .focusProperties {
                            if (focusUpRequester != null) up = focusUpRequester
                        }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            message,
            color = ApertureTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuPlaybackPage(player: PlayerEngine, firstFocusRequester: FocusRequester, onClose: () -> Unit) {
    val isPlaying by player.isPlaying.collectAsState()
    LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        item(span = { GridItemSpan(2) }) { Text("Playback", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ApertureBrandFontFamily, fontWeight = FontWeight.Bold)) }
        item { QuickMenuAction("Restart", Icons.Rounded.Replay, { player.seekTo(0) }, focusRequester = firstFocusRequester, onClose = onClose, closeOnUp = true) }
        item { QuickMenuAction("Rewind 10 seconds", Icons.Rounded.FastRewind, { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) }, onClose = onClose, closeOnUp = true) }
        item { QuickMenuAction(if (isPlaying) "Pause" else "Play", if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, { if (isPlaying) player.pause() else player.play() }, onClose = onClose) }
        item { QuickMenuAction("Forward 10 seconds", Icons.Rounded.FastForward, { val duration = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE; player.seekTo((player.currentPosition + 10_000L).coerceAtMost(duration)) }, onClose = onClose) }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuVideoPage(
    zoomSettings: VideoZoomSettings,
    firstFocusRequester: FocusRequester,
    manualFocusRequester: FocusRequester,
    onSelected: (VideoZoomMode) -> Unit,
    onOpenManualZoom: () -> Unit,
    onClose: () -> Unit
) {
    val fitRequester = remember { FocusRequester() }
    val fillRequester = remember { FocusRequester() }
    val stretchRequester = remember { FocusRequester() }

    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AspectRatio, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text("Video", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ApertureBrandFontFamily, fontWeight = FontWeight.Bold))
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickMenuVideoOptionCard(
                option = VideoZoomMode.ORIGINAL,
                description = VideoZoomMode.ORIGINAL.description,
                selected = zoomSettings.mode == VideoZoomMode.ORIGINAL,
                onClick = { onSelected(VideoZoomMode.ORIGINAL) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .focusRequester(firstFocusRequester)
                    .closeQuickMenuOnUp(onClose)
                    .focusProperties {
                        left = firstFocusRequester
                        right = fitRequester
                        down = manualFocusRequester
                    }
            )
            QuickMenuVideoOptionCard(
                option = VideoZoomMode.FIT,
                description = VideoZoomMode.FIT.description,
                selected = zoomSettings.mode == VideoZoomMode.FIT,
                onClick = { onSelected(VideoZoomMode.FIT) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .focusRequester(fitRequester)
                    .closeQuickMenuOnUp(onClose)
                    .focusProperties {
                        left = firstFocusRequester
                        right = fillRequester
                        down = manualFocusRequester
                    }
            )
            QuickMenuVideoOptionCard(
                option = VideoZoomMode.FILL,
                description = VideoZoomMode.FILL.description,
                selected = zoomSettings.mode == VideoZoomMode.FILL,
                onClick = { onSelected(VideoZoomMode.FILL) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .focusRequester(fillRequester)
                    .closeQuickMenuOnUp(onClose)
                    .focusProperties {
                        left = fitRequester
                        right = fillRequester
                        down = stretchRequester
                    }
            )
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val manualDescription = if (zoomSettings.mode == VideoZoomMode.MANUAL || !zoomSettings.manual.isDefault()) {
                zoomSettings.manual.summary()
            } else {
                VideoZoomMode.MANUAL.description
            }
            QuickMenuVideoOptionCard(
                option = VideoZoomMode.MANUAL,
                description = manualDescription,
                selected = zoomSettings.mode == VideoZoomMode.MANUAL,
                onClick = onOpenManualZoom,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .focusRequester(manualFocusRequester)
                    .focusProperties {
                        up = firstFocusRequester
                        left = manualFocusRequester
                        right = stretchRequester
                        down = manualFocusRequester
                    }
            )
            QuickMenuVideoOptionCard(
                option = VideoZoomMode.STRETCH,
                description = VideoZoomMode.STRETCH.description,
                selected = zoomSettings.mode == VideoZoomMode.STRETCH,
                onClick = { onSelected(VideoZoomMode.STRETCH) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .focusRequester(stretchRequester)
                    .focusProperties {
                        up = fillRequester
                        left = manualFocusRequester
                        right = stretchRequester
                        down = stretchRequester
                    }
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuVideoOptionCard(
    option: VideoZoomMode,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(22.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) ApertureTheme.colorScheme.primaryContainer else ApertureTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (selected) ApertureTheme.colorScheme.onPrimaryContainer else ApertureTheme.colorScheme.onSurface,
            focusedContainerColor = ApertureTheme.colorScheme.primary,
            focusedContentColor = ApertureTheme.colorScheme.onPrimary,
            pressedContainerColor = ApertureTheme.colorScheme.primary,
            pressedContentColor = ApertureTheme.colorScheme.onPrimary
        )
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                option.label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = ApertureBrandFontFamily,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(Modifier.height(4.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuOtherPage(firstFocusRequester: FocusRequester, onClose: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Other", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ApertureBrandFontFamily, fontWeight = FontWeight.Bold))
        Box(Modifier.fillMaxSize().focusRequester(firstFocusRequester).focusable().closeQuickMenuOnUp(onClose), contentAlignment = Alignment.Center) {
            Text("Coming soon!", style = MaterialTheme.typography.bodyLarge, color = ApertureTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickMenuAction(label: String, icon: ImageVector, onClick: () -> Unit, focusRequester: FocusRequester? = null, onClose: (() -> Unit)? = null, closeOnUp: Boolean = false, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth().then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier).then(if (closeOnUp && onClose != null) Modifier.closeQuickMenuOnUp(onClose) else Modifier), shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(20.dp)), colors = ClickableSurfaceDefaults.colors(containerColor = ApertureTheme.colorScheme.surfaceContainerHigh, contentColor = ApertureTheme.colorScheme.onSurface, focusedContainerColor = ApertureTheme.colorScheme.primary, focusedContentColor = ApertureTheme.colorScheme.onPrimary, pressedContainerColor = ApertureTheme.colorScheme.primary, pressedContentColor = ApertureTheme.colorScheme.onPrimary)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ExpressiveShapeMedallion(
                shape = apertureExpressiveShape(label),
                containerColor = ApertureTheme.colorScheme.primaryContainer,
                contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                size = 34.dp,
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.titleMedium.copy(fontFamily = ApertureBrandFontFamily, fontWeight = FontWeight.SemiBold))
        }
    }
}

private data class QuickMenuTrackItem(val name: String, val isSelected: Boolean, val isSupported: Boolean, val track: PlayerTrack, val index: Int)

private fun getQuickMenuTrackItems(tracks: PlayerTracks, type: Int): List<QuickMenuTrackItem> {
    val result = mutableListOf<QuickMenuTrackItem>()
    tracks.groups.forEach { group ->
        if (group.type != type) return@forEach
        group.tracks.forEachIndexed { index, track ->
            result += QuickMenuTrackItem(name = track.label ?: track.language?.uppercase() ?: when (type) {
                TrackTypes.AUDIO -> "Audio ${index + 1}"
                TrackTypes.TEXT -> "Subtitle ${index + 1}"
                else -> "Track ${index + 1}"
            }, isSelected = track.isSelected, isSupported = track.isSupported, track = track, index = index)
        }
    }
    return result
}
