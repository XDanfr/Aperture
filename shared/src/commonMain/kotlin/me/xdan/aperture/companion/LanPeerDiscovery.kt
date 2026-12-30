package me.xdan.aperture.companion

/** Discovers other Aperture devices advertising `_aperture._tcp` on the local network */
expect suspend fun discoverLanPeers(selfDeviceId: String, timeoutMs: Long = 2_500L): List<LanPeer>
