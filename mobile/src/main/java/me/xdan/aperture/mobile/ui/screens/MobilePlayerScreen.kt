package me.xdan.aperture.mobile.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.xdan.aperture.companion.protocol.CompanionMedia
import me.xdan.aperture.mobile.data.MobileJellyfinRepository
import me.xdan.aperture.mobile.data.MobilePlaybackItem
import me.xdan.aperture.mobile.ui.CompanionViewModel
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import org.jellyfin.sdk.model.api.PlayMethod

private enum class MobileZoomMode(val label: String, val resizeMode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Fill", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    STRETCH("Stretch", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    MANUAL("Manual", AspectRatioFrameLayout.RESIZE_MODE_FIT)
}

private data class MobileTrackChoice(
    val id: String,
    val label: String,
    val isSelected: Boolean,
    val group: TrackGroup,
    val indexInGroup: Int
)

private fun extractTrackChoices(tracks: Tracks, type: Int): List<MobileTrackChoice> {
    val result = mutableListOf<MobileTrackChoice>()
    tracks.groups.forEachIndexed { gIdx, group ->
        if (group.type == type) {
            for (i in 0 until group.length) {
                if (!group.isTrackSupported(i)) continue
                val format = group.getTrackFormat(i)
                val label = listOfNotNull(
                    format.label?.takeIf { it.isNotBlank() },
                    format.language?.takeIf { it.isNotBlank() && it != "und" }?.uppercase()
                ).distinct().joinToString(" · ").ifBlank {
                    when (type) {
                        C.TRACK_TYPE_AUDIO -> "Audio ${result.size + 1}"
                        C.TRACK_TYPE_TEXT -> "Subtitle ${result.size + 1}"
                        else -> "Track ${result.size + 1}"
                    }
                }
                result.add(
                    MobileTrackChoice(
                        id = "${group.mediaTrackGroup.id}:$i:$gIdx",
                        label = label,
                        isSelected = group.isTrackSelected(i),
                        group = group.mediaTrackGroup,
                        indexInGroup = i
                    )
                )
            }
        }
    }
    return result
}

/**
 * fullscreen local Media3/ExoPlayer playback for Jellyfin items on Android mobile,
 * matching PC/TV feature parity: audio/subtitle tracks, Outfit subtitle styling,
 * zoom modes, Skip Intro/Credits, Next Up, speed, chapters, and transcode fallback
 */
@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MobilePlayerScreen(
    item: MobilePlaybackItem,
    jellyfin: MobileJellyfinRepository,
    viewModel: CompanionViewModel,
    onPlayNext: (CompanionMedia) -> Unit,
    onFallbackTranscode: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val subtitleScale by viewModel.subtitleTextScale.collectAsState()
    val subtitleColourName by viewModel.subtitleColour.collectAsState()
    val subtitleBgOpacity by viewModel.subtitleBackgroundOpacity.collectAsState()
    val autoSkipSegments by viewModel.autoSkipSegments.collectAsState()

    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var positionMs by remember(item.streamUrl) { mutableLongStateOf(item.startPositionMs) }
    var durationMs by remember(item.streamUrl) { mutableLongStateOf(item.media.durationMs ?: 0L) }
    var errorMessage by remember(item.streamUrl) { mutableStateOf<String?>(null) }
    var cueGroup by remember(item.streamUrl) { mutableStateOf(CueGroup.EMPTY_TIME_ZERO) }
    var tracks by remember(item.streamUrl) { mutableStateOf(Tracks.EMPTY) }
    var zoomMode by remember { mutableStateOf(MobileZoomMode.FIT) }
    var manualZoomScale by remember { mutableFloatStateOf(1.15f) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }

    var showTracksSheet by remember { mutableStateOf(false) }
    var showZoomSpeedSheet by remember { mutableStateOf(false) }
    var nextDismissed by remember(item.streamUrl) { mutableStateOf(false) }
    var autoSkippedStarts by remember(item.streamUrl) { mutableStateOf(setOf<Long>()) }
    var attemptedTranscodeFallback by remember(item.jellyfinItemId) { mutableStateOf(false) }

    val audioTracks = remember(tracks) { extractTrackChoices(tracks, C.TRACK_TYPE_AUDIO) }
    val subtitleTracks = remember(tracks) { extractTrackChoices(tracks, C.TRACK_TYPE_TEXT) }

    val player = remember(item.streamUrl) {
        ExoPlayer.Builder(context).build().apply {
            val subtitleConfigs = item.subtitles.map { sub ->
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                    .setMimeType(sub.mimeType)
                    .setLabel(sub.label)
                    .setLanguage(sub.language)
                    .setSelectionFlags(if (sub.isDefault) C.SELECTION_FLAG_DEFAULT else 0)
                    .build()
            }
            val mediaItem = MediaItem.Builder()
                .setUri(item.streamUrl)
                .setSubtitleConfigurations(subtitleConfigs)
                .build()
            setMediaItem(mediaItem)
            if (item.startPositionMs > 0L) seekTo(item.startPositionMs)
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(player) {
        val activity = context as? Activity
        val oldOrientation = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                scope.launch {
                    jellyfin.reportProgress(item, player.currentPosition.coerceAtLeast(0L), !playing)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY && player.duration > 0L) {
                    durationMs = player.duration
                }
                if (playbackState == Player.STATE_ENDED) {
                    val finalDur = player.duration.coerceAtLeast(durationMs)
                    scope.launch { jellyfin.reportStop(item, finalDur, finalDur) }
                    val next = item.nextEpisode
                    if (next != null && !nextDismissed) {
                        onPlayNext(next)
                    } else {
                        onClose()
                    }
                }
            }

            override fun onTracksChanged(newTracks: Tracks) {
                tracks = newTracks
            }

            override fun onPlayerError(error: PlaybackException) {
                if (!attemptedTranscodeFallback && item.playMethod != PlayMethod.TRANSCODE) {
                    attemptedTranscodeFallback = true
                    onFallbackTranscode()
                } else {
                    errorMessage = error.localizedMessage ?: "Couldn't play this stream"
                    isBuffering = false
                }
            }

            override fun onCues(cues: CueGroup) {
                cueGroup = cues
            }
        }
        player.addListener(listener)
        tracks = player.currentTracks
        scope.launch { jellyfin.reportStart(item, item.startPositionMs) }

        onDispose {
            val finalPos = player.currentPosition.coerceAtLeast(0L)
            val finalDur = player.duration.coerceAtLeast(durationMs)
            scope.launch { jellyfin.reportStop(item, finalPos, finalDur) }
            player.removeListener(listener)
            player.release()
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (oldOrientation != null) activity.requestedOrientation = oldOrientation
        }
    }

    LaunchedEffect(player) {
        var tick = 0
        while (true) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            if (player.duration > 0L) durationMs = player.duration
            tick++
            if (tick % 10 == 0 && player.isPlaying) {
                jellyfin.reportProgress(item, positionMs, false)
            }
            delay(400)
        }
    }

    val activeSegment = remember(item.segments, positionMs) {
        item.segments.firstOrNull { positionMs >= it.startMs && positionMs < it.endMs }
    }

    LaunchedEffect(activeSegment, autoSkipSegments) {
        val seg = activeSegment ?: return@LaunchedEffect
        if (autoSkipSegments && seg.kind.autoSkippable && seg.startMs !in autoSkippedStarts) {
            autoSkippedStarts = autoSkippedStarts + seg.startMs
            player.seekTo(seg.endMs)
            positionMs = seg.endMs
        }
    }

    val remainingMs = if (durationMs > 0L) (durationMs - positionMs).coerceAtLeast(0L) else Long.MAX_VALUE
    val showNextUp = item.nextEpisode != null && !nextDismissed && durationMs > 0L && remainingMs <= 10_000L

    LaunchedEffect(controlsVisible, isPlaying, showTracksSheet, showZoomSpeedSheet) {
        if (controlsVisible && isPlaying && !showTracksSheet && !showZoomSpeedSheet) {
            delay(4_000)
            controlsVisible = false
        }
    }

    BackHandler(onBack = onClose)

    val subtitleColor = when (subtitleColourName) {
        "yellow" -> Color.Yellow
        "cyan" -> Color.Cyan
        else -> Color.White
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { controlsVisible = !controlsVisible }
    ) {
        val activeScale = if (zoomMode == MobileZoomMode.MANUAL) manualZoomScale else 1f
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    subtitleView?.visibility = View.GONE
                    resizeMode = zoomMode.resizeMode
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                if (view.resizeMode != zoomMode.resizeMode) {
                    view.resizeMode = zoomMode.resizeMode
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = activeScale
                    scaleY = activeScale
                }
        )

        val bitmapCues = remember(cueGroup) { cueGroup.cues.filter { it.bitmap != null } }
        val subtitleText = remember(cueGroup) {
            cueGroup.cues.filter { it.bitmap == null && !it.text.isNullOrBlank() }
                .joinToString("\n") { it.text.toString().trim() }
        }
        if (bitmapCues.isNotEmpty()) {
            AndroidView(
                factory = { ctx ->
                    SubtitleView(ctx).apply {
                        setViewType(SubtitleView.VIEW_TYPE_CANVAS)
                        setApplyEmbeddedStyles(false)
                        setApplyEmbeddedFontSizes(false)
                    }
                },
                update = { view ->
                    view.setCues(bitmapCues)
                    view.setFractionalTextSize(0.0533f * subtitleScale)
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        if (subtitleText.isNotEmpty()) {
            val bgAlpha = subtitleBgOpacity.coerceIn(0f, 0.9f)
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val fontSize = with(density) { (maxHeight.toPx() * 0.0533f * subtitleScale).toSp() }
                BasicText(
                    text = subtitleText,
                    style = TextStyle(
                        color = subtitleColor,
                        fontSize = fontSize,
                        lineHeight = fontSize * 1.25f,
                        fontFamily = ApertureBrandFontFamily,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        shadow = Shadow(Color.Black, offset = Offset(2f, 2f), blurRadius = 4f)
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = if (controlsVisible) 108.dp else maxHeight * 0.08f)
                        .then(
                            if (bgAlpha > 0f) {
                                Modifier
                                    .background(Color(0xFF0C0C0E).copy(alpha = bgAlpha), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            } else Modifier
                        )
                )
            }
        }

        if (isBuffering && errorMessage == null) {
            LoadingIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp).align(Alignment.Center)
            )
        }

        errorMessage?.let { msg ->
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.align(Alignment.Center).padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Playback error", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(msg, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onClose) { Text("Close") }
                }
            }
        }

        // Skip Intro / Recap / Preview / Ad / Credits button
        if (activeSegment != null && !showNextUp) {
            FilledTonalButton(
                onClick = {
                    autoSkippedStarts = autoSkippedStarts + activeSegment.startMs
                    player.seekTo(activeSegment.endMs)
                    positionMs = activeSegment.endMs
                },
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = if (controlsVisible) 108.dp else 28.dp)
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(activeSegment.kind.label)
            }
        }

        // Next Up popup in last 10 seconds
        if (showNextUp) {
            val next = item.nextEpisode!!
            val secs = ((remainingMs + 999L) / 1000L).coerceAtLeast(1L)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = if (controlsVisible) 108.dp else 28.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Next up in ${secs}s",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        next.episodeTitle ?: next.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { nextDismissed = true }) { Text("Dismiss") }
                        Button(
                            onClick = { onPlayNext(next) },
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Play next")
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.72f),
                            0.35f to Color.Transparent,
                            0.65f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.80f)
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopStart),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.media.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subline = listOfNotNull(
                            item.media.episodeTitle,
                            if (item.playMethod == PlayMethod.TRANSCODE) "Transcoding" else null
                        ).joinToString(" · ")
                        if (subline.isNotBlank()) {
                            Text(
                                subline,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = { showTracksSheet = true }) {
                        Icon(Icons.Rounded.Subtitles, contentDescription = "Audio & subtitles", tint = Color.White)
                    }
                    IconButton(onClick = { showTracksSheet = true }) {
                        Icon(Icons.Rounded.Audiotrack, contentDescription = "Audio tracks", tint = Color.White)
                    }
                    IconButton(onClick = {
                        val nextIdx = (MobileZoomMode.entries.indexOf(zoomMode) + 1) % MobileZoomMode.entries.size
                        zoomMode = MobileZoomMode.entries[nextIdx]
                    }) {
                        Icon(Icons.Rounded.AspectRatio, contentDescription = "Zoom (${zoomMode.label})", tint = Color.White)
                    }
                    IconButton(onClick = { showZoomSpeedSheet = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Playback options", tint = Color.White)
                    }
                }

                @kotlin.OptIn(ExperimentalMaterial3ExpressiveApi::class)
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) },
                        modifier = Modifier.size(IconButtonDefaults.mediumContainerSize())
                    ) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Back 10 seconds")
                    }
                    FilledIconButton(
                        onClick = { if (player.isPlaying) player.pause() else player.play() },
                        shape = CircleShape,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = {
                            val target = player.currentPosition + 10_000L
                            player.seekTo(if (durationMs > 0L) target.coerceAtMost(durationMs) else target)
                        },
                        modifier = Modifier.size(IconButtonDefaults.mediumContainerSize())
                    ) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds")
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val safeDuration = durationMs.coerceAtLeast(1L)
                    Slider(
                        value = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                        onValueChange = { frac ->
                            val target = (frac * safeDuration).toLong()
                            positionMs = target
                            player.seekTo(target)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatClock(positionMs), style = MaterialTheme.typography.labelMedium, color = Color.White)
                        Text(
                            listOfNotNull(
                                if (playbackSpeed != 1f) "${playbackSpeed}x" else null,
                                if (zoomMode != MobileZoomMode.FIT) zoomMode.label else null,
                                formatClock(durationMs)
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }
    }

    if (showTracksSheet) {
        val textDisabled = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
        ModalBottomSheet(
            onDismissRequest = { showTracksSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Audio & subtitles", style = MaterialTheme.typography.headlineSmall)

                if (audioTracks.isNotEmpty()) {
                    Text("Audio", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    audioTracks.forEach { track ->
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text(track.label) },
                            trailingContent = {
                                if (track.isSelected) Icon(Icons.Rounded.Check, contentDescription = "Selected")
                            },
                            modifier = Modifier.clickable {
                                player.trackSelectionParameters = player.trackSelectionParameters
                                    .buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                    .setOverrideForType(TrackSelectionOverride(track.group, track.indexInGroup))
                                    .build()
                            }
                        )
                    }
                    HorizontalDivider()
                }

                Text("Subtitles", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Off") },
                    trailingContent = {
                        if (textDisabled || subtitleTracks.none { it.isSelected }) {
                            Icon(Icons.Rounded.Check, contentDescription = "Selected")
                        }
                    },
                    modifier = Modifier.clickable {
                        player.trackSelectionParameters = player.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                            .build()
                    }
                )
                subtitleTracks.forEach { track ->
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text(track.label) },
                        trailingContent = {
                            if (!textDisabled && track.isSelected) Icon(Icons.Rounded.Check, contentDescription = "Selected")
                        },
                        modifier = Modifier.clickable {
                            player.trackSelectionParameters = player.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                .setOverrideForType(TrackSelectionOverride(track.group, track.indexInGroup))
                                .build()
                        }
                    )
                }

                HorizontalDivider()
                Text("Subtitle style (text tracks)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("Text size: ${(subtitleScale * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = subtitleScale,
                    onValueChange = viewModel::setSubtitleTextScale,
                    valueRange = 0.7f..1.6f
                )
                Text("Background opacity: ${(subtitleBgOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = subtitleBgOpacity,
                    onValueChange = viewModel::setSubtitleBackgroundOpacity,
                    valueRange = 0f..0.9f
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("white" to "White", "yellow" to "Yellow", "cyan" to "Cyan").forEach { (id, label) ->
                        FilterChip(
                            selected = subtitleColourName == id,
                            onClick = { viewModel.setSubtitleColour(id) },
                            label = { Text(label) },
                            shape = CircleShape
                        )
                    }
                }
                Text(
                    "Applies to text subtitles (SRT, VTT, ASS). Image tracks like Blu-ray PGS use embedded artwork.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showZoomSpeedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showZoomSpeedSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Playback options", style = MaterialTheme.typography.headlineSmall)

                Text("Zoom", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileZoomMode.entries.forEach { mode ->
                        FilterChip(
                            selected = zoomMode == mode,
                            onClick = { zoomMode = mode },
                            label = { Text(mode.label) },
                            shape = CircleShape
                        )
                    }
                }
                if (zoomMode == MobileZoomMode.MANUAL) {
                    Text("Manual zoom: ${(manualZoomScale * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = manualZoomScale,
                        onValueChange = { manualZoomScale = it },
                        valueRange = 1.0f..2.0f
                    )
                }

                HorizontalDivider()
                Text("Speed", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                        FilterChip(
                            selected = playbackSpeed == speed,
                            onClick = {
                                playbackSpeed = speed
                                player.setPlaybackSpeed(speed)
                            },
                            label = { Text("${speed}x") },
                            shape = CircleShape
                        )
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto-skip intros", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Automatically skip intro, recap, preview, and ad segments",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoSkipSegments,
                        onCheckedChange = viewModel::setAutoSkipSegments
                    )
                }

                if (item.chapters.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Chapters", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        item.chapters.forEach { chapter ->
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text(chapter.name) },
                                trailingContent = { Text(formatClock(chapter.startMs), style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.clickable {
                                    player.seekTo(chapter.startMs)
                                    positionMs = chapter.startMs
                                    showZoomSpeedSheet = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
