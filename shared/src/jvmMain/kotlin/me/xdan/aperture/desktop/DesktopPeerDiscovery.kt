package me.xdan.aperture.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import me.xdan.aperture.companion.LanPeer
import me.xdan.aperture.companion.protocol.CompanionProtocol
import me.xdan.aperture.companion.protocol.DeviceKind
import java.net.Inet4Address
import java.net.NetworkInterface
import javax.jmdns.JmDNS
import javax.jmdns.ServiceEvent
import javax.jmdns.ServiceListener

/**
 * lightweight JmDNS discovery for finding other Aperture TVs and PCs on the local network
 */
class DesktopPeerDiscovery(private val selfDeviceId: String = "") {

    suspend fun discover(timeoutMs: Long = 2_500L): List<LanPeer> = withContext(Dispatchers.IO) {
        val address = lanAddress() ?: return@withContext emptyList()
        val found = linkedMapOf<String, LanPeer>()
        var jmdns: JmDNS? = null
        try {
            val dns = JmDNS.create(address, "aperture-discover")
            jmdns = dns
            val listener = object : ServiceListener {
                override fun serviceAdded(event: ServiceEvent) {
                    dns.requestServiceInfo(event.type, event.name, true)
                }

                override fun serviceRemoved(event: ServiceEvent) {
                    synchronized(found) { found.remove(event.name) }
                }

                override fun serviceResolved(event: ServiceEvent) {
                    val info = event.info ?: return
                    val ip = info.inet4Addresses.firstOrNull()?.hostAddress ?: return
                    val tvId = info.getPropertyString(CompanionProtocol.TXT_TV_ID).orEmpty()
                    if (selfDeviceId.isNotBlank() && tvId == selfDeviceId) return
                    val peer = LanPeer(
                        tvId = tvId,
                        name = info.name.removePrefix("Aperture · ").ifBlank { "Aperture" },
                        host = ip,
                        port = info.port,
                        deviceKind = info.getPropertyString(CompanionProtocol.TXT_DEVICE_KIND).orEmpty().ifBlank { DeviceKind.TV },
                        deviceOs = info.getPropertyString(CompanionProtocol.TXT_DEVICE_OS).orEmpty()
                    )
                    synchronized(found) { found[info.name] = peer }
                }
            }
            dns.addServiceListener("${CompanionProtocol.SERVICE_TYPE}.local.", listener)
            delay(timeoutMs)
            synchronized(found) { found.values.toList() }
        } catch (_: Exception) {
            emptyList()
        } finally {
            runCatching { jmdns?.close() }
        }
    }

    private fun lanAddress(): Inet4Address? = runCatching {
        NetworkInterface.networkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback && !it.isVirtual && !it.isPointToPoint }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .sortedByDescending { it.isSiteLocalAddress }
            .firstOrNull()
    }.getOrNull()
}
