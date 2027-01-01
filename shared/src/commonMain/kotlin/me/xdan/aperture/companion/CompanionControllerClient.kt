package me.xdan.aperture.companion

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import me.xdan.aperture.companion.protocol.ApertureSyncPrefs
import me.xdan.aperture.companion.protocol.ApplySyncPrefsResponse
import me.xdan.aperture.companion.protocol.CompanionCommand
import me.xdan.aperture.companion.protocol.CompanionProtocol
import me.xdan.aperture.companion.protocol.DeviceKind
import me.xdan.aperture.companion.protocol.PairBody
import me.xdan.aperture.companion.protocol.PairRequest
import me.xdan.aperture.companion.protocol.PairResponse
import me.xdan.aperture.companion.protocol.RemoteSettingsSnapshot
import me.xdan.aperture.companion.protocol.TvState
import me.xdan.aperture.platform.KeyValueStores
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class RemoteTargetDevice(
    val tvId: String,
    val name: String,
    val host: String,
    val port: Int,
    val token: String,
    val deviceKind: String = DeviceKind.TV,
    val deviceOs: String = ""
) {
    val stableKey: String get() = tvId.ifBlank { "$host:$port" }
    val baseUrl: String get() = "http://${if (':' in host) "[$host]" else host}:$port"
}

/**
 * outbound companion controller used by Desktop Aperture (and testable on JVM) to pair with
 * and control other TV or PC Aperture instances on the LAN
 */
class CompanionControllerClient(
    stores: KeyValueStores,
    http: OkHttpClient
) {
    private val prefs = stores.open("companion_controller")
    private val json = CompanionProtocol.json
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val client = http.newBuilder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    val controllerId: String = prefs.getString("controller_id", null) ?: UUID.randomUUID().toString().also {
        prefs.edit().putString("controller_id", it).apply()
    }

    private val _targets = MutableStateFlow(loadTargets())
    val targets: StateFlow<List<RemoteTargetDevice>> = _targets.asStateFlow()

    suspend fun requestPairing(peer: LanPeer, controllerName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.encodeToString(PairRequest.serializer(), PairRequest(controllerId, controllerName))
            val req = Request.Builder()
                .url(peer.baseUrl + CompanionProtocol.PATH_PAIR_REQUEST)
                .post(payload.toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Pair request failed (${res.code})")
            }
        }
    }

    suspend fun pairWithCode(
        peer: LanPeer,
        code: String,
        controllerName: String
    ): Result<RemoteTargetDevice> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.encodeToString(PairBody.serializer(), PairBody(code.trim(), controllerId, controllerName))
            val req = Request.Builder()
                .url(peer.baseUrl + CompanionProtocol.PATH_PAIR)
                .post(payload.toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                val body = res.body.string()
                if (!res.isSuccessful) error("Pairing failed (${res.code})")
                val resp = json.decodeFromString(PairResponse.serializer(), body)
                val target = RemoteTargetDevice(
                    tvId = resp.tvId.ifBlank { peer.tvId },
                    name = resp.tvName.ifBlank { peer.name },
                    host = peer.host,
                    port = peer.port,
                    token = resp.token,
                    deviceKind = resp.deviceKind.ifBlank { peer.deviceKind },
                    deviceOs = resp.deviceOs.ifBlank { peer.deviceOs }
                )
                saveTarget(target)
                target
            }
        }
    }

    fun removeTarget(stableKey: String) {
        val next = _targets.value.filterNot { it.stableKey == stableKey }
        _targets.value = next
        prefs.edit().putString("targets", json.encodeToString(ListSerializer(RemoteTargetDevice.serializer()), next)).apply()
    }

    suspend fun fetchState(target: RemoteTargetDevice): Result<TvState> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(target.baseUrl + CompanionProtocol.PATH_STATE)
                .header("Authorization", "Bearer ${target.token}")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("State failed (${res.code})")
                json.decodeFromString(TvState.serializer(), res.body.string())
            }
        }
    }

    suspend fun fetchSettings(target: RemoteTargetDevice): Result<RemoteSettingsSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(target.baseUrl + CompanionProtocol.PATH_SETTINGS)
                .header("Authorization", "Bearer ${target.token}")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Settings failed (${res.code})")
                json.decodeFromString(RemoteSettingsSnapshot.serializer(), res.body.string())
            }
        }
    }

    suspend fun sendCommand(target: RemoteTargetDevice, command: CompanionCommand): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = json.encodeToString(CompanionCommand.serializer(), command)
            val req = Request.Builder()
                .url(target.baseUrl + CompanionProtocol.PATH_COMMAND)
                .header("Authorization", "Bearer ${target.token}")
                .post(body.toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Command failed (${res.code})")
            }
        }
    }

    /** pulls a versioned [ApertureSyncPrefs] snapshot from [target] via RequestSyncPrefs */
    suspend fun requestSyncPrefs(target: RemoteTargetDevice): Result<ApertureSyncPrefs> = withContext(Dispatchers.IO) {
        runCatching {
            val body = json.encodeToString(CompanionCommand.serializer(), CompanionCommand.RequestSyncPrefs)
            val req = Request.Builder()
                .url(target.baseUrl + CompanionProtocol.PATH_COMMAND)
                .header("Authorization", "Bearer ${target.token}")
                .post(body.toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("RequestSyncPrefs failed (${res.code})")
                json.decodeFromString(ApertureSyncPrefs.serializer(), res.body.string())
            }
        }
    }

    /** pushes a versioned [ApertureSyncPrefs] snapshot to [target] via ApplySyncPrefs */
    suspend fun applySyncPrefs(
        target: RemoteTargetDevice,
        prefs: ApertureSyncPrefs,
        forceOverwriteOlder: Boolean = false
    ): Result<ApplySyncPrefsResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val cmd = CompanionCommand.ApplySyncPrefs(prefs, forceOverwriteOlder)
            val body = json.encodeToString(CompanionCommand.serializer(), cmd)
            val req = Request.Builder()
                .url(target.baseUrl + CompanionProtocol.PATH_COMMAND)
                .header("Authorization", "Bearer ${target.token}")
                .post(body.toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("ApplySyncPrefs failed (${res.code})")
                json.decodeFromString(ApplySyncPrefsResponse.serializer(), res.body.string())
            }
        }
    }

    private fun saveTarget(target: RemoteTargetDevice) {
        val next = _targets.value.filterNot { it.stableKey == target.stableKey } + target
        _targets.value = next
        prefs.edit().putString("targets", json.encodeToString(ListSerializer(RemoteTargetDevice.serializer()), next)).apply()
    }

    private fun loadTargets(): List<RemoteTargetDevice> {
        val raw = prefs.getString("targets", null) ?: return emptyList()
        return runCatching { json.decodeFromString(ListSerializer(RemoteTargetDevice.serializer()), raw) }
            .getOrDefault(emptyList())
    }
}
