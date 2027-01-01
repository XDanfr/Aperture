package me.xdan.aperture.mobile.data

import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import me.xdan.aperture.companion.protocol.CollectionKind
import me.xdan.aperture.companion.protocol.CompanionCollection
import me.xdan.aperture.companion.protocol.CompanionMedia
import me.xdan.aperture.companion.protocol.CompanionMediaType
import me.xdan.aperture.companion.protocol.LibrarySnapshot
import me.xdan.aperture.companion.protocol.MediaSource
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.authenticationApi
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.jellyfin.sdk.api.client.extensions.systemApi
import org.jellyfin.sdk.api.client.extensions.userViewApi
import org.jellyfin.sdk.createJellyfin
import org.jellyfin.sdk.model.ClientInfo
import org.jellyfin.sdk.model.DeviceInfo
import org.jellyfin.sdk.model.api.AuthenticateUserByName
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.PlaybackOrder
import org.jellyfin.sdk.model.api.PlaybackProgressInfo
import org.jellyfin.sdk.model.api.PlaybackStartInfo
import org.jellyfin.sdk.model.api.PlaybackStopInfo
import org.jellyfin.sdk.model.api.RepeatMode
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class MobileJellyfinSession(
    val serverUrl: String,
    val serverName: String,
    val userId: String,
    val userName: String,
    val accessToken: String
)

data class MobilePlaybackItem(
    val media: CompanionMedia,
    val jellyfinItemId: String,
    val streamUrl: String,
    val startPositionMs: Long
)

/**
 * direct Jellyfin client for Android mobile: lets the phone sign in, browse libraries
 * in the exact same [LibrarySnapshot] shape as paired TVs, and stream via Media3/ExoPlayer
 */
class MobileJellyfinRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("mobile_jellyfin", Context.MODE_PRIVATE)
    private val deviceId = prefs.getString("device_id", null) ?: UUID.randomUUID().toString().also {
        prefs.edit().putString("device_id", it).apply()
    }
    private val jellyfin = createJellyfin {
        this.context = appContext
        clientInfo = ClientInfo(name = "Aperture Mobile", version = "0.5.0")
        deviceInfo = DeviceInfo(id = deviceId, name = Build.MODEL ?: "Android Phone")
    }

    private val _session = MutableStateFlow(loadSession())
    val session: StateFlow<MobileJellyfinSession?> = _session.asStateFlow()

    private val _library = MutableStateFlow<LibrarySnapshot?>(null)
    val library: StateFlow<LibrarySnapshot?> = _library.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val itemIdMap = ConcurrentHashMap<Long, String>()

    fun isSignedIn(): Boolean = _session.value != null

    private fun apiFor(session: MobileJellyfinSession): ApiClient =
        jellyfin.createApi(baseUrl = session.serverUrl, accessToken = session.accessToken)

    suspend fun signIn(serverUrlInput: String, username: String, password: String): Result<MobileJellyfinSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = normaliseUrl(serverUrlInput)
                val anon = jellyfin.createApi(baseUrl = baseUrl)
                val info = anon.systemApi.getPublicSystemInfo().content
                val result = anon.authenticationApi
                    .authenticateUserByName(AuthenticateUserByName(username = username.trim(), pw = password))
                    .content
                val token = requireNotNull(result.accessToken) { "Server returned no access token" }
                val user = requireNotNull(result.user) { "Server returned no user" }
                val session = MobileJellyfinSession(
                    serverUrl = baseUrl,
                    serverName = info.serverName ?: "Jellyfin",
                    userId = user.id.toString(),
                    userName = user.name ?: username.trim(),
                    accessToken = token
                )
                saveSession(session)
                _session.value = session
                refreshLibrary()
                session
            }
        }

    fun signOut() {
        prefs.edit().remove("session_url").remove("session_name").remove("session_uid").remove("session_user").remove("session_token").apply()
        _session.value = null
        _library.value = null
        itemIdMap.clear()
    }

    suspend fun refreshLibrary(): Result<LibrarySnapshot> = withContext(Dispatchers.IO) {
        val current = _session.value ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        _loading.value = true
        runCatching {
            val api = apiFor(current)
            val userUuid = UUID.fromString(current.userId)
            val views = api.userViewApi.getUserViews(userId = userUuid).content.items
            val collections = views.mapNotNull { view ->
                val rawType = view.collectionType?.serialName?.lowercase() ?: return@mapNotNull null
                val (kind, icon) = when (rawType) {
                    "movies" -> CollectionKind.MOVIES to "movie"
                    "tvshows" -> CollectionKind.SHOWS to "tv"
                    "homevideos" -> CollectionKind.HOME_VIDEOS to "videocam"
                    else -> return@mapNotNull null
                }
                CompanionCollection(key = "library:${view.id}", name = view.name.orEmpty().ifBlank { rawType }, kind = kind, icon = icon)
            }
            val items = api.libraryApi.getItems(
                userId = userUuid,
                includeItemTypes = setOf(BaseItemKind.MOVIE, BaseItemKind.EPISODE),
                recursive = true,
                enableUserData = true,
                fields = setOf(ItemFields.OVERVIEW, ItemFields.DATE_CREATED, ItemFields.MEDIA_SOURCES)
            ).content.items.map { dto ->
                val rawId = dto.id.toString()
                val companionId = stableNegativeId(rawId)
                itemIdMap[companionId] = rawId
                val isEp = dto.type == BaseItemKind.EPISODE
                val base = current.serverUrl.trimEnd('/')
                val posterId = (if (isEp) dto.seriesId ?: dto.id else dto.id).toString()
                val backdropId = (if (isEp) dto.seriesId ?: dto.id else dto.id).toString()
                CompanionMedia(
                    id = companionId,
                    type = if (isEp) CompanionMediaType.EPISODE else CompanionMediaType.MOVIE,
                    title = if (isEp) dto.seriesName ?: dto.name.orEmpty() else dto.name.orEmpty(),
                    year = dto.productionYear,
                    overview = dto.overview,
                    posterPath = "$base/Items/$posterId/Images/Primary?maxWidth=480&quality=90",
                    backdropPath = "$base/Items/$backdropId/Images/Backdrop/0?maxWidth=1280&quality=85",
                    stillPath = if (isEp) "$base/Items/$rawId/Images/Primary?maxWidth=640&quality=85" else null,
                    seasonNumber = dto.parentIndexNumber,
                    episodeNumber = dto.indexNumber,
                    episodeTitle = if (isEp) dto.name else null,
                    episodeOverview = if (isEp) dto.overview else null,
                    durationMs = dto.runTimeTicks?.div(10_000L),
                    positionMs = dto.userData?.playbackPositionTicks?.div(10_000L)?.takeIf { it > 0 },
                    lastWatchedAt = null,
                    completed = dto.userData?.played == true,
                    isFavorite = dto.userData?.isFavorite == true,
                    dateAdded = 0L,
                    source = MediaSource.JELLYFIN,
                    collection = null
                )
            }
            val snapshot = LibrarySnapshot(
                revision = System.currentTimeMillis(),
                items = items,
                collections = collections
            )
            _library.value = snapshot
            snapshot
        }.also {
            _loading.value = false
        }
    }

    fun resolvePlaybackItem(media: CompanionMedia, fromStart: Boolean): MobilePlaybackItem? {
        val current = _session.value ?: return null
        val itemId = itemIdMap[media.id] ?: return null
        val base = current.serverUrl.trimEnd('/')
        val url = "$base/Videos/$itemId/stream?static=true&api_key=${current.accessToken}"
        val startMs = if (fromStart) 0L else (media.positionMs ?: 0L)
        return MobilePlaybackItem(media = media, jellyfinItemId = itemId, streamUrl = url, startPositionMs = startMs)
    }

    suspend fun reportStart(itemId: String, positionMs: Long) = withContext(Dispatchers.IO) {
        val current = _session.value ?: return@withContext
        runCatching {
            apiFor(current).sessionApi.reportPlaybackStart(
                PlaybackStartInfo(
                    itemId = UUID.fromString(itemId),
                    positionTicks = positionMs * 10_000L,
                    canSeek = true,
                    isPaused = false,
                    isMuted = false,
                    playMethod = PlayMethod.DIRECT_STREAM,
                    repeatMode = RepeatMode.REPEAT_NONE,
                    playbackOrder = PlaybackOrder.DEFAULT
                )
            )
        }
    }

    suspend fun reportProgress(itemId: String, positionMs: Long, isPaused: Boolean) = withContext(Dispatchers.IO) {
        val current = _session.value ?: return@withContext
        runCatching {
            apiFor(current).sessionApi.reportPlaybackProgress(
                PlaybackProgressInfo(
                    itemId = UUID.fromString(itemId),
                    positionTicks = positionMs * 10_000L,
                    canSeek = true,
                    isPaused = isPaused,
                    isMuted = false,
                    playMethod = PlayMethod.DIRECT_STREAM,
                    repeatMode = RepeatMode.REPEAT_NONE,
                    playbackOrder = PlaybackOrder.DEFAULT
                )
            )
        }
    }

    suspend fun reportStop(itemId: String, positionMs: Long) = withContext(Dispatchers.IO) {
        val current = _session.value ?: return@withContext
        runCatching {
            apiFor(current).sessionApi.reportPlaybackStopped(
                PlaybackStopInfo(
                    itemId = UUID.fromString(itemId),
                    positionTicks = positionMs * 10_000L,
                    failed = false
                )
            )
        }
    }

    private fun stableNegativeId(itemId: String): Long {
        val hash = itemId.hashCode().toLong()
        return if (hash == 0L) -1L else -kotlin.math.abs(hash)
    }

    private fun normaliseUrl(input: String): String {
        var url = input.trim().trimEnd('/')
        if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
            url = "http://$url"
        }
        if (url.endsWith("/web", ignoreCase = true)) url = url.dropLast(4)
        return url.trimEnd('/')
    }

    private fun saveSession(s: MobileJellyfinSession) {
        prefs.edit()
            .putString("session_url", s.serverUrl)
            .putString("session_name", s.serverName)
            .putString("session_uid", s.userId)
            .putString("session_user", s.userName)
            .putString("session_token", s.accessToken)
            .apply()
    }

    private fun loadSession(): MobileJellyfinSession? {
        val url = prefs.getString("session_url", null) ?: return null
        val uid = prefs.getString("session_uid", null) ?: return null
        val token = prefs.getString("session_token", null) ?: return null
        return MobileJellyfinSession(
            serverUrl = url,
            serverName = prefs.getString("session_name", "Jellyfin").orEmpty().ifBlank { "Jellyfin" },
            userId = uid,
            userName = prefs.getString("session_user", "").orEmpty(),
            accessToken = token
        )
    }
}
