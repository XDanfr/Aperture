package me.xdan.aperture.companion

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.xdan.aperture.companion.protocol.ApertureSyncPrefs
import me.xdan.aperture.companion.protocol.CompanionProtocol
import me.xdan.aperture.domain.repository.UserPreferencesRepository
import me.xdan.aperture.platform.Log
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class LanPeer(
    val tvId: String,
    val name: String,
    val host: String,
    val port: Int,
    val deviceKind: String = me.xdan.aperture.companion.protocol.DeviceKind.TV,
    val deviceOs: String = ""
) {
    val baseUrl: String get() = "http://${if (':' in host) "[$host]" else host}:$port"
}

/**
 * Pure helper for last-write-wins merging of [ApertureSyncPrefs]
 * extracted so unit tests can verify conflict resolution and older-overwrite guards without sockets
 */
object PrefsSyncMerge {
    fun shouldApply(
        localDeviceId: String,
        localUpdatedAtMs: Long,
        incoming: ApertureSyncPrefs
    ): Boolean {
        if (incoming.deviceId.isBlank()) return false
        if (incoming.deviceId == localDeviceId) return false
        return incoming.updatedAt > localUpdatedAtMs
    }

    /** true when applying [incoming] would overwrite newer local preferences */
    fun requiresOlderConfirmation(localUpdatedAtMs: Long, incoming: ApertureSyncPrefs): Boolean =
        incoming.updatedAt < localUpdatedAtMs
}

/**
 * syncs Aperture-only visual and layout preferences peer-to-peer over LAN
 * pulls newer snapshots from discovered peers and pushes local changes debounced
 */
class LanPreferencesSyncer(
    private val hub: CompanionHub,
    private val preferences: UserPreferencesRepository,
    private val http: OkHttpClient,
    private val discoverPeers: suspend () -> List<LanPeer>
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = http.newBuilder().connectTimeout(3, TimeUnit.SECONDS).readTimeout(4, TimeUnit.SECONDS).build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private var job: Job? = null

    @OptIn(kotlinx.coroutines.FlowPreview::class)
    fun start() {
        if (job?.isActive == true) return
        job = scope.launch {
            preferences.lanPrefSyncEnabled.collectLatest { enabled ->
                if (!enabled) return@collectLatest
                syncOnce()
                preferences.prefsUpdatedAtMs
                    .distinctUntilChanged()
                    .debounce(1_500)
                    .collectLatest {
                        syncOnce()
                    }
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    /** exchanges preference payloads with every discovered LAN Aperture peer (last-write-wins) */
    suspend fun syncOnce(): Int = withContext(Dispatchers.IO) {
        if (!preferences.lanPrefSyncEnabled.first()) return@withContext 0
        val peers = runCatching { discoverPeers() }.getOrDefault(emptyList())
        if (peers.isEmpty()) return@withContext 0
        val local = hub.buildSyncedPrefsPayload()
        var appliedCount = 0
        for (peer in peers) {
            if (peer.tvId == local.deviceId) continue
            val remote = fetchRemote(peer)
            if (remote != null && PrefsSyncMerge.shouldApply(local.deviceId, local.updatedAt, remote)) {
                if (hub.applySyncedPrefsPayload(remote)) appliedCount++
            } else if (remote == null || local.updatedAt > remote.updatedAt) {
                pushLocal(peer, local)
            }
        }
        appliedCount
    }

    private fun fetchRemote(peer: LanPeer): ApertureSyncPrefs? = runCatching {
        val req = Request.Builder().url(peer.baseUrl + CompanionProtocol.PATH_PREFS_SYNC).get().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@use null
            val body = res.body.string()
            CompanionProtocol.json.decodeFromString(ApertureSyncPrefs.serializer(), body)
        }
    }.onFailure {
        Log.w(TAG, "Pref fetch failed for ${peer.name}: ${it.message}")
    }.getOrNull()

    private fun pushLocal(peer: LanPeer, payload: ApertureSyncPrefs) {
        runCatching {
            val encoded = CompanionProtocol.json.encodeToString(ApertureSyncPrefs.serializer(), payload)
            val req = Request.Builder()
                .url(peer.baseUrl + CompanionProtocol.PATH_PREFS_SYNC)
                .post(encoded.toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().close()
        }.onFailure {
            Log.w(TAG, "Pref push failed for ${peer.name}: ${it.message}")
        }
    }

    private companion object {
        const val TAG = "LanPrefsSync"
    }
}
