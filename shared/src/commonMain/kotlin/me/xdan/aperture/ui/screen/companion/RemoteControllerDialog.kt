package me.xdan.aperture.ui.screen.companion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import kotlinx.coroutines.launch
import me.xdan.aperture.companion.CompanionControllerClient
import me.xdan.aperture.companion.LanPeer
import me.xdan.aperture.companion.RemoteTargetDevice
import me.xdan.aperture.companion.protocol.ApertureSyncPrefs
import me.xdan.aperture.companion.protocol.ApplySyncPrefsResponse
import me.xdan.aperture.companion.protocol.CompanionCommand
import me.xdan.aperture.companion.protocol.RemoteSettingsSnapshot
import me.xdan.aperture.companion.protocol.TvState
import me.xdan.aperture.ui.component.TvTextField
import me.xdan.aperture.ui.component.expressive.ExpressiveConnectedIconGroup
import me.xdan.aperture.ui.component.expressive.ExpressiveFilledButton
import me.xdan.aperture.ui.component.expressive.ExpressiveIconAction
import me.xdan.aperture.ui.component.expressive.ExpressiveOutlinedButton
import me.xdan.aperture.ui.platform.Dialog
import me.xdan.aperture.ui.theme.ApertureTheme

/**
 * desktop companion controller dialog: lets PC Aperture discover, pair with, and control
 * another TV or PC Aperture instance on the LAN (playback, rescans, and remote settings)
 */
@Composable
fun RemoteControllerDialog(
    controller: CompanionControllerClient,
    selfName: String,
    discoverPeers: suspend () -> List<LanPeer>,
    onBuildLocalPrefs: (suspend () -> ApertureSyncPrefs)? = null,
    onApplyLocalPrefs: (suspend (ApertureSyncPrefs, Boolean) -> ApplySyncPrefsResponse)? = null,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val targets by controller.targets.collectAsState()
    var discovered by remember { mutableStateOf<List<LanPeer>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var pairingPeer by remember { mutableStateOf<LanPeer?>(null) }
    var pairCode by remember { mutableStateOf("") }
    var activeTarget by remember { mutableStateOf<RemoteTargetDevice?>(targets.firstOrNull()) }
    var targetState by remember { mutableStateOf<TvState?>(null) }
    var targetSettings by remember { mutableStateOf<RemoteSettingsSnapshot?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingPullPrefs by remember { mutableStateOf<ApertureSyncPrefs?>(null) }
    var pendingPushTarget by remember { mutableStateOf<Pair<RemoteTargetDevice, ApertureSyncPrefs>?>(null) }

    fun scan() {
        scope.launch {
            scanning = true
            discovered = runCatching { discoverPeers() }.getOrDefault(emptyList())
            scanning = false
        }
    }

    fun refreshTarget(target: RemoteTargetDevice) {
        scope.launch {
            controller.fetchState(target).onSuccess { targetState = it }
                .onFailure { statusMessage = "Couldn't reach ${target.name}" }
            controller.fetchSettings(target).onSuccess { targetSettings = it }
        }
    }

    LaunchedEffect(Unit) {
        scan()
        activeTarget?.let(::refreshTarget)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.width(740.dp).heightIn(max = 660.dp),
            shape = ApertureTheme.shapes.dialog,
            colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(ApertureTheme.spacing.huge),
                verticalArrangement = Arrangement.spacedBy(ApertureTheme.spacing.medium)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Cast, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Control another device", style = MaterialTheme.typography.headlineSmall)
                    }
                    ExpressiveOutlinedButton(onClick = { scan() }, enabled = !scanning, height = 38.dp) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(if (scanning) "Scanning…" else "Scan LAN")
                    }
                }

                statusMessage?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }

                activeTarget?.let { target ->
                    Surface(
                        shape = ApertureTheme.shapes.card,
                        colors = SurfaceDefaults.colors(containerColor = ApertureTheme.colorScheme.surfaceContainerHigh),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(target.name, style = MaterialTheme.typography.titleMedium)
                                    val np = targetState?.nowPlaying
                                    Text(
                                        np?.let { "${it.title}${if (it.isPlaying) " · Playing" else " · Paused"}" }
                                            ?: "${target.host}:${target.port}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                ExpressiveOutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            controller.sendCommand(target, CompanionCommand.RescanLibrary)
                                                .onSuccess { statusMessage = "Started library rescan on ${target.name}" }
                                                .onFailure { statusMessage = "Rescan failed" }
                                        }
                                    },
                                    height = 36.dp
                                ) { Text("Rescan") }
                            }

                            ExpressiveConnectedIconGroup(
                                actions = listOf(
                                    ExpressiveIconAction(Icons.Rounded.FastRewind, "Back 10s", {
                                        scope.launch { controller.sendCommand(target, CompanionCommand.SeekBy(-10_000L)) }
                                    }),
                                    ExpressiveIconAction(
                                        if (targetState?.nowPlaying?.isPlaying == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        "Play/Pause",
                                        {
                                            scope.launch {
                                                controller.sendCommand(target, CompanionCommand.TogglePlayback)
                                                refreshTarget(target)
                                            }
                                        },
                                        selected = true
                                    ),
                                    ExpressiveIconAction(Icons.Rounded.FastForward, "Forward 10s", {
                                        scope.launch { controller.sendCommand(target, CompanionCommand.SeekBy(10_000L)) }
                                    }),
                                    ExpressiveIconAction(Icons.Rounded.SkipNext, "Next episode", {
                                        scope.launch { controller.sendCommand(target, CompanionCommand.NextEpisode) }
                                    }),
                                    ExpressiveIconAction(Icons.Rounded.Stop, "Stop", {
                                        scope.launch {
                                            controller.sendCommand(target, CompanionCommand.Stop)
                                            refreshTarget(target)
                                        }
                                    }),
                                ),
                                height = 42.dp,
                                itemWidth = 52.dp
                            )

                            targetSettings?.let { settings ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExpressiveOutlinedButton(
                                        onClick = {
                                            val next = !settings.roundedSpotlight
                                            scope.launch {
                                                controller.sendCommand(target, CompanionCommand.UpdateSetting("roundedSpotlight", next.toString()))
                                                    .onSuccess {
                                                        targetSettings = settings.copy(roundedSpotlight = next)
                                                        statusMessage = "Updated Spotlight style on ${target.name}"
                                                    }
                                            }
                                        },
                                        height = 36.dp
                                    ) { Text("Card spotlight: ${if (settings.roundedSpotlight) "On" else "Off"}") }

                                    ExpressiveOutlinedButton(
                                        onClick = {
                                            val next = !settings.autoSkipSegments
                                            scope.launch {
                                                controller.sendCommand(target, CompanionCommand.UpdateSetting("autoSkipSegments", next.toString()))
                                                    .onSuccess {
                                                        targetSettings = settings.copy(autoSkipSegments = next)
                                                        statusMessage = "Updated auto-skip on ${target.name}"
                                                    }
                                            }
                                        },
                                        height = 36.dp
                                    ) { Text("Auto-skip: ${if (settings.autoSkipSegments) "On" else "Off"}") }
                                }
                            }

                            if (onBuildLocalPrefs != null && onApplyLocalPrefs != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExpressiveOutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                controller.requestSyncPrefs(target)
                                                    .onSuccess { remotePrefs ->
                                                        val res = onApplyLocalPrefs(remotePrefs, false)
                                                        if (res.requiresConfirmation) {
                                                            pendingPullPrefs = remotePrefs
                                                        } else {
                                                            statusMessage = if (res.applied) "Pulled prefs from ${target.name}"
                                                            else "Prefs already up to date"
                                                        }
                                                    }
                                                    .onFailure { statusMessage = it.message ?: "Couldn't pull prefs" }
                                            }
                                        },
                                        height = 36.dp
                                    ) { Text("Pull prefs") }

                                    ExpressiveOutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val localPrefs = onBuildLocalPrefs()
                                                controller.applySyncPrefs(target, localPrefs, forceOverwriteOlder = false)
                                                    .onSuccess { res ->
                                                        if (res.requiresConfirmation) {
                                                            pendingPushTarget = target to localPrefs
                                                        } else {
                                                            statusMessage = if (res.applied) "Pushed prefs to ${target.name}"
                                                            else "${target.name} already up to date"
                                                        }
                                                    }
                                                    .onFailure { statusMessage = it.message ?: "Couldn't push prefs" }
                                            }
                                        },
                                        height = 36.dp
                                    ) { Text("Push prefs") }
                                }
                            }
                        }
                    }
                }

                pendingPullPrefs?.let { incoming ->
                    Surface(
                        shape = ApertureTheme.shapes.card,
                        colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Incoming preferences are older than your local settings. Overwrite anyway?",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ExpressiveOutlinedButton(onClick = { pendingPullPrefs = null }, height = 34.dp) { Text("Cancel") }
                                ExpressiveFilledButton(
                                    onClick = {
                                        scope.launch {
                                            onApplyLocalPrefs?.invoke(incoming, true)
                                            pendingPullPrefs = null
                                            statusMessage = "Overwrote local prefs with older snapshot"
                                        }
                                    },
                                    height = 34.dp
                                ) { Text("Overwrite") }
                            }
                        }
                    }
                }

                pendingPushTarget?.let { (target, localPrefs) ->
                    Surface(
                        shape = ApertureTheme.shapes.card,
                        colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "${target.name} has newer preferences than this device. Overwrite anyway?",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ExpressiveOutlinedButton(onClick = { pendingPushTarget = null }, height = 34.dp) { Text("Cancel") }
                                ExpressiveFilledButton(
                                    onClick = {
                                        scope.launch {
                                            controller.applySyncPrefs(target, localPrefs, forceOverwriteOlder = true)
                                                .onSuccess { statusMessage = "Overwrote prefs on ${target.name}" }
                                                .onFailure { statusMessage = it.message ?: "Push failed" }
                                            pendingPushTarget = null
                                        }
                                    },
                                    height = 34.dp
                                ) { Text("Overwrite") }
                            }
                        }
                    }
                }

                pairingPeer?.let { peer ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Enter the 6-digit code shown on ${peer.name}", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            TvTextField(
                                value = pairCode,
                                onValueChange = { pairCode = it.filter(Char::isDigit).take(6) },
                                label = "Pairing code",
                                modifier = Modifier.weight(1f)
                            )
                            ExpressiveFilledButton(
                                onClick = {
                                    scope.launch {
                                        controller.pairWithCode(peer, pairCode, selfName)
                                            .onSuccess { paired ->
                                                activeTarget = paired
                                                pairingPeer = null
                                                pairCode = ""
                                                statusMessage = "Paired with ${paired.name}"
                                                refreshTarget(paired)
                                            }
                                            .onFailure { statusMessage = it.message ?: "Pairing failed" }
                                    }
                                },
                                enabled = pairCode.length == 6
                            ) { Text("Pair") }
                            ExpressiveOutlinedButton(onClick = { pairingPeer = null; pairCode = "" }) { Text("Cancel") }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (targets.isNotEmpty()) {
                        item { Text("Paired devices", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                        items(targets, key = { "t:${it.stableKey}" }) { target ->
                            ListItem(
                                selected = activeTarget?.stableKey == target.stableKey,
                                onClick = { activeTarget = target; refreshTarget(target) },
                                headlineContent = { Text(target.name) },
                                supportingContent = { Text("${target.host}:${target.port}") },
                                trailingContent = {
                                    ExpressiveOutlinedButton(
                                        onClick = {
                                            controller.removeTarget(target.stableKey)
                                            if (activeTarget?.stableKey == target.stableKey) {
                                                activeTarget = targets.firstOrNull { it.stableKey != target.stableKey }
                                            }
                                        },
                                        height = 32.dp
                                    ) { Text("Remove") }
                                }
                            )
                        }
                    }
                    if (scanning) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                LoadingIndicator(color = ApertureTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                Text("Looking for Aperture devices on your network…", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    val unpairedPeers = discovered.filter { peer -> targets.none { it.tvId == peer.tvId && peer.tvId.isNotBlank() } }
                    if (unpairedPeers.isNotEmpty()) {
                        item { Text("Discovered on LAN", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                        items(unpairedPeers, key = { "p:${it.host}:${it.port}" }) { peer ->
                            ListItem(
                                selected = false,
                                onClick = {
                                    scope.launch {
                                        controller.requestPairing(peer, selfName)
                                            .onSuccess {
                                                pairingPeer = peer
                                                statusMessage = "Check ${peer.name} for the pairing code"
                                            }
                                            .onFailure { statusMessage = it.message ?: "Couldn't reach ${peer.name}" }
                                    }
                                },
                                headlineContent = { Text(peer.name) },
                                supportingContent = { Text("${peer.host}:${peer.port} · Click to pair") }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    ExpressiveFilledButton(onClick = onDismiss) { Text("Done") }
                }
            }
        }
    }
}
