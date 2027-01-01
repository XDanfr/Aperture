package me.xdan.aperture.mobile.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.ui.graphics.vector.ImageVector
import me.xdan.aperture.companion.protocol.DeviceKind

/** the icon for the device running Aperture: phone, TV, laptop or desktop */
fun deviceIcon(kind: String?): ImageVector = when (kind) {
    "phone" -> Icons.Rounded.Smartphone
    DeviceKind.LAPTOP -> Icons.Rounded.Laptop
    DeviceKind.DESKTOP -> Icons.Rounded.DesktopWindows
    else -> Icons.Rounded.Tv
}
