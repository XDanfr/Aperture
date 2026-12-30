package me.xdan.aperture.ui.screen.onboarding

import org.koin.compose.viewmodel.koinViewModel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalWindowInfo
import org.jetbrains.compose.resources.painterResource
import me.xdan.aperture.resources.Res
import me.xdan.aperture.resources.ic_banner_foreground
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.delay
import me.xdan.aperture.data.remote.api.TmdbApi
import me.xdan.aperture.domain.repository.LibraryPreparationProgress
import me.xdan.aperture.domain.repository.LibraryPreparationStage
import me.xdan.aperture.ui.screen.settings.AmbientSettingsDialog
import me.xdan.aperture.domain.model.AmbientSettings
import me.xdan.aperture.domain.model.AmbientModeType
import me.xdan.aperture.ui.component.expressive.ExpressiveFilledButton
import me.xdan.aperture.ui.component.expressive.ExpressiveOutlinedButton
import me.xdan.aperture.ui.theme.ApertureThemeOptions
import me.xdan.aperture.ui.component.ThemePickerDialog
import androidx.compose.material3.LinearWavyProgressIndicator
import me.xdan.aperture.ui.component.expressive.ExpressiveFilledButton
import me.xdan.aperture.ui.component.expressive.ExpressiveOutlinedButton
import me.xdan.aperture.ui.theme.ApertureTheme

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun OnboardingScreen(
    progress: LibraryPreparationProgress,
    onStartPreparation: () -> Unit,
    onSkip: () -> Unit,
    onComplete: () -> Unit,
    rescanMode: Boolean = false,
    onRescanComplete: () -> Unit = onComplete,
    selectedThemeId: String = "purple",
    onSelectTheme: (String) -> Unit = {},
    ambientSettings: AmbientSettings = AmbientSettings(),
    onSaveAmbient: (AmbientSettings) -> Unit = {},
    onLearn: () -> Unit = onComplete
) {
    var showThemePicker by remember { mutableStateOf(false) }
    var showAmbientSettings by remember { mutableStateOf(false) }
    var showCompanionPairing by remember { mutableStateOf(false) }
    // where this install's media is; asked before any permission so Jellyfin-only setups never see one.
    var mediaSource by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<MediaSourceChoice?>(null) }
    var showJellyfin by remember { mutableStateOf(false) }
    val jellyfinViewModel: me.xdan.aperture.ui.screen.jellyfin.JellyfinViewModel = org.koin.compose.viewmodel.koinViewModel()
    val jellyfinAccount by jellyfinViewModel.account.collectAsState()
    val jellyfinSetup by jellyfinViewModel.setup.collectAsState()
    val jellyfinMode by jellyfinViewModel.libraryMode.collectAsState()
    val jellyfinSync by jellyfinViewModel.syncState.collectAsState()
    val jellyfinArtwork by jellyfinViewModel.artworkProgress.collectAsState()
    val startedAt = remember { System.currentTimeMillis() }
    // signed in and a mode chosen: the server's library is syncing and its artwork downloading
    val jellyfinReady = !rescanMode && mediaSource != null && mediaSource != MediaSourceChoice.DEVICE &&
        jellyfinAccount != null && jellyfinSetup == null && jellyfinMode.usesJellyfin
    val serverProgress = jellyfinPreparation(jellyfinSync, jellyfinArtwork, startedAt)
    // what the panel shows: this device, the server, or both together
    val shownProgress = when {
        !jellyfinReady -> progress
        jellyfinMode.usesLocal -> combinedPreparation(progress, serverProgress)
        else -> serverProgress
    }
    val retry: () -> Unit = {
        if (jellyfinReady) jellyfinViewModel.syncNow()
        if (!jellyfinReady || jellyfinMode.usesLocal) onStartPreparation()
    }
    val companionRequester = remember { FocusRequester() }
    val companionViewModel: me.xdan.aperture.ui.screen.companion.CompanionViewModel = org.koin.compose.viewmodel.koinViewModel()
    val pairedPhones by companionViewModel.hub.pairedPhones.collectAsState()
    val themeRequester = remember { FocusRequester() }
    val ambientRequester = remember { FocusRequester() }
    var pendingFocus by remember { mutableStateOf<FocusRequester?>(null) }
    val windowInfo = LocalWindowInfo.current
    LaunchedEffect(pendingFocus, windowInfo.isWindowFocused) {
        if (!windowInfo.isWindowFocused) return@LaunchedEffect
        val requester = pendingFocus ?: return@LaunchedEffect
        androidx.compose.runtime.withFrameNanos { }
        androidx.compose.runtime.withFrameNanos { }
        requester.requestFocus()
        pendingFocus = null
    }
    val libraryAccess = me.xdan.aperture.ui.platform.rememberLibraryAccess()
    val hasLibraryAccess = libraryAccess.isGranted
    var rescanHasStarted by remember(rescanMode) { mutableStateOf(!rescanMode) }

    LaunchedEffect(hasLibraryAccess) {
        if (hasLibraryAccess) onStartPreparation()
    }

    LaunchedEffect(progress.stage) {
        if (rescanMode && progress.stage in setOf(
                LibraryPreparationStage.DISCOVERING,
                LibraryPreparationStage.MATCHING
            )) {
            rescanHasStarted = true
        }
        if (rescanMode && progress.stage == LibraryPreparationStage.COMPLETE) {
            if (rescanMode && !rescanHasStarted) return@LaunchedEffect
            delay(700)
            onRescanComplete()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val jellyfinOnly = jellyfinReady && !jellyfinMode.usesLocal
        if (rescanMode || hasLibraryAccess || jellyfinOnly) {
            PosterBackground(shownProgress.posterPaths)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.68f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
            if (rescanMode) {
                PreparationPanel(
                    progress = progress,
                    onRetry = onStartPreparation,
                    onSkip = onSkip,
                    onComplete = onComplete,
                    onLearn = onLearn,
                    rescanMode = true,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(ApertureTheme.spacing.large).align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.large),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PreparationPanel(
                        progress = shownProgress,
                        onRetry = retry,
                        onSkip = onSkip,
                        onComplete = onComplete,
                        onLearn = onLearn,
                        source = when {
                            !jellyfinReady -> PreparationSource.DEVICE
                            jellyfinMode.usesLocal -> PreparationSource.BOTH
                            else -> PreparationSource.JELLYFIN
                        },
                        focusEnabled = !showThemePicker && !showAmbientSettings && !showCompanionPairing && !showJellyfin,
                        modifier = Modifier.weight(1.5f).heightIn(max = 480.dp)
                    )
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = ApertureTheme.shapes.dialog,
                        colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f), contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Column(
                            Modifier.padding(ApertureTheme.spacing.large),
                            verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.medium)
                        ) {
                            Text("Customise Aperture", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "Choose your theme, what to show while Aperture is idle, and optionally pair your phone. You can change these later in Settings.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ExpressiveOutlinedButton(
                                onClick = { showThemePicker = true },
                                height = 60.dp,
                                modifier = Modifier.fillMaxWidth().focusRequester(themeRequester)
                            ) {
                                Column {
                                    Text("Theme")
                                    Text(
                                        me.xdan.aperture.ui.theme.apertureThemeLabel(selectedThemeId),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            ExpressiveOutlinedButton(
                                onClick = { showAmbientSettings = true },
                                height = 60.dp,
                                modifier = Modifier.fillMaxWidth().focusRequester(ambientRequester)
                            ) {
                                Column {
                                    Text("Ambient mode")
                                    Text(
                                        (if (ambientSettings.mode == AmbientModeType.CINEMATIC) "Cinematic" else "Poster wall") +
                                            if (ambientSettings.showClock) " · Clock on" else " · Clock off",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            ExpressiveOutlinedButton(
                                onClick = { showCompanionPairing = true },
                                height = 60.dp,
                                modifier = Modifier.fillMaxWidth().focusRequester(companionRequester)
                            ) {
                                Column {
                                    Text("Pair a phone")
                                    Text(
                                        when (pairedPhones.size) {
                                            0 -> "Optional · Browse and control from Aperture Companion"
                                            1 -> "${pairedPhones.first().name} paired"
                                            else -> "${pairedPhones.size} phones paired"
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (mediaSource == null) {
            MediaSourcePanel(
                onChoose = { choice ->
                    mediaSource = choice
                    if (choice != MediaSourceChoice.DEVICE) showJellyfin = true
                },
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (mediaSource == MediaSourceChoice.DEVICE || jellyfinMode == me.xdan.aperture.domain.model.LibraryMode.HYBRID) {
            PermissionPanel(
                explanation = libraryAccess.explanation,
                actionLabel = libraryAccess.actionLabel,
                onGrantPermission = libraryAccess.request,
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (!showJellyfin) {
            // backed out of signing in: choose again
            LaunchedEffect(Unit) { mediaSource = null }
        }
    }
    if (showJellyfin) {
        me.xdan.aperture.ui.screen.jellyfin.JellyfinDialog(
            jellyfinViewModel,
            onDismiss = { showJellyfin = false },
            showPreparing = false
        )
    }
    // signed in and a mode chosen: the dialog closes, and this screen shows the library download
    // with the same customising options as a local setup
    LaunchedEffect(jellyfinReady) {
        if (jellyfinReady) showJellyfin = false
    }
    if (showThemePicker) {
        ThemePickerDialog(
            selectedThemeId = selectedThemeId,
            onSelect = onSelectTheme,
            onDismiss = {
                showThemePicker = false
                pendingFocus = themeRequester
            }
        )
    }
    if (showCompanionPairing) {
        me.xdan.aperture.ui.screen.companion.CompanionPairingDialog(
            onDismiss = {
                showCompanionPairing = false
                pendingFocus = companionRequester
            }
        )
    }
    if (showAmbientSettings) {
        AmbientSettingsDialog(
            initial = ambientSettings,
            onSave = {
                onSaveAmbient(it)
                showAmbientSettings = false
                pendingFocus = ambientRequester
            },
            onDismiss = {
                showAmbientSettings = false
                pendingFocus = ambientRequester
            }
        )
    }

}

enum class MediaSourceChoice { DEVICE, JELLYFIN, BOTH }

@Composable
private fun MediaSourcePanel(onChoose: (MediaSourceChoice) -> Unit, modifier: Modifier = Modifier) {
    val first = remember { FocusRequester() }
    val windowInfo = LocalWindowInfo.current
    LaunchedEffect(windowInfo.isWindowFocused) {
        if (!windowInfo.isWindowFocused) return@LaunchedEffect
        repeat(30) {
            androidx.compose.runtime.withFrameNanos { }
            if (runCatching { first.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
        }
    }
    Surface(
        colors = SurfaceDefaults.colors(containerColor = Color.Black.copy(alpha = 0.72f), contentColor = MaterialTheme.colorScheme.onSurface),
        shape = ApertureTheme.shapes.dialog,
        modifier = modifier.width(620.dp)
    ) {
        Column(Modifier.padding(ApertureTheme.spacing.huge)) {
            Text("Where's your media?", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(ApertureTheme.spacing.small))
            Text(
                "You can change this later in Settings.",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(ApertureTheme.spacing.large))
            listOf(
                Triple(MediaSourceChoice.DEVICE, "On this device", "Videos stored on this device or a drive connected to it"),
                Triple(MediaSourceChoice.JELLYFIN, "On a Jellyfin server", "Browse and play a Jellyfin library"),
                Triple(MediaSourceChoice.BOTH, "Both", "A Jellyfin library alongside this device's videos")
            ).forEachIndexed { index, (choice, title, body) ->
                androidx.tv.material3.ListItem(
                    selected = false,
                    onClick = { onChoose(choice) },
                    headlineContent = { Text(title) },
                    supportingContent = { Text(body) },
                    modifier = if (index == 0) Modifier.focusRequester(first) else Modifier
                )
                Spacer(Modifier.height(ApertureTheme.spacing.extraSmall))
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PermissionPanel(
    explanation: String,
    actionLabel: String,
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        colors = SurfaceDefaults.colors(containerColor = Color.Black.copy(alpha = 0.72f), contentColor = MaterialTheme.colorScheme.onSurface),
        shape = ApertureTheme.shapes.dialog,
        modifier = modifier.width(540.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(ApertureTheme.spacing.huge)
        ) {
            androidx.compose.material3.Icon(
                painter = painterResource(Res.drawable.ic_banner_foreground),
                contentDescription = null,
                modifier = Modifier.size(160.dp),
                tint = Color.Unspecified
            )
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(40.dp))
            ExpressiveFilledButton(
                onClick = onGrantPermission,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(actionLabel)
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PreparationPanel(
    progress: LibraryPreparationProgress,
    onRetry: () -> Unit,
    onSkip: () -> Unit,
    onComplete: () -> Unit,
    onLearn: () -> Unit,
    rescanMode: Boolean = false,
    focusEnabled: Boolean = true,
    source: PreparationSource = PreparationSource.DEVICE,
    modifier: Modifier = Modifier
) {
    val isDiscovering = progress.stage == LibraryPreparationStage.IDLE ||
        progress.stage == LibraryPreparationStage.DISCOVERING
    val isMatching = progress.stage == LibraryPreparationStage.MATCHING
    val isError = progress.stage == LibraryPreparationStage.ERROR
    val isComplete = progress.stage == LibraryPreparationStage.COMPLETE

    val skipFocusRequester = remember { FocusRequester() }
    // focus starts on Skip once the window has focus and nothing is on top. One early try isn't
    // enough: after a Jellyfin sign-in this panel appears while the sign-in dialog is still
    // closing, and that request went nowhere, leaving nothing focused. Only the first landing
    // counts, so closing the theme picker later still returns to its own button
    val windowInfo = androidx.compose.ui.platform.LocalWindowInfo.current
    var focusedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(focusEnabled, windowInfo.isWindowFocused) {
        if (rescanMode || focusedOnce || !focusEnabled || !windowInfo.isWindowFocused) return@LaunchedEffect
        repeat(30) {
            androidx.compose.runtime.withFrameNanos { }
            if (runCatching { skipFocusRequester.requestFocus() }.getOrDefault(false)) {
                focusedOnce = true
                return@LaunchedEffect
            }
        }
    }

    Surface(
        colors = SurfaceDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        shape = ApertureTheme.shapes.dialog,
        modifier = modifier.width(620.dp)
    ) {
        Column(modifier = Modifier.padding(ApertureTheme.spacing.large).verticalScroll(rememberScrollState())) {
            Text(
                text = when {
                    isError -> "We hit a snag"
                    isComplete -> if (rescanMode) "Rescan complete" else "Your library is ready"
                    isDiscovering && source == PreparationSource.JELLYFIN -> "Reading your library"
                    isDiscovering -> if (rescanMode) "Scanning your library" else "Finding your media"
                    else -> "Building your library"
                },
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(ApertureTheme.spacing.small))
            Text(
                text = when {
                    isError -> progress.errorMessage ?: "Aperture could not finish matching metadata."
                    isComplete && progress.errorMessage != null -> if (rescanMode) "The library was updated, but some titles could not be matched yet." else "Your library is ready, but some titles could not be matched yet. Aperture can retry them later."
                    isComplete -> "Everything we found has been added."
                    source == PreparationSource.JELLYFIN && isDiscovering -> "Fetching the titles on your Jellyfin server…"
                    source == PreparationSource.JELLYFIN -> "Downloading posters and backgrounds from Jellyfin and picking each title's colours. You can skip and let this continue in the background."
                    source == PreparationSource.BOTH && isDiscovering -> "Scanning local storage and fetching your Jellyfin library…"
                    source == PreparationSource.BOTH -> "Matching your files with TMDB and downloading your Jellyfin artwork. You can skip and let this continue in the background."
                    isDiscovering -> "Scanning local storage before matching titles with TMDB…"
                    else -> "Matching artwork and information with TMDB. You can skip and let this continue in the background."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.74f)
            )

            Spacer(Modifier.height(ApertureTheme.spacing.large))
            ProgressLabel(
                label = "Total progress",
                value = if (isDiscovering) "Scanning" else "${progress.completedItems} / ${progress.totalItems}"
            )
            Spacer(Modifier.height(ApertureTheme.spacing.small))
            if (isDiscovering) {
                LinearWavyProgressIndicator(
                    color = ApertureTheme.colorScheme.primary,
                    trackColor = ApertureTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LinearWavyProgressIndicator(
                    progress = { progress.totalProgress.coerceIn(0f, 1f) },
                    color = ApertureTheme.colorScheme.primary,
                    trackColor = ApertureTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(ApertureTheme.spacing.medium))
            ProgressLabel(
                label = progress.currentTitle ?: if (isComplete) "Finished" else "Current title",
                value = if (progress.currentTitle == null) "" else "${(progress.currentItemProgress * 100).toInt()}%",
                showLoading = isMatching && !isComplete
            )
            Spacer(Modifier.height(ApertureTheme.spacing.small))
            if (isMatching && !isComplete) {
                LinearWavyProgressIndicator(
                    color = ApertureTheme.colorScheme.primary,
                    trackColor = ApertureTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LinearWavyProgressIndicator(
                    progress = { progress.currentItemProgress.coerceIn(0f, 1f) },
                    color = ApertureTheme.colorScheme.primary,
                    trackColor = ApertureTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(ApertureTheme.spacing.huge))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End
            ) {
                if (isError) {
                    ExpressiveOutlinedButton(onClick = onRetry) { Text("Try again") }
                    Spacer(Modifier.width(ApertureTheme.spacing.medium))
                }
                if (!rescanMode) {
                    if (isComplete) {
                        ExpressiveOutlinedButton(onClick = onLearn) { Text("Learn Aperture") }
                        Spacer(Modifier.width(ApertureTheme.spacing.small))
                    }
                    ExpressiveFilledButton(
                        onClick = if (isComplete) onComplete else onSkip,
                        modifier = Modifier.focusRequester(skipFocusRequester)
                    ) { Text(if (isComplete) "Get started" else "Skip") }
                }
            }
        }
    }
}

@Composable
private fun ProgressLabel(label: String, value: String, showLoading: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(ApertureTheme.spacing.small))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun PosterBackground(posterPaths: List<String>) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(130.dp),
        modifier = Modifier.fillMaxSize().alpha(0.55f),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = false
    ) {
        items(posterPaths.takeLast(24), key = { it }) { posterPath ->
            var visible by remember(posterPath) { mutableStateOf(false) }
            LaunchedEffect(posterPath) { visible = true }
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(durationMillis = 650))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalPlatformContext.current)
                        .data(if (posterPath.startsWith("http")) posterPath else TmdbApi.IMAGE_BASE_URL + "w342" + posterPath)
                        .crossfade(100) // Coil 2's crossfade(true) duration
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(195.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
        }
    }
}

/** where the library being prepared comes from, for the panel's wording */
internal enum class PreparationSource { DEVICE, JELLYFIN, BOTH }

/**
 * A Jellyfin library's preparation as the onboarding panel shows it: reading the library while it
 * syncs, then a title count while artwork downloads. Only runs since [since] count, so an earlier
 * download doesn't read as done
 */
internal fun jellyfinPreparation(
    sync: me.xdan.aperture.data.jellyfin.JellyfinLibraryWatcher.State,
    artwork: me.xdan.aperture.data.jellyfin.JellyfinArtworkCache.Progress,
    since: Long
): LibraryPreparationProgress {
    val finished = !artwork.running && (artwork.finishedAt ?: 0L) >= since
    return when {
        sync is me.xdan.aperture.data.jellyfin.JellyfinLibraryWatcher.State.Failed && !artwork.running && !finished ->
            LibraryPreparationProgress(stage = LibraryPreparationStage.ERROR, errorMessage = "Couldn't reach the server: ${sync.message}")
        finished -> LibraryPreparationProgress(
            stage = LibraryPreparationStage.COMPLETE,
            totalItems = artwork.total,
            completedItems = artwork.total,
            currentItemProgress = 1f,
            posterPaths = artwork.recentPosters
        )
        artwork.running -> LibraryPreparationProgress(
            stage = LibraryPreparationStage.MATCHING,
            totalItems = artwork.total,
            completedItems = artwork.done,
            currentTitle = artwork.currentTitle,
            currentItemProgress = 0f,
            posterPaths = artwork.recentPosters
        )
        else -> LibraryPreparationProgress(stage = LibraryPreparationStage.DISCOVERING)
    }
}

/** this device's scan and the server's download as one: ready only when both are */
internal fun combinedPreparation(local: LibraryPreparationProgress, server: LibraryPreparationProgress): LibraryPreparationProgress {
    val stages = setOf(local.stage, server.stage)
    val stage = when {
        LibraryPreparationStage.ERROR in stages -> LibraryPreparationStage.ERROR
        stages == setOf(LibraryPreparationStage.COMPLETE) -> LibraryPreparationStage.COMPLETE
        LibraryPreparationStage.MATCHING in stages || LibraryPreparationStage.COMPLETE in stages -> LibraryPreparationStage.MATCHING
        else -> LibraryPreparationStage.DISCOVERING
    }
    val active = if (local.stage == LibraryPreparationStage.MATCHING) local else server
    return LibraryPreparationProgress(
        stage = stage,
        totalItems = local.totalItems + server.totalItems,
        completedItems = local.completedItems + server.completedItems,
        currentTitle = active.currentTitle,
        currentItemProgress = active.currentItemProgress,
        posterPaths = (local.posterPaths + server.posterPaths).takeLast(24),
        errorMessage = local.errorMessage ?: server.errorMessage
    )
}
