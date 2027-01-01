package me.xdan.aperture.mobile.ui.screens

import me.xdan.aperture.mobile.ui.components.LocalDeviceNoun
import me.xdan.aperture.ui.theme.SeasonalSnowPopupHost
import me.xdan.aperture.ui.theme.seasonalSnowCap
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Surface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import me.xdan.aperture.mobile.ui.components.CompanionEmphasizedType
import me.xdan.aperture.mobile.ui.components.bentoGroupShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.xdan.aperture.companion.protocol.CompanionMedia
import me.xdan.aperture.mobile.data.LibraryEntry
import me.xdan.aperture.mobile.data.ShowGroup
import me.xdan.aperture.mobile.data.episodeLabel
import me.xdan.aperture.mobile.data.isInProgress
import me.xdan.aperture.mobile.data.progressFraction
import me.xdan.aperture.mobile.ui.components.Artwork
import me.xdan.aperture.mobile.ui.components.CompanionShapes
import me.xdan.aperture.mobile.ui.components.DotSeparatedRow
import me.xdan.aperture.mobile.ui.theme.CompanionMotion
import me.xdan.aperture.mobile.ui.theme.rememberCompanionHaptics
import me.xdan.aperture.ui.theme.tokens.ApertureCornerRadius
import me.xdan.aperture.ui.theme.tokens.connectedSegmentCorners

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsSheet(
    entry: LibraryEntry,
    canControlTv: Boolean,
    /** A Discover title: Download (a favourite on the server) instead of Play */
    isDiscover: Boolean = false,
    isThisDeviceMode: Boolean = false,
    onDismiss: () -> Unit,
    onPlay: (CompanionMedia, fromStart: Boolean) -> Unit,
    onFavourite: (CompanionMedia, Boolean) -> Unit,
    onPlayLocally: ((CompanionMedia, fromStart: Boolean) -> Unit)? = null
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = entry is LibraryEntry.Show),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        SeasonalSnowPopupHost(flakeCount = 24) {
            when (entry) {
                is LibraryEntry.Movie -> MovieDetails(entry.media, canControlTv, isDiscover, isThisDeviceMode, onPlay, onFavourite, onPlayLocally)
                is LibraryEntry.Show -> ShowDetails(entry.group, canControlTv, isThisDeviceMode, onPlay, onFavourite, onPlayLocally)
            }
        }
    }
}

@Composable
private fun Backdrop(path: String?, poster: String?, title: String, logoPath: String? = null) {
    val showLogo = !logoPath.isNullOrBlank()
    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(CompanionShapes.hero)
            .seasonalSnowCap(cornerInset = 20.dp, maxHeight = 4.6.dp, seedBias = title.hashCode(), catchChance = 0.54f)
    ) {
        Artwork(path ?: poster, size = "w780", contentDescription = title, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f))
        Box(
            Modifier.matchParentSize().background(
                if (showLogo) {
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.40f to Color.Black.copy(alpha = 0.28f),
                        1.0f to Color.Black.copy(alpha = 0.84f)
                    )
                } else {
                    Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f))
                }
            )
        )
        if (showLogo) {
            me.xdan.aperture.mobile.ui.components.TitleLogo(
                logoPathOrUrl = logoPath,
                title = title,
                maxHeight = 64.dp,
                maxWidth = 260.dp,
                alignment = Alignment.BottomStart,
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                fallback = {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayActions(
    media: CompanionMedia,
    canControlTv: Boolean,
    onPlay: (CompanionMedia, Boolean) -> Unit,
    favourite: Boolean,
    onFavourite: (Boolean) -> Unit,
    playLabel: String = if (media.isInProgress) "Resume" else "Play on ${LocalDeviceNoun.current}"
) {
    val haptics = rememberCompanionHaptics()
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (media.isInProgress) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                var playShed by remember { mutableIntStateOf(0) }
                Button(
                    onClick = {
                        playShed++
                        haptics.press()
                        onPlay(media, false)
                    },
                    enabled = canControlTv,
                    modifier = Modifier
                        .weight(1f)
                        .height(ButtonDefaults.MediumContainerHeight)
                        .seasonalSnowCap(cornerInset = 16.dp, maxHeight = 4.8.dp, shedVersion = playShed, seedBias = 21),
                    shapes = ButtonDefaults.shapes(
                        shape = connectedSegmentCorners(
                            index = 0,
                            count = 2,
                            outer = ApertureCornerRadius.segmentedOuter,
                            inner = ApertureCornerRadius.connectedInner
                        ),
                        pressedShape = CircleShape
                    ),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.MediumIconSize))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        playLabel,
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                var replayShed by remember { mutableIntStateOf(0) }
                Button(
                    onClick = {
                        replayShed++
                        haptics.press()
                        onPlay(media, true)
                    },
                    enabled = canControlTv,
                    modifier = Modifier
                        .size(ButtonDefaults.MediumContainerHeight)
                        .seasonalSnowCap(cornerInset = 10.dp, maxHeight = 4.2.dp, shedVersion = replayShed, seedBias = 25),
                    shapes = ButtonDefaults.shapes(
                        shape = connectedSegmentCorners(
                            index = 1,
                            count = 2,
                            outer = ApertureCornerRadius.segmentedOuter,
                            inner = ApertureCornerRadius.connectedInner
                        ),
                        pressedShape = CircleShape
                    ),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        Icons.Rounded.Replay,
                        contentDescription = "Restart",
                        modifier = Modifier.size(ButtonDefaults.MediumIconSize)
                    )
                }
            }
        } else {
            // M3 Expressive medium button: the primary action on this sheet
            var playShed by remember { mutableIntStateOf(0) }
            Button(
                onClick = {
                    playShed++
                    haptics.press()
                    onPlay(media, false)
                },
                enabled = canControlTv,
                modifier = Modifier
                    .weight(1f)
                    .height(ButtonDefaults.MediumContainerHeight)
                    .seasonalSnowCap(cornerInset = 16.dp, maxHeight = 4.8.dp, shedVersion = playShed, seedBias = 21),
                shapes = ButtonDefaults.shapes(),
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.MediumIconSize))
                Spacer(Modifier.width(8.dp))
                Text(
                    playLabel,
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        FilledTonalIconToggleButton(
            checked = favourite,
            onCheckedChange = {
                haptics.toggle(it)
                onFavourite(it)
            },
            enabled = canControlTv,
            shapes = IconButtonDefaults.toggleableShapes(),
            modifier = Modifier.size(IconButtonDefaults.mediumContainerSize())
        ) {
            AnimatedContent(
                targetState = favourite,
                transitionSpec = {
                    (fadeIn(CompanionMotion.brandFastEffects()) + scaleIn(initialScale = 0.7f)) togetherWith
                        (fadeOut(CompanionMotion.brandFastEffects()) + scaleOut(targetScale = 0.7f))
                },
                label = "favToggle"
            ) { fav ->
                Icon(
                    if (fav) Icons.Rounded.PlaylistAddCheck else Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = if (fav) "Remove from My List" else "Add to My List"
                )
            }
        }
    }
}

/**
 * Discover's one action: favouriting a title is what asks the server to download it, as on the
 * TV. Once requested it reads Requested; selecting it again cancels.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DownloadAction(media: CompanionMedia, canControlTv: Boolean, onRequest: (Boolean) -> Unit) {
    val requested = media.isFavorite
    val haptics = rememberCompanionHaptics()
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (requested) {
            var cancelShed by remember { mutableIntStateOf(0) }
            OutlinedButton(
                onClick = {
                    cancelShed++
                    haptics.toggle(false)
                    onRequest(false)
                },
                enabled = canControlTv,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ButtonDefaults.MediumContainerHeight)
                    .seasonalSnowCap(cornerInset = 16.dp, maxHeight = 4.8.dp, shedVersion = cancelShed, seedBias = 29)
            ) {
                Icon(Icons.Rounded.DownloadDone, contentDescription = null, modifier = Modifier.size(ButtonDefaults.MediumIconSize))
                Spacer(Modifier.width(8.dp))
                Text("Requested · Tap to cancel", style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight))
            }
        } else {
            var downloadShed by remember { mutableIntStateOf(0) }
            Button(
                onClick = {
                    downloadShed++
                    haptics.toggle(true)
                    onRequest(true)
                },
                enabled = canControlTv,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ButtonDefaults.MediumContainerHeight)
                    .seasonalSnowCap(cornerInset = 16.dp, maxHeight = 4.8.dp, shedVersion = downloadShed, seedBias = 31)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(ButtonDefaults.MediumIconSize))
                Spacer(Modifier.width(8.dp))
                Text("Download", style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight))
            }
        }
    }
}

@Composable
private fun MovieDetails(
    media: CompanionMedia,
    canControlTv: Boolean,
    isDiscover: Boolean,
    isThisDeviceMode: Boolean,
    onPlay: (CompanionMedia, Boolean) -> Unit,
    onFavourite: (CompanionMedia, Boolean) -> Unit,
    onPlayLocally: ((CompanionMedia, Boolean) -> Unit)? = null
) {
    Column(
        Modifier.navigationBarsPadding().padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Backdrop(media.backdropPath, media.posterPath, media.title, media.logoPath)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (media.logoPath.isNullOrBlank()) {
                Text(media.title, style = CompanionEmphasizedType.headlineEmphasized)
            }
            DotSeparatedRow(listOfNotNull(media.year?.toString(), media.durationMs?.let(::formatRuntime), sourceLabel(media.source)))
        }
        if (media.isInProgress) {
            LinearWavyProgressIndicator(
                progress = { media.progressFraction },
                waveSpeed = 0.dp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
        }
        if (isDiscover) DownloadAction(media, canControlTv) { onFavourite(media, it) }
        else {
            val primaryPlay = if (isThisDeviceMode && onPlayLocally != null) onPlayLocally else onPlay
            val primaryLabel = if (isThisDeviceMode) (if (media.isInProgress) "Resume" else "Play") else (if (media.isInProgress) "Resume" else "Play on ${LocalDeviceNoun.current}")
            PlayActions(media, if (isThisDeviceMode) onPlayLocally != null else canControlTv, primaryPlay, media.isFavorite, { onFavourite(media, it) }, playLabel = primaryLabel)
            if (!isThisDeviceMode && onPlayLocally != null && media.source == me.xdan.aperture.companion.protocol.MediaSource.JELLYFIN) {
                OutlinedButton(
                    onClick = { onPlayLocally(media, false) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Play on this device")
                }
            }
        }
        media.overview?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun ShowDetails(
    show: ShowGroup,
    canControlTv: Boolean,
    isThisDeviceMode: Boolean,
    onPlay: (CompanionMedia, Boolean) -> Unit,
    onFavourite: (CompanionMedia, Boolean) -> Unit,
    onPlayLocally: ((CompanionMedia, Boolean) -> Unit)? = null
) {
    val seasons = show.seasons
    val nextUp = show.nextUp
    var selectedSeason by remember(show.title) { mutableIntStateOf(nextUp.seasonNumber ?: seasons.keys.first()) }
    LazyColumn(Modifier.navigationBarsPadding()) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Backdrop(show.backdropPath, show.posterPath, show.title, show.logoPath)
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (show.logoPath.isNullOrBlank()) {
                        Text(show.title, style = CompanionEmphasizedType.headlineEmphasized)
                    }
                    DotSeparatedRow(
                        listOfNotNull(
                            show.year?.toString(),
                            "${seasons.size} season${if (seasons.size == 1) "" else "s"}",
                            "${show.episodes.size} episodes",
                            sourceLabel(show.representative.source)
                        )
                    )
                }
                val primaryPlay = if (isThisDeviceMode && onPlayLocally != null) onPlayLocally else onPlay
                PlayActions(
                    media = nextUp,
                    canControlTv = if (isThisDeviceMode) onPlayLocally != null else canControlTv,
                    onPlay = primaryPlay,
                    favourite = show.isFavorite,
                    onFavourite = { fav -> onFavourite(show.representative, fav) },
                    playLabel = buildString {
                        append(if (nextUp.isInProgress) "Resume " else "Play ")
                        append(nextUp.episodeLabel?.replace(" · ", "") ?: "")
                    }.trim()
                )
                if (!isThisDeviceMode && onPlayLocally != null && nextUp.source == me.xdan.aperture.companion.protocol.MediaSource.JELLYFIN) {
                    OutlinedButton(
                        onClick = { onPlayLocally(nextUp, false) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Play on this device")
                    }
                }
                show.overview?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                if (seasons.size > 1) {
                    val haptics = rememberCompanionHaptics()
                    val seasonKeys = remember(seasons) { seasons.keys.toList() }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        itemsIndexed(seasonKeys, key = { _, season -> season }) { index, season ->
                            val isSelected = season == selectedSeason
                            var seasonShed by remember { mutableIntStateOf(0) }
                            val segShape = connectedSegmentCorners(
                                index = index,
                                count = seasonKeys.size,
                                outer = ApertureCornerRadius.segmentedOuter,
                                inner = ApertureCornerRadius.connectedInner
                            )
                            Surface(
                                onClick = {
                                    seasonShed++
                                    haptics.tick()
                                    selectedSeason = season
                                },
                                shape = if (isSelected) CircleShape else segShape,
                                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .height(40.dp)
                                    .seasonalSnowCap(
                                        cornerInset = 8.dp,
                                        maxHeight = 3.8.dp,
                                        shedVersion = seasonShed,
                                        seedBias = season + 91,
                                        topOffset = 4.dp,
                                    )
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 18.dp)
                                ) {
                                    Text(
                                        text = if (season == 0) "Specials" else "Season $season",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        val seasonEpisodes = seasons[selectedSeason].orEmpty()
        itemsIndexed(seasonEpisodes, key = { _, ep -> ep.id }) { index, episode ->
            EpisodeRow(
                episode = episode,
                index = index,
                count = seasonEpisodes.size,
                canControlTv = canControlTv,
                onPlay = onPlay,
            )
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun EpisodeRow(
    episode: CompanionMedia,
    index: Int,
    count: Int,
    canControlTv: Boolean,
    onPlay: (CompanionMedia, Boolean) -> Unit,
) {
    val shape = bentoGroupShape(index = index, count = count, outer = 22.dp, inner = 6.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 1.dp)
            .clip(shape)
            .clickable(enabled = canControlTv) { onPlay(episode, false) },
    ) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
                Box(Modifier.width(120.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp))) {
                    Artwork(episode.stillPath ?: episode.backdropPath, size = "w300", modifier = Modifier.matchParentSize())
                    if (episode.isInProgress) {
                        LinearWavyProgressIndicator(
                            progress = { episode.progressFraction },
                            waveSpeed = 0.dp,
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(6.dp)
                        )
                    }
                }
            },
            overlineContent = { episode.episodeLabel?.let { Text(it) } },
            headlineContent = {
                Text(
                    episode.episodeTitle ?: "Episode ${episode.episodeNumber ?: ""}",
                    style = CompanionEmphasizedType.titleMediumEmphasized,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            supportingContent = {
                when {
                    episode.completed -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Watched")
                    }
                    episode.durationMs?.let(::formatRuntime) != null -> Text(formatRuntime(episode.durationMs!!)!!)
                }
            },
            trailingContent = {
                androidx.compose.material3.IconButton(onClick = { onPlay(episode, false) }, enabled = canControlTv) {
                    Icon(Icons.Rounded.Cast, contentDescription = "Play on ${LocalDeviceNoun.current}")
                }
            },
        )
    }
}

fun formatRuntime(ms: Long): String? {
    val minutes = ms / 60_000
    if (minutes < 1) return null
    return if (minutes >= 60) "${minutes / 60}h ${minutes % 60}m" else "${minutes}m"
}

fun formatClock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/** "From Jellyfin" for a server title; local titles need no label */
internal fun sourceLabel(source: String): String? =
    "From Jellyfin".takeIf { source == me.xdan.aperture.companion.protocol.MediaSource.JELLYFIN }
