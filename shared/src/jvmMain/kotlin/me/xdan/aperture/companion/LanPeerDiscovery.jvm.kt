package me.xdan.aperture.companion

actual suspend fun discoverLanPeers(selfDeviceId: String, timeoutMs: Long): List<LanPeer> =
    me.xdan.aperture.desktop.DesktopPeerDiscovery(selfDeviceId).discover(timeoutMs)
