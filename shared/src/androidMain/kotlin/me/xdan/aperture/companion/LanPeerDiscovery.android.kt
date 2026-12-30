package me.xdan.aperture.companion

import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import kotlinx.coroutines.delay
import me.xdan.aperture.companion.protocol.CompanionProtocol
import me.xdan.aperture.companion.protocol.DeviceKind
import java.net.Inet4Address
import java.util.concurrent.Executor

actual suspend fun discoverLanPeers(selfDeviceId: String, timeoutMs: Long): List<LanPeer> {
    val ctx = AndroidCompanionPlatform.appContext ?: return emptyList()
    val nsd = ctx.getSystemService(NsdManager::class.java) ?: return emptyList()
    val found = linkedMapOf<String, LanPeer>()
    val callbacks = mutableListOf<NsdManager.ServiceInfoCallback>()
    val executor = Executor(Runnable::run)

    fun record(info: NsdServiceInfo) {
        val addr = if (Build.VERSION.SDK_INT >= 34) {
            info.hostAddresses.firstOrNull { it is Inet4Address } ?: info.hostAddresses.firstOrNull()
        } else {
            @Suppress("DEPRECATION") info.host
        } ?: return
        val host = addr.hostAddress ?: return
        val tvId = info.attributes[CompanionProtocol.TXT_TV_ID]?.let(::String).orEmpty()
        if (selfDeviceId.isNotBlank() && tvId == selfDeviceId) return
        val kind = info.attributes[CompanionProtocol.TXT_DEVICE_KIND]?.let(::String).orEmpty().ifBlank { DeviceKind.TV }
        val os = info.attributes[CompanionProtocol.TXT_DEVICE_OS]?.let(::String).orEmpty()
        synchronized(found) {
            found[info.serviceName] = LanPeer(
                tvId = tvId,
                name = info.serviceName.removePrefix("Aperture · ").ifBlank { "Aperture" },
                host = host,
                port = info.port,
                deviceKind = kind,
                deviceOs = os
            )
        }
    }

    val listener = object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(serviceType: String) = Unit
        override fun onDiscoveryStopped(serviceType: String) = Unit
        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        override fun onServiceLost(serviceInfo: NsdServiceInfo) {
            synchronized(found) { found.remove(serviceInfo.serviceName) }
        }
        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
            if (Build.VERSION.SDK_INT >= 34) {
                val cb = object : NsdManager.ServiceInfoCallback {
                    override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) = Unit
                    override fun onServiceUpdated(serviceInfo: NsdServiceInfo) = record(serviceInfo)
                    override fun onServiceLost() = Unit
                    override fun onServiceInfoCallbackUnregistered() = Unit
                }
                synchronized(callbacks) { callbacks += cb }
                runCatching { nsd.registerServiceInfoCallback(serviceInfo, executor, cb) }
            } else {
                @Suppress("DEPRECATION")
                nsd.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) = record(serviceInfo)
                })
            }
        }
    }

    return try {
        runCatching { nsd.discoverServices(CompanionProtocol.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
        delay(timeoutMs)
        synchronized(found) { found.values.toList() }
    } finally {
        runCatching { nsd.stopServiceDiscovery(listener) }
        if (Build.VERSION.SDK_INT >= 34) {
            synchronized(callbacks) { callbacks.forEach { runCatching { nsd.unregisterServiceInfoCallback(it) } } }
        }
    }
}
