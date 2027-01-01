package me.xdan.aperture.ui.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Button
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import androidx.tv.material3.textInputFocusTracking
import kotlinx.coroutines.delay
import me.xdan.aperture.data.local.entity.MediaEntity
import me.xdan.aperture.data.subtitles.OpenSubtitlesSessionState
import me.xdan.aperture.data.update.UpdateCheckState
import me.xdan.aperture.domain.repository.MediaFolder
import me.xdan.aperture.platform.AppBuild
import me.xdan.aperture.ui.component.expressive.ExpressiveFilledButton
import me.xdan.aperture.ui.component.expressive.ExpressiveOutlinedButton
import me.xdan.aperture.ui.component.expressive.ExpressiveSlider
import me.xdan.aperture.ui.platform.Dialog
import me.xdan.aperture.ui.theme.ApertureTheme
import me.xdan.aperture.ui.theme.tokens.segmentedItemShape
import kotlin.math.roundToInt

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun MediaFoldersDialog(
    folders: List<MediaFolder>,
    message: String?,
    pickerAvailable: Boolean,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val addFocusRequester = remember { FocusRequester() }
    val doneFocusRequester = remember { FocusRequester() }

    LaunchedEffect(pickerAvailable) {
        delay(80)
        runCatching {
            if (pickerAvailable) addFocusRequester.requestFocus() else doneFocusRequester.requestFocus()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.width(760.dp),
                shape = ApertureTheme.shapes.dialog,
                colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(ApertureTheme.spacing.huge)) {
                    Text("Media folders", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(ApertureTheme.spacing.small))
                    Text(
                        "Choose folders on USB drives or other storage. Aperture keeps read access after a restart.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    )
                    if (!pickerAvailable) {
                        Spacer(Modifier.height(ApertureTheme.spacing.medium))
                        Text(
                            "This device does not include Android's system folder picker. Aperture will still scan any USB media that Android adds to its media library.",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (message != null) {
                        Spacer(Modifier.height(ApertureTheme.spacing.medium))
                        Text(message, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(ApertureTheme.spacing.large))

                    if (folders.isEmpty()) {
                        Text(
                            "No extra folders selected. Internal media scanning still works as before.",
                            modifier = Modifier.padding(vertical = ApertureTheme.spacing.large),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 330.dp),
                            verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.small)
                        ) {
                            items(folders, key = { it.uri }) { folder ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = SurfaceDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.width(500.dp)) {
                                            Text(folder.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                if (folder.isAvailable) "Available" else "Drive unavailable",
                                                color = if (folder.isAvailable) {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                                                } else {
                                                    MaterialTheme.colorScheme.error
                                                }
                                            )
                                        }
                                        ExpressiveOutlinedButton(onClick = { onRemove(folder.uri) }) {
                                            Text("Remove")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(ApertureTheme.spacing.large))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.medium)
                    ) {
                        ExpressiveFilledButton(
                            onClick = onAdd,
                            enabled = pickerAvailable,
                            modifier = Modifier.focusRequester(addFocusRequester)
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                            Spacer(Modifier.width(ApertureTheme.spacing.small))
                            Text("Add folder")
                        }
                        ExpressiveOutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.focusRequester(doneFocusRequester)
                        ) { Text("Done") }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EnginePickerDialog(
    selectedEngine: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val firstRequester = remember { FocusRequester() }
    val options = remember {
        listOf(
            "auto" to ("Auto (Recommended)" to "Automatically switch to software if hardware fails."),
            "exoplayer" to ("Stable (ExoPlayer)" to "Force the standard Media3 player engine."),
            "compatibility" to ("Compatibility (Experimental)" to "Force software-based decoding for problematic files.")
        )
    }
    LaunchedEffect(Unit) { delay(80); runCatching { firstRequester.requestFocus() } }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = ApertureTheme.shapes.dialog) {
            Column(
                Modifier.width(560.dp).padding(ApertureTheme.spacing.large),
                verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.medium)
            ) {
                Text("Playback Engine", style = MaterialTheme.typography.headlineSmall)
                Text("Choose how videos are decoded. 'Auto' will use hardware when possible.")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    options.forEachIndexed { index, (mode, copy) ->
                        val shape = segmentedItemShape(index, options.size)
                        Surface(
                            onClick = { onSelect(mode) },
                            modifier = Modifier.fillMaxWidth().then(
                                if (index == 0) Modifier.focusRequester(firstRequester) else Modifier
                            ),
                            shape = ClickableSurfaceDefaults.shape(shape),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (mode == selectedEngine) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else ApertureTheme.colorScheme.surfaceContainer,
                                contentColor = if (mode == selectedEngine) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else ApertureTheme.colorScheme.onSurface
                            )
                        ) {
                            Column(Modifier.padding(18.dp)) {
                                Text(copy.first, style = MaterialTheme.typography.titleMedium)
                                Text(copy.second, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                ExpressiveOutlinedButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Cancel") }
            }
        }
    }
}

@Composable
internal fun ShowLayoutDialog(
    selectedMode: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val firstRequester = remember { FocusRequester() }
    val options = remember {
        listOf(
            "grouped" to ("Grouped shows" to "One poster per show; choose a season and episode in its popup."),
            "episodes" to ("Episode rows" to "The current layout, with every season and episode shown on the page.")
        )
    }
    LaunchedEffect(Unit) { delay(80); runCatching { firstRequester.requestFocus() } }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = ApertureTheme.shapes.dialog) {
            Column(
                Modifier.width(560.dp).padding(ApertureTheme.spacing.large),
                verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.medium)
            ) {
                Text("TV show layout", style = MaterialTheme.typography.headlineSmall)
                Text("You can switch layouts without rescanning your library.")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    options.forEachIndexed { index, (mode, copy) ->
                        val shape = segmentedItemShape(index, options.size)
                        Surface(
                            onClick = { onSelect(mode) },
                            modifier = Modifier.fillMaxWidth().then(
                                if (index == 0) Modifier.focusRequester(firstRequester) else Modifier
                            ),
                            shape = ClickableSurfaceDefaults.shape(shape),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (mode == selectedMode) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else ApertureTheme.colorScheme.surfaceContainer,
                                contentColor = if (mode == selectedMode) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else ApertureTheme.colorScheme.onSurface
                            )
                        ) {
                            Column(Modifier.padding(18.dp)) {
                                Text(copy.first, style = MaterialTheme.typography.titleMedium)
                                Text(copy.second, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                ExpressiveOutlinedButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Cancel") }
            }
        }
    }
}

@Composable
internal fun HiddenMediaDialog(
    media: List<MediaEntity>,
    onUnhide: (Long) -> Unit,
    onDismiss: () -> Unit,
    title: String = "Hidden Media",
    explanation: String = "Hidden titles stay out of Home, Search, Movies, Shows and My List.",
    emptyText: String = "Nothing is hidden.",
    actionLabel: String = "Unhide"
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.width(660.dp).height(560.dp),
            shape = ApertureTheme.shapes.dialog
        ) {
            Column(Modifier.padding(ApertureTheme.spacing.huge)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Text(explanation)
                Spacer(Modifier.height(ApertureTheme.spacing.medium))
                if (media.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(emptyText)
                    }
                } else {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.small)) {
                        items(media, key = { it.id }) { item ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = ApertureTheme.spacing.small),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                ExpressiveFilledButton(onClick = { onUnhide(item.id) }) { Text(actionLabel) }
                            }
                        }
                    }
                }
                ExpressiveOutlinedButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Done") }
            }
        }
    }
}

@Composable
internal fun OpenSubtitlesAccountDialog(
    state: OpenSubtitlesSessionState,
    onLogin: (String, String) -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val usernameFocusRequester = remember { FocusRequester() }
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(state) {
        delay(80)
        runCatching {
            if (state is OpenSubtitlesSessionState.SignedIn) {
                closeFocusRequester.requestFocus()
            } else {
                usernameFocusRequester.requestFocus()
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = ApertureTheme.shapes.dialog) {
            Column(Modifier.width(560.dp).padding(ApertureTheme.spacing.huge)) {
                Text("OpenSubtitles.com", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(ApertureTheme.spacing.small))
                Text(
                    "Sign in with your OpenSubtitles.com account to search and download subtitles. Aperture stores the 24-hour session token, never your password.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                )
                Spacer(Modifier.height(ApertureTheme.spacing.large))

                when (state) {
                    is OpenSubtitlesSessionState.SignedIn -> {
                        Text("Signed in as ${state.username}")
                    }
                    else -> {
                        androidx.compose.material3.OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { androidx.compose.material3.Text("Username") },
                            singleLine = true,
                            enabled = state != OpenSubtitlesSessionState.SigningIn,
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                cursorColor = MaterialTheme.colorScheme.primary,
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(usernameFocusRequester)
                                .textInputFocusTracking()
                        )
                        Spacer(Modifier.height(ApertureTheme.spacing.medium))
                        androidx.compose.material3.OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { androidx.compose.material3.Text("Password") },
                            singleLine = true,
                            enabled = state != OpenSubtitlesSessionState.SigningIn,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().textInputFocusTracking(),
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                cursorColor = MaterialTheme.colorScheme.primary,
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                        )
                        if (state is OpenSubtitlesSessionState.Error) {
                            Spacer(Modifier.height(ApertureTheme.spacing.small))
                            Text(state.message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                Spacer(Modifier.height(ApertureTheme.spacing.large))
                Row(
                    Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.medium)
                ) {
                    ExpressiveOutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(closeFocusRequester)
                    ) { Text("Close") }
                    if (state is OpenSubtitlesSessionState.SignedIn) {
                        ExpressiveFilledButton(onClick = onLogout) { Text("Sign out") }
                    } else {
                        ExpressiveFilledButton(
                            onClick = { onLogin(username, password) },
                            enabled = state != OpenSubtitlesSessionState.SigningIn
                        ) {
                            Text(if (state == OpenSubtitlesSessionState.SigningIn) "Signing in…" else "Sign in")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UpdateDialog(
    state: UpdateCheckState,
    onInstall: (UpdateCheckState.Available) -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80)
        runCatching { closeFocusRequester.requestFocus() }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = ApertureTheme.shapes.dialog) {
            Column(Modifier.width(500.dp).padding(ApertureTheme.spacing.large)) {
                Text("Aperture updates", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(ApertureTheme.spacing.medium))
                Text(
                    when (state) {
                        UpdateCheckState.Idle, UpdateCheckState.Checking -> "Checking the latest GitHub release…"
                        is UpdateCheckState.Current -> "You're up to date on ${state.version}."
                        is UpdateCheckState.Available -> if (state.apkUrl != null) {
                            "${state.version} is available and can be installed directly."
                        } else {
                            "${state.version} is available, but this release has no APK asset."
                        }
                        is UpdateCheckState.PermissionRequired -> "Allow Aperture to install unknown apps, return here, then continue."
                        is UpdateCheckState.Downloading -> "Downloading ${state.update.version}… ${(state.progress * 100).toInt()}%"
                        is UpdateCheckState.Installing -> "Opening Android's installer for ${state.version}…"
                        is UpdateCheckState.Error -> state.message
                    }
                )
                if (state is UpdateCheckState.Checking || state == UpdateCheckState.Idle) {
                    Spacer(Modifier.height(ApertureTheme.spacing.medium))
                    LinearWavyProgressIndicator(
                        color = ApertureTheme.colorScheme.primary,
                        trackColor = ApertureTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (state is UpdateCheckState.Downloading) {
                    Spacer(Modifier.height(ApertureTheme.spacing.medium))
                    LinearWavyProgressIndicator(
                        progress = { state.progress.coerceIn(0f, 1f) },
                        color = ApertureTheme.colorScheme.primary,
                        trackColor = ApertureTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(ApertureTheme.spacing.large))
                Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.small)) {
                    ExpressiveOutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(closeFocusRequester)
                    ) { Text("Close") }
                    if (state is UpdateCheckState.Available) {
                        ExpressiveFilledButton(onClick = { onInstall(state) }) {
                            Text(if (state.apkUrl != null) "Download & install" else "Open release")
                        }
                    }
                    if (state is UpdateCheckState.PermissionRequired) {
                        ExpressiveFilledButton(onClick = { onInstall(state.update) }) { Text("Continue") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun LicencesDialog(onDismiss: () -> Unit) {
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(80)
        closeFocusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.width(560.dp),
                shape = ApertureTheme.shapes.dialog,
                colors = SurfaceDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(ApertureTheme.spacing.huge)) {
                    Text("Open Source Licences", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(ApertureTheme.spacing.medium))
                    Text("• Nova Video Player (Archos)")
                    Text("• laposa/media-player")
                    Text("• AndroidX Media3")
                    Text("• NextLib Media3 FFmpeg extensions (GPLv3)")
                    Text("• FFmpeg")
                    Text("• Jetpack Compose")
                    Text("• Coil")
                    Text("• Retrofit, OkHttp and Moshi")
                    Text("• Outfit typeface (SIL Open Font License 1.1)")
                    Spacer(Modifier.height(ApertureTheme.spacing.large))
                    ExpressiveFilledButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.End)
                            .focusRequester(closeFocusRequester)
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun SpotlightDaysDialog(
    initialDays: Int,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var days by remember(initialDays) { mutableIntStateOf(initialDays.coerceIn(1, 365)) }
    val decreaseFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(80)
        decreaseFocusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.width(520.dp),
                shape = ApertureTheme.shapes.dialog,
                colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(ApertureTheme.spacing.huge),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Finished Spotlight exclusion", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(ApertureTheme.spacing.small))
                    Text(
                        "Choose how long completed titles stay out of Spotlight.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    )
                    Spacer(Modifier.height(ApertureTheme.spacing.large))

                    var isSliderFocused by remember { mutableStateOf(false) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExpressiveSlider(
                            value = days.toFloat(),
                            onValueChange = { days = it.roundToInt() },
                            valueRange = 1f..365f,
                            isFocused = isSliderFocused,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isSliderFocused = it.isFocused }
                                .focusRequester(decreaseFocusRequester)
                        )
                        Text(
                            text = "$days days",
                            style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isSliderFocused) ApertureTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(ApertureTheme.spacing.large))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.small),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        ExpressiveOutlinedButton(onClick = onDismiss) { Text("Cancel") }
                        ExpressiveFilledButton(onClick = { onSave(days) }) { Text("Save") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun PrivacyDialog(onDismiss: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val first = remember { FocusRequester() }
    val pages = remember {
        listOf(
            "Your library" to "Aperture reads videos you permit it to access and folders you select. Library entries, favourites, hidden items, settings and watch progress stay in app storage. Your video files are not uploaded by Aperture. Removing a folder revokes its library access; Android Settings lets you revoke video permission or clear app data.",
            "Online metadata" to "Library preparation sends titles derived from filenames and available year or episode information to The Movie Database (TMDB) to find descriptions and artwork. Artwork requests also reach TMDB. These services receive network information such as your IP address. Do not grant media access if you do not want this automatic metadata lookup.",
            "Subtitles and accounts" to "OpenSubtitles is optional. Signing in sends your username and password to OpenSubtitles over HTTPS. Aperture stores a session token, username and expiry, not your password, and excludes that session from Android backup. Subtitle searches and downloads contact OpenSubtitles. Sign out in Subtitle Settings to remove the local session. Aperture does not create an Aperture account.",
            "Backups and removal" to "Android may back up library data and preferences under your device backup settings. Clear app storage or uninstall Aperture to remove local data; manage cloud backups separately in Android or your Google Account. External services control their own retention and account deletion. Aperture has no advertising or analytics SDK configured." +
                if (AppBuild.SIDELOAD_UPDATES_ENABLED) " This sideload build contacts GitHub to check releases. Optional sponsorship verification contacts GitHub; APK updates are downloaded only when requested." else " Updates for this build are managed by Google Play. GitHub sponsorship and APK updates are disabled.",
            "Contact" to "Developer: XDanfr. Updated 23 October 2026. For privacy questions, use github.com/XDanfr/Aperture/issues. Do not post passwords, tokens or private filenames publicly. Third-party services handle their own retention and account requests. Aperture does not sell user data."
        )
    }
    LaunchedEffect(page) { first.requestFocus() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.width(620.dp),
            shape = ApertureTheme.shapes.dialog,
            colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(ApertureTheme.spacing.huge)) {
                Text("Privacy · ${page + 1}/${pages.size}", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(16.dp))
                Text(pages[page].first, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Text(pages[page].second, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ExpressiveFilledButton(onClick = onDismiss, modifier = Modifier.focusRequester(first)) { Text("Close") }
                    if (page > 0) ExpressiveFilledButton(onClick = { page-- }, tonal = true) { Text("Previous") }
                    if (page < pages.lastIndex) ExpressiveFilledButton(onClick = { page++ }) { Text("Next") }
                }
            }
        }
    }
}
