package me.xdan.aperture.mobile.ui.screens

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.runtime.produceState
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Replay30
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SubtitlesOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.exp
import me.xdan.aperture.companion.protocol.CompanionCommand
import me.xdan.aperture.companion.protocol.CompanionTrack
import me.xdan.aperture.mobile.data.Library
import me.xdan.aperture.mobile.data.LibraryEntry
import me.xdan.aperture.mobile.data.LiveNowPlaying
import me.xdan.aperture.mobile.ui.components.Artwork
import androidx.compose.ui.graphics.ImageBitmap
import me.xdan.aperture.companion.protocol.CompanionChapter
import me.xdan.aperture.companion.protocol.NowPlaying
import me.xdan.aperture.mobile.ui.components.CompanionEmphasizedType
import me.xdan.aperture.ui.component.SplitWaveProgress
import me.xdan.aperture.mobile.ui.components.CompanionShapes
import me.xdan.aperture.mobile.ui.components.ExpressiveShapeMedallion
import me.xdan.aperture.mobile.ui.components.LocalDeviceNoun
import me.xdan.aperture.mobile.ui.components.bentoGroupShape
import me.xdan.aperture.mobile.ui.theme.CompanionMotion
import me.xdan.aperture.ui.theme.SeasonalSnowPopupHost
import me.xdan.aperture.ui.theme.seasonalSnowCap

/**
 * tactile Material 3 Expressive squish on press: subtly compresses vertically while widening
 * horizontally with fast spatial spring physics, pairing with expressive shape morphing
 */
private fun Modifier.expressiveSquish(
    interactionSource: MutableInteractionSource,
    pressedScaleX: Float = 1.06f,
    pressedScaleY: Float = 0.89f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleX by animateFloatAsState(
        targetValue = if (pressed) pressedScaleX else 1f,
        animationSpec = CompanionMotion.brandFastSpatial(),
        label = "squishX",
    )
    val scaleY by animateFloatAsState(
        targetValue = if (pressed) pressedScaleY else 1f,
        animationSpec = CompanionMotion.brandFastSpatial(),
        label = "squishY",
    )
    graphicsLayer {
        this.scaleX = scaleX
        this.scaleY = scaleY
    }
}

private enum class NowPlayingPopup { SUBTITLES, AUDIO, VOLUME }

/**
 * playback progress, updated every frame between TV updates
 * [fraction] eases towards the real position so seeks glide instead of jumping
 */
@Stable
private class SmoothProgress {
    var positionMs by mutableLongStateOf(-1L)
    var fraction by mutableFloatStateOf(-1f)
}

/** time constant of the easing; steady playback trails by about this much, invisibly */
private const val PROGRESS_EASE_MS = 140f

@Composable
private fun rememberSmoothProgress(live: LiveNowPlaying): SmoothProgress {
    val progress = remember { SmoothProgress() }
    val current = rememberUpdatedState(live)
    LaunchedEffect(Unit) {
        var lastFrame = 0L
        while (true) {
            val snapshot = current.value
            var settled = false
            withFrameMillis { frame ->
                val position = snapshot.positionAt(SystemClock.elapsedRealtime())
                if (progress.positionMs < 0 || position / 1000 != progress.positionMs / 1000) progress.positionMs = position
                val duration = snapshot.value.durationMs
                val target = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
                val dt = if (lastFrame == 0L) 0L else frame - lastFrame
                lastFrame = frame
                val from = progress.fraction
                progress.fraction = if (from < 0f) target else from + (target - from) * (1f - exp(-dt / PROGRESS_EASE_MS))
                settled = !snapshot.value.isPlaying && abs(target - progress.fraction) < 0.0005f
                if (settled) progress.fraction = target
            }
            if (settled) {
                // paused and caught up: sleep until the TV reports something new
                snapshotFlow { current.value }.first { it !== snapshot }
                lastFrame = 0L
            }
        }
    }
    return progress
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NowPlayingBar(
    live: LiveNowPlaying,
    onExpand: () -> Unit,
    onCommand: (CompanionCommand) -> Unit,
    modifier: Modifier = Modifier
) {
    val np = live.value
    val progress = rememberSmoothProgress(live)
    val haptics = LocalHapticFeedback.current
    val waveAmplitude by animateFloatAsState(
        targetValue = if (np.isPlaying && !np.isBuffering) 1f else 0f,
        animationSpec = CompanionMotion.brandEffects(),
        label = "waveAmp"
    )
    val position = progress.positionMs.coerceAtLeast(0L)
    val timeText = if (np.durationMs > 0) "${formatClock(position)} / ${formatClock(np.durationMs)}" else null

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 4.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
            modifier = modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .seasonalSnowCap(cornerInset = 22.dp, maxHeight = 6.2.dp, seedBias = 61, catchChance = 0.68f)
        ) {
            Column(Modifier.clickable(onClick = onExpand)) {
                Row(
                    Modifier.padding(start = 8.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Artwork(
                            np.posterPath,
                            size = "w154",
                            modifier = Modifier.size(width = 44.dp, height = 62.dp).clip(RoundedCornerShape(10.dp))
                        )
                        if (np.isBuffering) {
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                LoadingIndicator(Modifier.size(22.dp))
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            np.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = listOfNotNull(
                            np.subtitle ?: "Playing on ${LocalDeviceNoun.current}",
                            timeText
                        ).joinToString("  ·  ")
                        Text(
                            meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val back10Int = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCommand(CompanionCommand.SeekBy(-10_000))
                        },
                        interactionSource = back10Int,
                        modifier = Modifier.size(40.dp).expressiveSquish(back10Int)
                    ) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Back 10 seconds")
                    }
                    val playMiniInt = remember { MutableInteractionSource() }
                    FilledIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCommand(CompanionCommand.TogglePlayback)
                        },
                        shapes = IconButtonDefaults.shapes(),
                        interactionSource = playMiniInt,
                        modifier = Modifier.expressiveSquish(playMiniInt, pressedScaleX = 1.08f, pressedScaleY = 0.88f)
                    ) {
                        AnimatedContent(
                            targetState = np.isPlaying,
                            transitionSpec = {
                                (fadeIn(CompanionMotion.brandFastEffects()) + scaleIn(initialScale = 0.75f)) togetherWith
                                    (fadeOut(CompanionMotion.brandFastEffects()) + scaleOut(targetScale = 0.75f))
                            },
                            label = "playPauseMini"
                        ) { playing ->
                            Icon(
                                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play"
                            )
                        }
                    }
                    val fwd10Int = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCommand(CompanionCommand.SeekBy(10_000))
                        },
                        interactionSource = fwd10Int,
                        modifier = Modifier.size(40.dp).expressiveSquish(fwd10Int)
                    ) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds")
                    }
                }
                SplitWaveProgress(
                    progress = { progress.fraction.coerceAtLeast(0f) },
                    wavy = np.isPlaying && !np.isBuffering,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    splits = np.splitFractions(),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 10.dp, top = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun NowPlayingSheet(
    live: LiveNowPlaying,
    library: Library? = null,
    onDismiss: () -> Unit,
    onCommand: (CompanionCommand) -> Unit,
    onOpenDetails: ((LibraryEntry) -> Unit)? = null,
    onFavourite: ((Long, Boolean) -> Unit)? = null,
    loadFrame: suspend (Long) -> ImageBitmap? = { null },
) {
    val np = live.value
    val progress = rememberSmoothProgress(live)
    val haptics = LocalHapticFeedback.current
    val position = progress.positionMs.coerceAtLeast(0L)
    var showChapters by remember { mutableStateOf(false) }
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }
    var activePopup by remember { mutableStateOf<NowPlayingPopup?>(null) }

    val matchedMedia = remember(library, np.mediaId) {
        library?.items?.firstOrNull { it.id == np.mediaId }
    }
    val matchedEntry = remember(library, matchedMedia) {
        if (library != null && matchedMedia != null) library.entryFor(matchedMedia) else null
    }
    val selectedSub = remember(np.subtitleTracks) { np.subtitleTracks.firstOrNull { it.selected } }
    val selectedAudio = remember(np.audioTracks) { np.audioTracks.firstOrNull { it.selected } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        SeasonalSnowPopupHost(flakeCount = 24) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // backdrop artwork with status badge
            Box(
                Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(CompanionShapes.hero)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .seasonalSnowCap(cornerInset = 20.dp, maxHeight = 4.6.dp, seedBias = 67, catchChance = 0.54f)
            ) {
                Artwork(np.backdropPath ?: np.posterPath, size = "w780", modifier = Modifier.matchParentSize())
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.42f to Color.Black.copy(alpha = if (!np.logoPath.isNullOrBlank()) 0.30f else 0f),
                                1.0f to Color.Black.copy(alpha = if (!np.logoPath.isNullOrBlank()) 0.84f else 0.55f)
                            )
                        )
                )
                if (!np.logoPath.isNullOrBlank()) {
                    me.xdan.aperture.mobile.ui.components.TitleLogo(
                        logoPathOrUrl = np.logoPath,
                        title = np.title,
                        maxHeight = 56.dp,
                        maxWidth = 220.dp,
                        alignment = Alignment.BottomStart,
                        modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                        fallback = {}
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    contentColor = Color.White,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (np.isBuffering) {
                            LoadingIndicator(Modifier.size(16.dp), color = Color.White)
                        }
                        Text(
                            when {
                                np.isBuffering -> "Buffering…"
                                np.isPlaying -> "Playing"
                                else -> "Paused"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // title & device pill
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ExpressiveShapeMedallion(
                            shape = MaterialShapes.Sunny.toShape(),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            size = 18.dp,
                            spinSlowly = np.isPlaying && !np.isBuffering,
                        ) {}
                        Text(
                            "Playing on your ${LocalDeviceNoun.current}",
                            style = CompanionEmphasizedType.labelEmphasized,
                        )
                    }
                }
                Text(
                    np.title,
                    style = CompanionEmphasizedType.headlineSmallEmphasized,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                np.subtitle?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // scrubber with live delta while dragging
            val duration = np.durationMs.coerceAtLeast(1)
            val displayMs = if (scrubbing) (scrubValue * duration).toLong() else position
            val remainingMs = (np.durationMs - displayMs).coerceAtLeast(0L)
            Column(Modifier.widthIn(max = 540.dp)) {
                if (scrubbing) {
                    val deltaSec = (displayMs - position) / 1000L
                    val deltaText = if (deltaSec >= 0) "+${formatClock(deltaSec * 1000L)}" else "-${formatClock(-deltaSec * 1000L)}"
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Text(
                                "${formatClock(displayMs)}  ($deltaText)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                val sheetWaveAmp by animateFloatAsState(
                    targetValue = if (np.isPlaying && !np.isBuffering && !scrubbing) 1f else 0f,
                    animationSpec = CompanionMotion.brandEffects(),
                    label = "sheetWaveAmp",
                )
                val shownFraction = if (scrubbing) scrubValue else progress.fraction.coerceIn(0f, 1f)
                var barWidthPx by remember { mutableFloatStateOf(1f) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                        .pointerInput(np.durationMs > 0) {
                            if (np.durationMs <= 0) return@pointerInput
                            detectTapGestures { offset ->
                                val f = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCommand(CompanionCommand.SeekTo((f * duration).toLong()))
                                progress.fraction = f
                            }
                        }
                        .pointerInput(np.durationMs > 0) {
                            if (np.durationMs <= 0) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    scrubbing = true
                                    scrubValue = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    scrubValue = (change.position.x / barWidthPx).coerceIn(0f, 1f)
                                },
                                onDragEnd = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCommand(CompanionCommand.SeekTo((scrubValue * duration).toLong()))
                                    progress.fraction = scrubValue
                                    scrubbing = false
                                },
                                onDragCancel = { scrubbing = false },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    SplitWaveProgress(
                        progress = { shownFraction },
                        wavy = np.isPlaying && !np.isBuffering && !scrubbing,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        splits = np.splitFractions(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        formatClock(displayMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.weight(1f))
                    if (np.durationMs > 0) {
                        Text(
                            "-${formatClock(remainingMs)}  ·  ${formatClock(np.durationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                np.chapters.chapterAt(displayMs)?.let { chapter ->
                    ChapterChip(name = chapter.name, onClick = { showChapters = true })
                }
            }

            np.skipLabel?.let { label ->
                val skipInt = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SkipSegment)
                    },
                    shapes = ButtonDefaults.shapes(),
                    interactionSource = skipInt,
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                    modifier = Modifier.expressiveSquish(skipInt, pressedScaleX = 1.05f, pressedScaleY = 0.90f)
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(label, style = CompanionEmphasizedType.titleMediumEmphasized)
                }
            }

            // 5-button primary transport row with tactile M3 Expressive spring squish
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val r30Int = remember { MutableInteractionSource() }
                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SeekBy(-30_000))
                    },
                    shapes = IconButtonDefaults.shapes(),
                    interactionSource = r30Int,
                    modifier = Modifier.size(38.dp).expressiveSquish(r30Int)
                ) {
                    Icon(Icons.Rounded.Replay30, contentDescription = "Back 30 seconds", modifier = Modifier.size(19.dp))
                }
                val r10Int = remember { MutableInteractionSource() }
                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SeekBy(-10_000))
                    },
                    shapes = IconButtonDefaults.shapes(),
                    interactionSource = r10Int,
                    modifier = Modifier.size(44.dp).expressiveSquish(r10Int)
                ) {
                    Icon(Icons.Rounded.Replay10, contentDescription = "Back 10 seconds", modifier = Modifier.size(22.dp))
                }
                var playPauseShed by remember { mutableIntStateOf(0) }
                val playSheetInt = remember { MutableInteractionSource() }
                FilledIconButton(
                    onClick = {
                        playPauseShed++
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.TogglePlayback)
                    },
                    shapes = IconButtonDefaults.shapes(),
                    interactionSource = playSheetInt,
                    modifier = Modifier
                        .size(width = 80.dp, height = 60.dp)
                        .expressiveSquish(playSheetInt, pressedScaleX = 1.09f, pressedScaleY = 0.87f)
                        .seasonalSnowCap(cornerInset = 18.dp, maxHeight = 4.4.dp, shedVersion = playPauseShed, seedBias = 71, catchChance = 0.62f)
                ) {
                    AnimatedContent(
                        targetState = np.isPlaying,
                        transitionSpec = {
                            (fadeIn(CompanionMotion.brandFastEffects()) + scaleIn(initialScale = 0.75f)) togetherWith
                                (fadeOut(CompanionMotion.brandFastEffects()) + scaleOut(targetScale = 0.75f))
                        },
                        label = "playPauseSheet"
                    ) { playing ->
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) "Pause" else "Play",
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                val f10Int = remember { MutableInteractionSource() }
                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SeekBy(10_000))
                    },
                    shapes = IconButtonDefaults.shapes(),
                    interactionSource = f10Int,
                    modifier = Modifier.size(44.dp).expressiveSquish(f10Int)
                ) {
                    Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds", modifier = Modifier.size(22.dp))
                }
                val f30Int = remember { MutableInteractionSource() }
                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SeekBy(30_000))
                    },
                    shapes = IconButtonDefaults.shapes(),
                    interactionSource = f30Int,
                    modifier = Modifier.size(38.dp).expressiveSquish(f30Int)
                ) {
                    Icon(Icons.Rounded.Forward30, contentDescription = "Forward 30 seconds", modifier = Modifier.size(19.dp))
                }
            }

            // playback controls strip: Subtitles, Audio, Volume popups
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth()
            ) {
                val subInt = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activePopup = NowPlayingPopup.SUBTITLES
                    },
                    shapes = ButtonDefaults.shapes(),
                    interactionSource = subInt,
                    modifier = Modifier.weight(1f).expressiveSquish(subInt, pressedScaleX = 1.04f, pressedScaleY = 0.91f)
                ) {
                    Icon(
                        if (selectedSub != null) Icons.Rounded.Subtitles else Icons.Rounded.SubtitlesOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        selectedSub?.language?.uppercase() ?: "Subs",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val audioInt = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activePopup = NowPlayingPopup.AUDIO
                    },
                    shapes = ButtonDefaults.shapes(),
                    interactionSource = audioInt,
                    modifier = Modifier.weight(1f).expressiveSquish(audioInt, pressedScaleX = 1.04f, pressedScaleY = 0.91f)
                ) {
                    Icon(Icons.Rounded.Audiotrack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        selectedAudio?.language?.uppercase() ?: "Audio",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val volInt = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activePopup = NowPlayingPopup.VOLUME
                    },
                    shapes = ButtonDefaults.shapes(),
                    interactionSource = volInt,
                    modifier = Modifier.weight(1f).expressiveSquish(volInt, pressedScaleX = 1.04f, pressedScaleY = 0.91f)
                ) {
                    Icon(
                        if (np.isMuted || np.volume <= 0.01f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (np.isMuted) "Muted" else "${(np.volume * 100).toInt()}%",
                        maxLines = 1,
                    )
                }
            }

            // secondary quick actions with expressive squish
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth()
            ) {
                var restartShed by remember { mutableIntStateOf(0) }
                val restartInt = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = {
                        restartShed++
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SeekTo(0L))
                    },
                    shapes = ButtonDefaults.shapes(),
                    interactionSource = restartInt,
                    modifier = Modifier
                        .expressiveSquish(restartInt, pressedScaleX = 1.04f, pressedScaleY = 0.91f)
                        .seasonalSnowCap(cornerInset = 14.dp, maxHeight = 3.8.dp, shedVersion = restartShed, seedBias = 73)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restart")
                }
                var introShed by remember { mutableIntStateOf(0) }
                val introInt = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = {
                        introShed++
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SeekBy(85_000L))
                    },
                    shapes = ButtonDefaults.shapes(),
                    interactionSource = introInt,
                    modifier = Modifier
                        .expressiveSquish(introInt, pressedScaleX = 1.04f, pressedScaleY = 0.91f)
                        .seasonalSnowCap(cornerInset = 14.dp, maxHeight = 3.8.dp, shedVersion = introShed, seedBias = 75)
                ) {
                    Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("+85s intro")
                }
                if (matchedMedia != null && onFavourite != null) {
                    val isFav = matchedMedia.isFavorite
                    var favShed by remember { mutableIntStateOf(0) }
                    val favInt = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            favShed++
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFavourite(matchedMedia.id, !isFav)
                        },
                        shapes = ButtonDefaults.shapes(),
                        interactionSource = favInt,
                        modifier = Modifier
                            .expressiveSquish(favInt, pressedScaleX = 1.04f, pressedScaleY = 0.91f)
                            .seasonalSnowCap(cornerInset = 14.dp, maxHeight = 3.8.dp, shedVersion = favShed, seedBias = 77)
                    ) {
                        Icon(
                            if (isFav) Icons.AutoMirrored.Rounded.PlaylistAddCheck else Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isFav) "In My List" else "My List")
                    }
                }
                if (matchedEntry != null && onOpenDetails != null) {
                    var detailsShed by remember { mutableIntStateOf(0) }
                    val detailsInt = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            detailsShed++
                            onDismiss()
                            onOpenDetails(matchedEntry)
                        },
                        shapes = ButtonDefaults.shapes(),
                        interactionSource = detailsInt,
                        modifier = Modifier
                            .expressiveSquish(detailsInt, pressedScaleX = 1.04f, pressedScaleY = 0.91f)
                            .seasonalSnowCap(cornerInset = 14.dp, maxHeight = 3.8.dp, shedVersion = detailsShed, seedBias = 79)
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Details")
                    }
                }
                if (np.hasNextEpisode) {
                    var nextShed by remember { mutableIntStateOf(0) }
                    val nextInt = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            nextShed++
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCommand(CompanionCommand.NextEpisode)
                        },
                        shapes = ButtonDefaults.shapes(),
                        interactionSource = nextInt,
                        modifier = Modifier
                            .expressiveSquish(nextInt, pressedScaleX = 1.04f, pressedScaleY = 0.91f)
                            .seasonalSnowCap(cornerInset = 14.dp, maxHeight = 3.8.dp, shedVersion = nextShed, seedBias = 81)
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Next episode")
                    }
                }
                var stopShed by remember { mutableIntStateOf(0) }
                val stopInt = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = {
                        stopShed++
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.Stop)
                        onDismiss()
                    },
                    shapes = ButtonDefaults.shapes(),
                    interactionSource = stopInt,
                    modifier = Modifier
                        .expressiveSquish(stopInt, pressedScaleX = 1.04f, pressedScaleY = 0.91f)
                        .seasonalSnowCap(cornerInset = 14.dp, maxHeight = 3.8.dp, shedVersion = stopShed, seedBias = 83)
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Stop")
                }
            }

            Spacer(Modifier.height(4.dp))
        }
        }
    }

    // popups for Subtitles (tracks + sync), Audio tracks, and Volume
    when (activePopup) {
        NowPlayingPopup.SUBTITLES -> SubtitlesControlSheet(
            tracks = np.subtitleTracks,
            subtitleDelayMs = np.subtitleDelayMs,
            onSelectTrack = { trackId -> onCommand(CompanionCommand.SelectSubtitleTrack(trackId)) },
            onAdjustDelay = { delta -> onCommand(CompanionCommand.AdjustSubtitleDelay(delta)) },
            onResetDelay = { onCommand(CompanionCommand.ResetSubtitleDelay) },
            onDismiss = { activePopup = null },
        )
        NowPlayingPopup.AUDIO -> AudioTrackControlSheet(
            tracks = np.audioTracks,
            onSelectTrack = { trackId ->
                onCommand(CompanionCommand.SelectAudioTrack(trackId))
                activePopup = null
            },
            onDismiss = { activePopup = null },
        )
        NowPlayingPopup.VOLUME -> VolumeControlSheet(
            volume = np.volume,
            isMuted = np.isMuted,
            onSetVolume = { v -> onCommand(CompanionCommand.SetVolume(v)) },
            onToggleMute = { onCommand(CompanionCommand.ToggleMute) },
            onDismiss = { activePopup = null },
        )
        null -> Unit
    }

    if (showChapters && np.chapters.isNotEmpty()) {
        ChaptersSheet(
            chapters = np.chapters,
            current = np.chapters.chapterAt(position),
            loadFrame = loadFrame,
            onPick = { chapter ->
                onCommand(CompanionCommand.SeekTo(chapter.startMs))
                progress.fraction = if (np.durationMs > 0) chapter.startMs.toFloat() / np.durationMs else progress.fraction
                showChapters = false
            },
            onDismiss = { showChapters = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SubtitlesControlSheet(
    tracks: List<CompanionTrack>,
    subtitleDelayMs: Long,
    onSelectTrack: (String?) -> Unit,
    onAdjustDelay: (Long) -> Unit,
    onResetDelay: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hasSelected = tracks.any { it.selected }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExpressiveShapeMedallion(
                    shape = MaterialShapes.Cookie6Sided.toShape(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    size = 42.dp,
                ) {
                    Icon(Icons.Rounded.Subtitles, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text("Subtitles", style = CompanionEmphasizedType.titleEmphasized)
                    Text(
                        tracks.firstOrNull { it.selected }?.label ?: "Off",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // subtitle sync bento card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Subtitle sync", style = CompanionEmphasizedType.titleMediumEmphasized)
                        Text(
                            formatSubtitleDelay(subtitleDelayMs),
                            style = CompanionEmphasizedType.labelEmphasized,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val earlierInt = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAdjustDelay(-100L)
                            },
                            shapes = ButtonDefaults.shapes(),
                            interactionSource = earlierInt,
                            modifier = Modifier.weight(1f).expressiveSquish(earlierInt, 1.04f, 0.91f),
                        ) {
                            Icon(Icons.Rounded.FastRewind, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("-0.1s", maxLines = 1)
                        }
                        val resetInt = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onResetDelay()
                            },
                            shapes = ButtonDefaults.shapes(),
                            interactionSource = resetInt,
                            modifier = Modifier.weight(0.9f).expressiveSquish(resetInt, 1.04f, 0.91f),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset sync", modifier = Modifier.size(16.dp))
                        }
                        val laterInt = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAdjustDelay(100L)
                            },
                            shapes = ButtonDefaults.shapes(),
                            interactionSource = laterInt,
                            modifier = Modifier.weight(1f).expressiveSquish(laterInt, 1.04f, 0.91f),
                        ) {
                            Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("+0.1s", maxLines = 1)
                        }
                    }
                }
            }

            // track list
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                val total = tracks.size + 1
                item(key = "sub-off") {
                    TrackChoiceRow(
                        label = "Off",
                        subtitle = null,
                        selected = !hasSelected,
                        shape = bentoGroupShape(0, total, outer = 22.dp, inner = 6.dp),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTrack(null)
                        },
                    )
                }
                itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
                    TrackChoiceRow(
                        label = track.label,
                        subtitle = track.language?.uppercase(),
                        selected = track.selected,
                        shape = bentoGroupShape(idx + 1, total, outer = 22.dp, inner = 6.dp),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTrack(track.id)
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AudioTrackControlSheet(
    tracks: List<CompanionTrack>,
    onSelectTrack: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExpressiveShapeMedallion(
                    shape = MaterialShapes.SoftBurst.toShape(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    size = 42.dp,
                ) {
                    Icon(Icons.Rounded.Audiotrack, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text("Audio track", style = CompanionEmphasizedType.titleEmphasized)
                    Text(
                        tracks.firstOrNull { it.selected }?.label ?: "Default",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (tracks.isEmpty()) {
                Text(
                    "No selectable audio tracks reported for this title.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
                        TrackChoiceRow(
                            label = track.label,
                            subtitle = track.language?.uppercase(),
                            selected = track.selected,
                            shape = bentoGroupShape(idx, tracks.size, outer = 22.dp, inner = 6.dp),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTrack(track.id)
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VolumeControlSheet(
    volume: Float,
    isMuted: Boolean,
    onSetVolume: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var sliderValue by remember(volume, isMuted) { mutableFloatStateOf(if (isMuted) 0f else volume.coerceIn(0f, 1f)) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ExpressiveShapeMedallion(
                        shape = MaterialShapes.Clover4Leaf.toShape(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        size = 42.dp,
                    ) {
                        Icon(
                            if (isMuted || sliderValue <= 0.01f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text("Volume", style = CompanionEmphasizedType.titleEmphasized)
                        Text(
                            if (isMuted) "Muted" else "${(sliderValue * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                val muteInt = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleMute()
                    },
                    shapes = ButtonDefaults.shapes(),
                    interactionSource = muteInt,
                    modifier = Modifier.expressiveSquish(muteInt, 1.05f, 0.90f),
                ) {
                    Text(if (isMuted) "Unmute" else "Mute")
                }
            }

            Slider(
                value = sliderValue,
                onValueChange = { next ->
                    sliderValue = next
                    onSetVolume(next)
                },
                valueRange = 0f..1f,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** the chapter playing now, with an arrow that opens the list of them (as on YouTube) */
@Composable
private fun ChapterChip(name: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, style = MaterialTheme.typography.titleSmall)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Chapters", modifier = Modifier.size(20.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChaptersSheet(
    chapters: List<CompanionChapter>,
    current: CompanionChapter?,
    loadFrame: suspend (Long) -> ImageBitmap?,
    onPick: (CompanionChapter) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Text("Chapters", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        LazyColumn(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            items(chapters, key = { it.startMs }) { chapter ->
                ChapterRow(chapter, isCurrent = chapter == current, loadFrame = loadFrame, onClick = { onPick(chapter) })
            }
        }
    }
}

@Composable
internal fun ChapterRow(chapter: CompanionChapter, isCurrent: Boolean, loadFrame: suspend (Long) -> ImageBitmap?, onClick: () -> Unit) {
    // A frame a few seconds in: the very first one is often black
    val thumbnail by produceState<ImageBitmap?>(null, chapter.startMs) {
        value = loadFrame(chapter.startMs + minOf(5_000L, (chapter.endMs - chapter.startMs) / 4))
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp).clip(MaterialTheme.shapes.large)
            .background(if (isCurrent) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(width = 112.dp, height = 63.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            thumbnail?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()) }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                chapter.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
            )
            Text(
                formatClock(chapter.startMs),
                style = MaterialTheme.typography.labelLarge,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TrackChoiceRow(
    label: String,
    subtitle: String?,
    selected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().expressiveSquish(interaction, 1.02f, 0.95f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = if (selected) CompanionEmphasizedType.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank() && !label.equals(subtitle, ignoreCase = true)) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = "Selected", modifier = Modifier.size(20.dp))
            }
        }
    }
}

private fun formatSubtitleDelay(delayMs: Long): String = when {
    delayMs == 0L -> "0 ms"
    abs(delayMs) < 1_000L -> String.format(Locale.getDefault(), "%+d ms", delayMs)
    else -> String.format(Locale.getDefault(), "%+.1f s", delayMs / 1_000f)
}

/** the TV's segment starts and ends as fractions of the runtime, for the split progress bar */
internal fun NowPlaying.splitFractions(): List<Float> =
    if (durationMs <= 0) emptyList()
    else chapters.drop(1).map { it.startMs.toFloat() / durationMs }.filter { it > 0f && it < 1f }

internal fun List<CompanionChapter>.chapterAt(positionMs: Long): CompanionChapter? =
    lastOrNull { positionMs >= it.startMs } ?: firstOrNull()
