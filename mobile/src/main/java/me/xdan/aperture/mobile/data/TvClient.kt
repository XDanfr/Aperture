package me.xdan.aperture.mobile.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import me.xdan.aperture.companion.protocol.CompanionCommand
import me.xdan.aperture.companion.protocol.CompanionProtocol
import me.xdan.aperture.companion.protocol.PhoneColors
import me.xdan.aperture.companion.protocol.ErrorBody
import me.xdan.aperture.companion.protocol.LibrarySnapshot
import me.xdan.aperture.companion.protocol.PairBody
import me.xdan.aperture.companion.protocol.PairRequest
import me.xdan.aperture.companion.protocol.PairResponse
import me.xdan.aperture.companion.protocol.RemoteSettingsSnapshot
import me.xdan.aperture.companion.protocol.TvInfo
import me.xdan.aperture.companion.protocol.TvState
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

class TvApiException(val status: Int, val code: String?) : IOException("TV responded $status ${code.orEmpty()}")

/** thin HTTP client for the TV's companion endpoints */
class TvClient(private val http: OkHttpClient) {
    private val json = CompanionProtocol.json
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private val streamingHttp = http.newBuilder()
        // the TV sends a heartbeat every 15 s; anything longer means it went away
        .readTimeout(40, TimeUnit.SECONDS)
        .build()

    suspend fun info(baseUrl: String): TvInfo = get(baseUrl + CompanionProtocol.PATH_INFO, null, TvInfo.serializer())

    suspend fun requestPairing(baseUrl: String, deviceId: String, deviceName: String) {
        post(baseUrl + CompanionProtocol.PATH_PAIR_REQUEST, null, json.encodeToString(PairRequest.serializer(), PairRequest(deviceId, deviceName)))
    }

    suspend fun pair(baseUrl: String, code: String, deviceId: String, deviceName: String): PairResponse {
        val body = post(baseUrl + CompanionProtocol.PATH_PAIR, null, json.encodeToString(PairBody.serializer(), PairBody(code, deviceId, deviceName)))
        return json.decodeFromString(PairResponse.serializer(), body)
    }

    suspend fun unpair(tv: PairedTv) {
        post(tv.baseUrl + CompanionProtocol.PATH_UNPAIR, tv.token, "")
    }

    suspend fun state(tv: PairedTv): TvState = get(tv.baseUrl + CompanionProtocol.PATH_STATE, tv.token, TvState.serializer())

    suspend fun library(tv: PairedTv, profileId: Long? = null): LibrarySnapshot =
        get(tv.baseUrl + CompanionProtocol.PATH_LIBRARY, tv.token, LibrarySnapshot.serializer(), profileId)

    suspend fun command(tv: PairedTv, command: CompanionCommand, profileId: Long? = null) {
        post(tv.baseUrl + CompanionProtocol.PATH_COMMAND, tv.token, json.encodeToString(CompanionCommand.serializer(), command), profileId)
    }

    suspend fun reportColors(tv: PairedTv, colors: PhoneColors) {
        post(tv.baseUrl + CompanionProtocol.PATH_COLORS, tv.token, json.encodeToString(PhoneColors.serializer(), colors))
    }

    suspend fun settings(tv: PairedTv): RemoteSettingsSnapshot =
        get(tv.baseUrl + CompanionProtocol.PATH_SETTINGS, tv.token, RemoteSettingsSnapshot.serializer())

    suspend fun rescanLibrary(tv: PairedTv) {
        command(tv, CompanionCommand.RescanLibrary)
    }

    suspend fun updateSetting(tv: PairedTv, key: String, value: String) {
        command(tv, CompanionCommand.UpdateSetting(key, value))
    }

    /** blocks, delivering each TV state until the stream breaks */
    suspend fun streamState(tv: PairedTv, onState: suspend (TvState) -> Unit) = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(tv.baseUrl + CompanionProtocol.PATH_EVENTS)
            .header("Authorization", "Bearer ${tv.token}")
            .header("Accept", "text/event-stream")
            .build()
        executeCancellable(streamingHttp.newCall(request)) { response ->
            if (!response.isSuccessful) throw TvApiException(response.code, null)
            val source = response.body!!.source()
            var event: String? = null
            val data = StringBuilder()
            while (true) {
                currentCoroutineContext().ensureActive()
                val line = source.readUtf8Line() ?: throw IOException("Stream closed")
                when {
                    line.isEmpty() -> {
                        if (event == "state" && data.isNotEmpty()) {
                            onState(json.decodeFromString(TvState.serializer(), data.toString()))
                        }
                        event = null
                        data.clear()
                    }
                    line.startsWith("event:") -> event = line.removePrefix("event:").trim()
                    line.startsWith("data:") -> data.append(line.removePrefix("data:").trim())
                }
            }
        }
    }

    /** A JPEG frame of what the TV is playing at [positionMs], for chapter thumbnails; null if it has none. */
    suspend fun frame(tv: PairedTv, positionMs: Long): ByteArray? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(tv.baseUrl + CompanionProtocol.PATH_FRAME + positionMs)
            .header("Authorization", "Bearer ${tv.token}").build()
        runCatching { http.newCall(request).execute().use { if (it.isSuccessful) it.body?.bytes() else null } }.getOrNull()
    }

    private suspend fun <T> get(
        url: String,
        token: String?,
        serializer: KSerializer<T>,
        profileId: Long? = null
    ): T = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).apply {
            token?.let { header("Authorization", "Bearer $it") }
            profileId?.let { header(CompanionProtocol.HEADER_PROFILE_ID, it.toString()) }
        }.build()
        executeCancellable(http.newCall(request)) { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw TvApiException(response.code, errorCode(body))
            json.decodeFromString(serializer, body)
        }
    }

    private suspend fun post(
        url: String,
        token: String?,
        body: String,
        profileId: Long? = null
    ): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .post(body.toRequestBody(jsonType))
            .apply {
                token?.let { header("Authorization", "Bearer $it") }
                profileId?.let { header(CompanionProtocol.HEADER_PROFILE_ID, it.toString()) }
            }
            .build()
        executeCancellable(http.newCall(request)) { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw TvApiException(response.code, errorCode(text))
            text
        }
    }

    private suspend inline fun <T> executeCancellable(call: Call, block: (Response) -> T): T {
        val context = currentCoroutineContext()
        val handle = context[Job]?.invokeOnCompletion { cause ->
            if (cause != null) call.cancel()
        }
        return try {
            call.execute().use(block)
        } catch (e: IOException) {
            context.ensureActive()
            throw e
        } finally {
            handle?.dispose()
        }
    }

    private fun errorCode(body: String): String? =
        runCatching { json.decodeFromString(ErrorBody.serializer(), body).error }.getOrNull()
}
