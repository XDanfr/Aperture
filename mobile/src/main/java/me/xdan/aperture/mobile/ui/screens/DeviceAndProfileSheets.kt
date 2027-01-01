package me.xdan.aperture.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.xdan.aperture.companion.protocol.CompanionProfile
import me.xdan.aperture.mobile.data.ConnectionState
import me.xdan.aperture.mobile.data.PairedTv
import me.xdan.aperture.mobile.ui.components.CompanionEmphasizedType
import me.xdan.aperture.mobile.ui.components.ExpressiveShapeMedallion
import me.xdan.aperture.mobile.ui.components.bentoGroupShape
import me.xdan.aperture.mobile.ui.components.deviceIcon
import me.xdan.aperture.mobile.ui.theme.rememberCompanionHaptics
import me.xdan.aperture.ui.theme.ApertureThemeOptions

/**
 * M3 Expressive bottom sheet for switching between multiple paired Aperture devices (TV, Mac, PC),
 * pairing a new device, or unpairing an existing one
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeviceSwitcherSheet(
    devices: List<PairedTv>,
    activeDevice: PairedTv?,
    connection: ConnectionState,
    isThisDeviceActive: Boolean = false,
    jellyfinSubtitle: String = "Sign in to Jellyfin",
    onSelectThisDevice: () -> Unit = {},
    onSelectDevice: (String) -> Unit,
    onRemoveDevice: (String) -> Unit,
    onPairNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberCompanionHaptics()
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
                    Icon(Icons.Rounded.Devices, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text("Devices", style = CompanionEmphasizedType.titleEmphasized)
                    Text(
                        if (devices.isEmpty()) "No paired devices yet"
                        else "${devices.size} paired ${if (devices.size == 1) "device" else "devices"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                val totalRows = devices.size + 1
                item(key = "this-device") {
                    Surface(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                            onSelectThisDevice()
                        },
                        shape = bentoGroupShape(0, totalRows, outer = 22.dp, inner = 6.dp),
                        color = if (isThisDeviceActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isThisDeviceActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        border = if (isThisDeviceActive) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ExpressiveShapeMedallion(
                                shape = if (isThisDeviceActive) MaterialShapes.Sunny.toShape() else CircleShape,
                                containerColor = if (isThisDeviceActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = if (isThisDeviceActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 38.dp,
                            ) {
                                Icon(deviceIcon("phone"), contentDescription = null, modifier = Modifier.size(19.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "This device",
                                    style = if (isThisDeviceActive) CompanionEmphasizedType.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = jellyfinSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isThisDeviceActive) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isThisDeviceActive) {
                                Icon(Icons.Rounded.Check, contentDescription = "Active", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                itemsIndexed(devices, key = { _, d -> d.stableKey }) { idx, device ->
                    val isActive = !isThisDeviceActive && device.stableKey == activeDevice?.stableKey
                    val sharesJellyfinLibrary = !isActive &&
                        !device.jellyfinServerId.isNullOrBlank() &&
                        device.jellyfinServerId == activeDevice?.jellyfinServerId
                    val statusText = if (isActive) {
                        when (connection) {
                            ConnectionState.Connected -> listOfNotNull(
                                "Connected",
                                device.jellyfinServerName,
                                device.host
                            ).joinToString(" · ")
                            ConnectionState.Connecting -> "Connecting…"
                            is ConnectionState.Offline -> "Offline · ${device.host}"
                            ConnectionState.Revoked -> "Removed on ${device.noun}"
                            ConnectionState.NotPaired -> device.host
                        }
                    } else if (sharesJellyfinLibrary) {
                        listOfNotNull(
                            "Same Jellyfin library",
                            device.jellyfinServerName ?: device.noun,
                            device.host
                        ).joinToString(" · ")
                    } else {
                        "${device.noun} · ${device.host}"
                    }
                    Surface(
                        onClick = {
                            haptics.tick()
                            onSelectDevice(device.stableKey)
                            onDismiss()
                        },
                        shape = bentoGroupShape(idx + 1, totalRows, outer = 22.dp, inner = 6.dp),
                        color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        border = if (isActive) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ExpressiveShapeMedallion(
                                shape = if (isActive) MaterialShapes.Sunny.toShape() else CircleShape,
                                containerColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 38.dp,
                            ) {
                                Icon(deviceIcon(device.deviceKind), contentDescription = null, modifier = Modifier.size(19.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = device.name,
                                    style = if (isActive) CompanionEmphasizedType.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isActive) {
                                Icon(Icons.Rounded.Check, contentDescription = "Active", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = {
                                    haptics.press()
                                    onRemoveDevice(device.stableKey)
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Unpair ${device.name}",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onDismiss()
                    onPairNew()
                },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pair another device", style = CompanionEmphasizedType.labelEmphasized)
            }
        }
    }
}

/**
 * M3 Expressive bottom sheet letting this phone browse any profile on the connected TV/computer
 * independently — without changing which profile is active on the TV itself
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProfileSwitcherSheet(
    profiles: List<CompanionProfile>,
    selectedProfileId: Long?,
    deviceNoun: String,
    onSelectProfile: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberCompanionHaptics()
    val tvActiveProfile = profiles.firstOrNull { it.activeOnTv }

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
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    size = 42.dp,
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text("Browsing profile", style = CompanionEmphasizedType.titleEmphasized)
                    Text(
                        "Only changes on this phone — your $deviceNoun stays as-is",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                val totalRows = profiles.size + 1
                item(key = "follow-tv") {
                    val followSelected = selectedProfileId == null
                    Surface(
                        onClick = {
                            haptics.tick()
                            onSelectProfile(null)
                            onDismiss()
                        },
                        shape = bentoGroupShape(0, totalRows, outer = 22.dp, inner = 6.dp),
                        color = if (followSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (followSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        border = if (followSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ExpressiveShapeMedallion(
                                shape = MaterialShapes.Sunny.toShape(),
                                containerColor = if (followSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = if (followSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 38.dp,
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(19.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Follow $deviceNoun",
                                    style = if (followSelected) CompanionEmphasizedType.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = tvActiveProfile?.let { "Currently ${it.name}" } ?: "Matches your $deviceNoun",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (followSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (followSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                itemsIndexed(profiles, key = { _, p -> p.id }) { idx, profile ->
                    val isSelected = selectedProfileId == profile.id
                    val accent = profileAccentColor(profile.colorId)
                    Surface(
                        onClick = {
                            haptics.tick()
                            onSelectProfile(profile.id)
                            onDismiss()
                        },
                        shape = bentoGroupShape(idx + 1, totalRows, outer = 22.dp, inner = 6.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(if (isSelected) MaterialShapes.Cookie9Sided.toShape() else CircleShape)
                                    .background(accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = profile.name.trim().firstOrNull()?.uppercase() ?: "?",
                                    color = Color(0xFF121016),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = if (isSelected) CompanionEmphasizedType.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (profile.activeOnTv) {
                                    Text(
                                        text = "Active on $deviceNoun",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                                        else MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun profileAccentColor(colorId: String): Color =
    ApertureThemeOptions.firstOrNull { it.id == colorId }?.primary ?: Color(0xFFD0BCFF)

/** Jellyfin profile switcher shown when "This device" mode is active */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun JellyfinProfileSwitcherSheet(
    users: List<me.xdan.aperture.mobile.data.MobileJellyfinUser>,
    activeUserId: String?,
    serverName: String,
    onSelectUser: (me.xdan.aperture.mobile.data.MobileJellyfinUser) -> Unit,
    onAddAccount: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberCompanionHaptics()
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExpressiveShapeMedallion(
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    size = 42.dp,
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text("Jellyfin profiles", style = CompanionEmphasizedType.titleEmphasized)
                    Text(
                        serverName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                itemsIndexed(users, key = { _, u -> u.id }) { idx, user ->
                    val isActive = user.id.equals(activeUserId, ignoreCase = true)
                    Surface(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                            onSelectUser(user)
                        },
                        shape = bentoGroupShape(idx, users.size, outer = 22.dp, inner = 6.dp),
                        color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        border = if (isActive) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(if (isActive) MaterialShapes.Cookie9Sided.toShape() else CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = user.name.trim().firstOrNull()?.uppercase() ?: "?",
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(user.name, style = if (isActive) CompanionEmphasizedType.titleMediumEmphasized else MaterialTheme.typography.titleMedium)
                                Text(
                                    text = when {
                                        isActive -> "Active"
                                        user.isSignedIn -> "Signed in"
                                        else -> "Tap to sign in"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isActive) {
                                Icon(Icons.Rounded.Check, contentDescription = "Active", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    onDismiss()
                    onAddAccount()
                },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add Jellyfin account", style = CompanionEmphasizedType.labelEmphasized)
            }
        }
    }
}
