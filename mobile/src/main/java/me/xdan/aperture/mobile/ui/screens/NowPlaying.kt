package me.xdan.aperture.mobile.ui.screens

import android.os.SystemClock
import me.xdan.aperture.ui.theme.SeasonalSnowPopupHost
import me.xdan.aperture.ui.theme.seasonalSnowCap
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Replay30
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import me.xdan.aperture.mobile.ui.components.CompanionEmphasizedType
import me.xdan.aperture.mobile.ui.components.ExpressiveShapeMedallion
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.exp
import me.xdan.aperture.companion.protocol.CompanionCommand
import me.xdan.aperture.mobile.data.Library
import me.xdan.aperture.mobile.data.LibraryEntry
import me.xdan.aperture.mobile.data.LiveNowPlaying
import me.xdan.aperture.mobile.ui.components.Artwork
import me.xdan.aperture.mobile.ui.components.CompanionShapes
import me.xdan.aperture.mobile.ui.components.LocalDeviceNoun
import me.xdan.aperture.mobile.ui.theme.CompanionMotion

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
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCommand(CompanionCommand.SeekBy(-10_000))
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Back 10 seconds")
                    }
                    FilledIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCommand(CompanionCommand.TogglePlayback)
                        },
                        shapes = IconButtonDefaults.shapes()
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
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCommand(CompanionCommand.SeekBy(10_000))
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds")
                    }
                }
                LinearWavyProgressIndicator(
                    progress = { progress.fraction.coerceAtLeast(0f) },
                    amplitude = { waveAmplitude },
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
    onFavourite: ((Long, Boolean) -> Unit)? = null
) {
    val np = live.value
    val progress = rememberSmoothProgress(live)
    val haptics = LocalHapticFeedback.current
    val position = progress.positionMs.coerceAtLeast(0L)
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }

    val matchedMedia = remember(library, np.mediaId) {
        library?.items?.firstOrNull { it.id == np.mediaId }
    }
    val matchedEntry = remember(library, matchedMedia) {
        if (library != null && matchedMedia != null) library.entryFor(matchedMedia) else null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        SeasonalSnowPopupHost(flakeCount = 24) {
        Column(
            Modifier
                .fillMaxWidth()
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
                    LinearWavyProgressIndicator(
                        progress = { shownFraction },
                        amplitude = { sheetWaveAmp },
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
            }

            // 5-button primary transport row tuned for 344dp Fold5 cover widths
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SeekBy(-30_000))
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(Icons.Rounded.Replay30, contentDescription = "Back 30 seconds", modifier = Modifier.size(19.dp))
                }
                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SeekBy(-10_000))
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Rounded.Replay10, contentDescription = "Back 10 seconds", modifier = Modifier.size(22.dp))
                }
                var playPauseShed by remember { mutableIntStateOf(0) }
                FilledIconButton(
                    onClick = {
                        playPauseShed++
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.TogglePlayback)
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier
                        .size(width = 80.dp, height = 60.dp)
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
                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SeekBy(10_000))
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds", modifier = Modifier.size(22.dp))
                }
                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SeekBy(30_000))
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(Icons.Rounded.Forward30, contentDescription = "Forward 30 seconds", modifier = Modifier.size(19.dp))
                }
            }

            // secondary quick actions
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth()
            ) {
                var restartShed by remember { mutableIntStateOf(0) }
                FilledTonalButton(
                    onClick = {
                        restartShed++
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SeekTo(0L))
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.seasonalSnowCap(cornerInset = 14.dp, maxHeight = 3.8.dp, shedVersion = restartShed, seedBias = 73)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restart")
                }
                var introShed by remember { mutableIntStateOf(0) }
                FilledTonalButton(
                    onClick = {
                        introShed++
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.SeekBy(85_000L))
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.seasonalSnowCap(cornerInset = 14.dp, maxHeight = 3.8.dp, shedVersion = introShed, seedBias = 75)
                ) {
                    Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("+85s intro")
                }
                if (matchedMedia != null && onFavourite != null) {
                    val isFav = matchedMedia.isFavorite
                    var favShed by remember { mutableIntStateOf(0) }
                    FilledTonalButton(
                        onClick = {
                            favShed++
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFavourite(matchedMedia.id, !isFav)
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.seasonalSnowCap(cornerInset = 14.dp, maxHeight = 3.8.dp, shedVersion = favShed, seedBias = 77)
                    ) {
                        Icon(
                            if (isFav) Icons.Rounded.PlaylistAddCheck else Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isFav) "In My List" else "My List")
                    }
                }
                if (matchedEntry != null && onOpenDetails != null) {
                    var detailsShed by remember { mutableIntStateOf(0) }
                    FilledTonalButton(
                        onClick = {
                            detailsShed++
                            onDismiss()
                            onOpenDetails(matchedEntry)
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.seasonalSnowCap(cornerInset = 14.dp, maxHeight = 3.8.dp, shedVersion = detailsShed, seedBias = 79)
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Details")
                    }
                }
                if (np.hasNextEpisode) {
                    var nextShed by remember { mutableIntStateOf(0) }
                    FilledTonalButton(
                        onClick = {
                            nextShed++
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCommand(CompanionCommand.NextEpisode)
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.seasonalSnowCap(cornerInset = 14.dp, maxHeight = 3.8.dp, shedVersion = nextShed, seedBias = 81)
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Next episode")
                    }
                }
                var stopShed by remember { mutableIntStateOf(0) }
                OutlinedButton(
                    onClick = {
                        stopShed++
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCommand(CompanionCommand.Stop)
                        onDismiss()
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.seasonalSnowCap(cornerInset = 14.dp, maxHeight = 3.8.dp, shedVersion = stopShed, seedBias = 83)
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
}
