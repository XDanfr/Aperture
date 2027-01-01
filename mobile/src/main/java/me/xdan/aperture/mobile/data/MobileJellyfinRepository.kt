package me.xdan.aperture.mobile.data

import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import me.xdan.aperture.companion.protocol.CollectionKind
import me.xdan.aperture.companion.protocol.CompanionCollection
import me.xdan.aperture.companion.protocol.CompanionMedia
import me.xdan.aperture.companion.protocol.CompanionMediaType
import me.xdan.aperture.companion.protocol.LibrarySnapshot
import me.xdan.aperture.companion.protocol.MediaSource
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.authenticationApi
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.mediaInfoApi
import org.jellyfin.sdk.api.client.extensions.mediaSegmentApi
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.jellyfin.sdk.api.client.extensions.systemApi
import org.jellyfin.sdk.api.client.extensions.userApi
import org.jellyfin.sdk.api.client.extensions.userDataApi
import org.jellyfin.sdk.api.client.extensions.userViewApi
import org.jellyfin.sdk.createJellyfin
import org.jellyfin.sdk.model.ClientInfo
import org.jellyfin.sdk.model.DeviceInfo
import org.jellyfin.sdk.model.api.AuthenticateUserByName
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.DeviceProfile
import org.jellyfin.sdk.model.api.DirectPlayProfile
import org.jellyfin.sdk.model.api.DlnaProfileType
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.MediaSegmentType
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaStreamProtocol
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.PlaybackInfoDto
import org.jellyfin.sdk.model.api.PlaybackOrder
import org.jellyfin.sdk.model.api.PlaybackProgressInfo
import org.jellyfin.sdk.model.api.PlaybackStartInfo
import org.jellyfin.sdk.model.api.PlaybackStopInfo
import org.jellyfin.sdk.model.api.QuickConnectDto
import org.jellyfin.sdk.model.api.RepeatMode
import org.jellyfin.sdk.model.api.SubtitleDeliveryMethod
import org.jellyfin.sdk.model.api.SubtitleProfile
import org.jellyfin.sdk.model.api.TranscodingProfile
import java.net.HttpURLConnection
import java.net.URL
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import java.time.ZoneOffset
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class MobileJellyfinSession(
    val serverUrl: String,
    val serverName: String,
    val userId: String,
    val userName: String,
    val accessToken: String
)

data class DiscoveredMobileJellyfinServer(
    val id: String,
    val name: String,
    val address: String
)

data class MobileJellyfinUser(
    val id: String,
    val name: String,
    val hasPassword: Boolean,
    val serverUrl: String,
    val serverName: String,
    val isSignedIn: Boolean
)

data class MobileQuickConnectSession(
    val serverUrl: String,
    val serverName: String,
    val code: String,
    val secret: String
)

data class MobileServerSubtitle(
    val url: String,
    val mimeType: String,
    val label: String,
    val language: String?,
    val isDefault: Boolean
)

enum class MobileSegmentKind(val label: String, val autoSkippable: Boolean) {
    INTRO("Skip Intro", true),
    RECAP("Skip Recap", true),
    PREVIEW("Skip Preview", true),
    COMMERCIAL("Skip Ad", true),
    OUTRO("Skip Credits", false)
}

data class MobileMediaSegment(
    val kind: MobileSegmentKind,
    val startMs: Long,
    val endMs: Long
)

data class MobileChapter(
    val name: String,
    val startMs: Long
)

data class MobilePlaybackItem(
    val media: CompanionMedia,
    val jellyfinItemId: String,
    val mediaSourceId: String,
    val playSessionId: String?,
    val playMethod: PlayMethod,
    val streamUrl: String,
    val startPositionMs: Long,
    val subtitles: List<MobileServerSubtitle> = emptyList(),
    val segments: List<MobileMediaSegment> = emptyList(),
    val chapters: List<MobileChapter> = emptyList(),
    val nextEpisode: CompanionMedia? = null
)

/**
 * direct Jellyfin client for Android mobile: discovers LAN servers, supports Quick Connect
 * and password sign-in, keeps cached multi-user tokens per server, and streams via ExoPlayer
 */
class MobileJellyfinRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("mobile_jellyfin", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val deviceId = prefs.getString("device_id", null) ?: UUID.randomUUID().toString().also {
        prefs.edit().putString("device_id", it).apply()
    }
    private val jellyfin = createJellyfin {
        this.context = appContext
        clientInfo = ClientInfo(name = "Aperture", version = "0.5.0")
        deviceInfo = DeviceInfo(id = deviceId, name = Build.MODEL ?: "Android Phone")
    }

    private val _sessions = MutableStateFlow(loadSessions())
    val sessions: StateFlow<List<MobileJellyfinSession>> = _sessions.asStateFlow()

    private val _session = MutableStateFlow(loadActiveSession(_sessions.value))
    val session: StateFlow<MobileJellyfinSession?> = _session.asStateFlow()

    private val _serverUsers = MutableStateFlow<List<MobileJellyfinUser>>(emptyList())
    val serverUsers: StateFlow<List<MobileJellyfinUser>> = _serverUsers.asStateFlow()

    private val _library = MutableStateFlow<LibrarySnapshot?>(null)
    val library: StateFlow<LibrarySnapshot?> = _library.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val itemIdMap = ConcurrentHashMap<Long, String>()

    fun isSignedIn(): Boolean = _session.value != null

    private fun apiFor(session: MobileJellyfinSession): ApiClient =
        jellyfin.createApi(baseUrl = session.serverUrl, accessToken = session.accessToken)

    @Serializable
    private data class DiscoveryReply(
        @SerialName("Address") val address: String? = null,
        @SerialName("Id") val id: String? = null,
        @SerialName("Name") val name: String? = null
    )

    /** broadcasts "who is JellyfinServer?" on port 7359 across every active subnet */
    fun discoverServers(rounds: Int = 3): Flow<DiscoveredMobileJellyfinServer> = flow {
        DatagramSocket().use { socket ->
            socket.broadcast = true
            socket.soTimeout = 800
            val targets = broadcastAddresses()
            val seen = mutableSetOf<String>()
            repeat(rounds) {
                targets.forEach { addr ->
                    runCatching {
                        val bytes = DISCOVERY_MESSAGE.toByteArray()
                        socket.send(DatagramPacket(bytes, bytes.size, addr, DISCOVERY_PORT))
                    }
                }
                var replies = 0
                while (replies < 32 && currentCoroutineContext().isActive) {
                    val buffer = ByteArray(2048)
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(packet)
                    } catch (_: SocketTimeoutException) {
                        break
                    }
                    replies++
                    val reply = runCatching {
                        json.decodeFromString<DiscoveryReply>(String(packet.data, 0, packet.length))
                    }.getOrNull() ?: continue
                    val id = reply.id ?: continue
                    if (!seen.add(id)) continue
                    val address = reply.address?.takeIf { it.isNotBlank() }
                        ?: "http://${packet.address.hostAddress}:8096"
                    emit(DiscoveredMobileJellyfinServer(id, reply.name ?: "Jellyfin", normaliseUrl(address)))
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun probeServer(serverUrlInput: String): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normaliseUrl(serverUrlInput)
            val info = jellyfin.createApi(baseUrl = baseUrl).systemApi.getPublicSystemInfo().content
            require(!info.id.isNullOrBlank()) { "That address isn't a Jellyfin server" }
            baseUrl to (info.serverName ?: "Jellyfin")
        }
    }

    suspend fun fetchPublicUsers(serverUrlInput: String, serverNameHint: String = "Jellyfin"): Result<List<MobileJellyfinUser>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = normaliseUrl(serverUrlInput)
                val cached = _sessions.value.filter { normaliseUrl(it.serverUrl).equals(baseUrl, ignoreCase = true) }
                val cachedById = cached.associateBy { it.userId.lowercase() }
                val serverName = cached.firstOrNull()?.serverName ?: serverNameHint
                val publicUsers = runCatching {
                    jellyfin.createApi(baseUrl = baseUrl).userApi.getPublicUsers().content
                }.getOrDefault(emptyList())
                val merged = linkedMapOf<String, MobileJellyfinUser>()
                publicUsers.forEach { dto ->
                    val uid = dto.id.toString()
                    @Suppress("DEPRECATION")
                    val hasPw = dto.hasPassword == true
                    merged[uid.lowercase()] = MobileJellyfinUser(
                        id = uid,
                        name = dto.name.orEmpty().ifBlank { "Jellyfin User" },
                        hasPassword = hasPw,
                        serverUrl = baseUrl,
                        serverName = serverName,
                        isSignedIn = cachedById.containsKey(uid.lowercase())
                    )
                }
                cached.forEach { s ->
                    val key = s.userId.lowercase()
                    val existing = merged[key]
                    merged[key] = MobileJellyfinUser(
                        id = s.userId,
                        name = existing?.name ?: s.userName,
                        hasPassword = existing?.hasPassword ?: true,
                        serverUrl = s.serverUrl,
                        serverName = s.serverName,
                        isSignedIn = true
                    )
                }
                val sorted = merged.values.sortedBy { it.name.lowercase() }
                if (_session.value?.let { normaliseUrl(it.serverUrl).equals(baseUrl, ignoreCase = true) } == true) {
                    _serverUsers.value = sorted
                }
                sorted
            }
        }

    suspend fun refreshServerUsers() {
        val current = _session.value ?: return
        fetchPublicUsers(current.serverUrl, current.serverName)
    }

    suspend fun startQuickConnect(serverUrlInput: String): Result<MobileQuickConnectSession> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normaliseUrl(serverUrlInput)
            val api = jellyfin.createApi(baseUrl = baseUrl)
            val info = api.systemApi.getPublicSystemInfo().content
            val enabled = runCatching { api.authenticationApi.getQuickConnectEnabled().content }.getOrDefault(false)
            if (!enabled) error("Quick Connect is turned off on this server")
            val initiated = api.authenticationApi.initiateQuickConnect().content
            MobileQuickConnectSession(
                serverUrl = baseUrl,
                serverName = info.serverName ?: "Jellyfin",
                code = initiated.code,
                secret = initiated.secret
            )
        }
    }

    suspend fun awaitQuickConnect(qc: MobileQuickConnectSession, pollMs: Long = 2_500L): Result<MobileJellyfinSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val api = jellyfin.createApi(baseUrl = qc.serverUrl)
                while (currentCoroutineContext().isActive) {
                    val state = api.authenticationApi.getQuickConnectState(qc.secret).content
                    if (state.authenticated) break
                    delay(pollMs)
                }
                val auth = api.authenticationApi
                    .authenticateWithQuickConnect(QuickConnectDto(secret = qc.secret))
                    .content
                val token = requireNotNull(auth.accessToken) { "Server returned no access token" }
                val user = requireNotNull(auth.user) { "Server returned no user" }
                val session = MobileJellyfinSession(
                    serverUrl = qc.serverUrl,
                    serverName = qc.serverName,
                    userId = user.id.toString(),
                    userName = user.name ?: "Jellyfin User",
                    accessToken = token
                )
                saveSession(session)
                refreshLibrary()
                fetchPublicUsers(session.serverUrl, session.serverName)
                session
            }
        }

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
                refreshLibrary()
                fetchPublicUsers(session.serverUrl, session.serverName)
                session
            }
        }

    /** switches immediately to a previously signed-in Jellyfin profile; returns false if auth is needed */
    suspend fun switchToCachedUser(userId: String): Boolean {
        val target = _sessions.value.firstOrNull { it.userId.equals(userId, ignoreCase = true) } ?: return false
        _session.value = target
        prefs.edit().putString("active_uid", target.userId).apply()
        refreshLibrary()
        fetchPublicUsers(target.serverUrl, target.serverName)
        return true
    }

    fun signOut() {
        val current = _session.value
        val remaining = if (current != null) {
            _sessions.value.filterNot { it.userId.equals(current.userId, ignoreCase = true) }
        } else {
            emptyList()
        }
        persistSessions(remaining)
        val next = remaining.firstOrNull()
        _session.value = next
        if (next == null) {
            prefs.edit().remove("active_uid")
                .remove("session_url").remove("session_name").remove("session_uid")
                .remove("session_user").remove("session_token").apply()
            _library.value = null
            _serverUsers.value = emptyList()
            itemIdMap.clear()
        } else {
            prefs.edit().putString("active_uid", next.userId).apply()
        }
    }

    suspend fun refreshLibrary(): Result<LibrarySnapshot> = withContext(Dispatchers.IO) {
        val current = _session.value ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        _loading.value = true
        runCatching {
            val api = apiFor(current)
            val userUuid = UUID.fromString(current.userId)
            val base = current.serverUrl.trimEnd('/')
            val views = api.userViewApi.getUserViews(userId = userUuid).content.items
            val indexableTypes = setOf("movies", "tvshows", "homevideos", "boxsets", "mixed", null)
            val indexedViews = views.filter { it.collectionType?.serialName?.lowercase() in indexableTypes }

            val collections = indexedViews.map { view ->
                val rawType = view.collectionType?.serialName?.lowercase()
                val rawName = view.name.orEmpty()
                val isDiscoverView = (rawType == null || rawType == "mixed") && rawName.contains("discover", ignoreCase = true)
                val (kind, icon) = when {
                    rawType == "movies" -> CollectionKind.MOVIES to "movie"
                    rawType == "tvshows" -> CollectionKind.SHOWS to "tv"
                    rawType == "homevideos" -> CollectionKind.HOME_VIDEOS to "videocam"
                    isDiscoverView -> CollectionKind.DISCOVER to "explore"
                    else -> CollectionKind.OTHER to "folder"
                }
                CompanionCollection(
                    key = "library:${view.id}",
                    name = rawName.ifBlank { rawType ?: "Library" },
                    kind = kind,
                    icon = icon
                )
            }
            val discoverKeys = collections.filter { it.kind == CollectionKind.DISCOVER }.map { it.key }.toSet()

            val perLibraryRaw: List<Pair<String, List<BaseItemDto>>> = coroutineScope {
                indexedViews.map { view ->
                    async {
                        val libKey = "library:${view.id}"
                        val collected = mutableListOf<BaseItemDto>()
                        var start = 0
                        while (true) {
                            val page = api.libraryApi.getItems(
                                userId = userUuid,
                                parentId = view.id,
                                includeItemTypes = setOf(BaseItemKind.MOVIE, BaseItemKind.EPISODE, BaseItemKind.SERIES, BaseItemKind.VIDEO),
                                recursive = true,
                                enableUserData = true,
                                fields = setOf(ItemFields.OVERVIEW, ItemFields.DATE_CREATED, ItemFields.SORT_NAME),
                                imageTypeLimit = 1,
                                enableImageTypes = listOf(ImageType.PRIMARY, ImageType.BACKDROP, ImageType.THUMB, ImageType.LOGO),
                                sortBy = listOf(ItemSortBy.DATE_CREATED, ItemSortBy.SORT_NAME),
                                startIndex = start,
                                limit = PAGE_SIZE,
                                enableTotalRecordCount = true
                            ).content
                            collected.addAll(page.items)
                            start += page.items.size
                            if (page.items.size < PAGE_SIZE || start >= page.totalRecordCount) break
                        }
                        libKey to collected
                    }
                }.awaitAll()
            }

            val showOverviews = mutableMapOf<String, String?>()
            for ((_, dtos) in perLibraryRaw) {
                for (dto in dtos) {
                    if (dto.type == BaseItemKind.SERIES && !dto.overview.isNullOrBlank()) {
                        showOverviews[dto.id.toString()] = dto.overview
                    }
                }
            }

            val allItems = mutableListOf<CompanionMedia>()
            for ((libKey, dtos) in perLibraryRaw) {
                val isDiscoverLib = libKey in discoverKeys
                for (dto in dtos) {
                    if (isDiscoverLib) {
                        if (dto.type != BaseItemKind.MOVIE && dto.type != BaseItemKind.SERIES) continue
                    } else {
                        if (dto.type != BaseItemKind.MOVIE && dto.type != BaseItemKind.EPISODE && dto.type != BaseItemKind.VIDEO) continue
                    }
                    val rawId = dto.id.toString()
                    val companionId = stableNegativeId(rawId)
                    itemIdMap[companionId] = rawId
                    val isEp = dto.type == BaseItemKind.EPISODE
                    val isSeries = dto.type == BaseItemKind.SERIES
                    val posterId = (if (isEp) dto.seriesId ?: dto.id else dto.id).toString()
                    val backdropId = (if (isEp) dto.seriesId ?: dto.id else dto.id).toString()
                    val logoPath = when {
                        dto.imageTags?.containsKey(ImageType.LOGO) == true -> "$base/Items/$rawId/Images/Logo?maxWidth=600&quality=90"
                        dto.parentLogoItemId != null -> "$base/Items/${dto.parentLogoItemId}/Images/Logo?maxWidth=600&quality=90"
                        else -> null
                    }
                    val mediaType = when {
                        isEp -> CompanionMediaType.EPISODE
                        isSeries -> CompanionMediaType.TV_SHOW
                        else -> CompanionMediaType.MOVIE
                    }
                    allItems.add(
                        CompanionMedia(
                            id = companionId,
                            type = mediaType,
                            title = if (isEp) dto.seriesName ?: dto.name.orEmpty() else dto.name.orEmpty(),
                            year = dto.productionYear,
                            overview = if (isEp) dto.seriesId?.toString()?.let { showOverviews[it] } ?: dto.overview else dto.overview,
                            posterPath = "$base/Items/$posterId/Images/Primary?maxWidth=480&quality=90",
                            backdropPath = "$base/Items/$backdropId/Images/Backdrop/0?maxWidth=1280&quality=85",
                            logoPath = logoPath,
                            stillPath = if (isEp) "$base/Items/$rawId/Images/Primary?maxWidth=640&quality=85" else null,
                            seasonNumber = dto.parentIndexNumber,
                            episodeNumber = dto.indexNumber,
                            episodeTitle = if (isEp) dto.name else null,
                            episodeOverview = if (isEp) dto.overview else null,
                            durationMs = dto.runTimeTicks?.div(10_000L),
                            positionMs = dto.userData?.playbackPositionTicks?.div(10_000L)?.takeIf { it > 0 },
                            lastWatchedAt = dto.userData?.lastPlayedDate?.toInstant(ZoneOffset.UTC)?.toEpochMilli(),
                            completed = dto.userData?.played == true,
                            isFavorite = dto.userData?.isFavorite == true,
                            dateAdded = dto.dateCreated?.toInstant(ZoneOffset.UTC)?.toEpochMilli() ?: 0L,
                            source = MediaSource.JELLYFIN,
                            collection = libKey
                        )
                    )
                }
            }

            val snapshot = LibrarySnapshot(
                revision = System.currentTimeMillis(),
                items = allItems.distinctBy { it.id },
                collections = collections
            )
            _library.value = snapshot
            snapshot
        }.also {
            _loading.value = false
        }
    }

    suspend fun setFavorite(mediaId: Long, favorite: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val current = _session.value ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        val itemId = itemIdMap[mediaId] ?: return@withContext Result.failure(IllegalArgumentException("Unknown item"))
        val before = _library.value
        if (before != null) {
            _library.value = before.copy(
                items = before.items.map { if (it.id == mediaId) it.copy(isFavorite = favorite) else it }
            )
        }
        runCatching {
            val api = apiFor(current)
            val uuid = UUID.fromString(itemId)
            if (favorite) api.userDataApi.markFavoriteItem(uuid) else api.userDataApi.unmarkFavoriteItem(uuid)
            Unit
        }.onFailure {
            if (before != null) _library.value = before
        }
    }

    /**
     * asks Jellyfin for the best stream (direct play, direct stream, or HLS transcode),
     * side-loaded external subtitles, skippable segments, and chapters
     */
    suspend fun preparePlayback(
        media: CompanionMedia,
        fromStart: Boolean,
        allowDirect: Boolean = true,
        nextEpisode: CompanionMedia? = null
    ): Result<MobilePlaybackItem> = withContext(Dispatchers.IO) {
        val current = _session.value ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        val itemId = itemIdMap[media.id] ?: return@withContext Result.failure(IllegalArgumentException("Unknown item"))
        runCatching {
            val api = apiFor(current)
            val uuid = UUID.fromString(itemId)
            val startMs = if (fromStart) 0L else (media.positionMs ?: 0L).coerceAtLeast(0L)
            val info = api.mediaInfoApi.getPostedPlaybackInfo(
                uuid,
                PlaybackInfoDto(
                    userId = UUID.fromString(current.userId),
                    maxStreamingBitrate = MAX_BITRATE,
                    startTimeTicks = startMs * 10_000L,
                    deviceProfile = mobileDeviceProfile(),
                    enableDirectPlay = allowDirect,
                    enableDirectStream = allowDirect,
                    enableTranscoding = true,
                    allowVideoStreamCopy = true,
                    allowAudioStreamCopy = true,
                    autoOpenLiveStream = false
                )
            ).content
            val source = info.mediaSources.firstOrNull() ?: error("Server returned no playable media source")
            val sourceId = source.id ?: itemId
            val (url, method) = streamUrl(current, itemId, source, info.playSessionId)
                ?: error("Server offered no compatible stream")
            val externalSubs = extractExternalSubtitles(current, source)
            val segmentsDeferred = async { fetchSegments(api, current, itemId, uuid) }
            val chaptersDeferred = async { fetchChapters(api, uuid) }
            val segments = segmentsDeferred.await()
            val chapters = chaptersDeferred.await()
            MobilePlaybackItem(
                media = media.copy(durationMs = source.runTimeTicks?.div(10_000L) ?: media.durationMs),
                jellyfinItemId = itemId,
                mediaSourceId = sourceId,
                playSessionId = info.playSessionId,
                playMethod = method,
                streamUrl = url,
                startPositionMs = startMs,
                subtitles = externalSubs,
                segments = segments,
                chapters = chapters,
                nextEpisode = nextEpisode
            )
        }
    }

    fun resolvePlaybackItem(media: CompanionMedia, fromStart: Boolean, nextEpisode: CompanionMedia? = null): MobilePlaybackItem? {
        val current = _session.value ?: return null
        val itemId = itemIdMap[media.id] ?: return null
        val base = current.serverUrl.trimEnd('/')
        val url = "$base/Videos/$itemId/stream?static=true&api_key=${current.accessToken}"
        val startMs = if (fromStart) 0L else (media.positionMs ?: 0L)
        return MobilePlaybackItem(
            media = media,
            jellyfinItemId = itemId,
            mediaSourceId = itemId,
            playSessionId = null,
            playMethod = PlayMethod.DIRECT_STREAM,
            streamUrl = url,
            startPositionMs = startMs,
            nextEpisode = nextEpisode
        )
    }

    private fun streamUrl(
        session: MobileJellyfinSession,
        itemId: String,
        source: MediaSourceInfo,
        playSessionId: String?
    ): Pair<String, PlayMethod>? {
        val base = session.serverUrl.trimEnd('/')
        val token = session.accessToken
        return when {
            source.supportsDirectPlay || source.supportsDirectStream -> {
                val params = listOfNotNull(
                    "static=true",
                    "mediaSourceId=${source.id ?: itemId}",
                    source.eTag?.let { "tag=$it" },
                    playSessionId?.let { "playSessionId=$it" },
                    "api_key=$token"
                ).joinToString("&")
                "$base/Videos/$itemId/stream?$params" to
                    if (source.supportsDirectPlay) PlayMethod.DIRECT_PLAY else PlayMethod.DIRECT_STREAM
            }
            source.supportsTranscoding && source.transcodingUrl != null -> {
                val path = source.transcodingUrl!!
                val withKey = if ("api_key=" in path || "ApiKey=" in path) path else "$path&api_key=$token"
                "$base$withKey" to PlayMethod.TRANSCODE
            }
            else -> null
        }
    }

    private fun extractExternalSubtitles(
        session: MobileJellyfinSession,
        source: MediaSourceInfo
    ): List<MobileServerSubtitle> {
        val base = session.serverUrl.trimEnd('/')
        val token = session.accessToken
        return source.mediaStreams.orEmpty()
            .filter {
                it.type == MediaStreamType.SUBTITLE &&
                    it.deliveryMethod == SubtitleDeliveryMethod.EXTERNAL &&
                    it.deliveryUrl != null
            }
            .map { stream ->
                val rawUrl = stream.deliveryUrl!!.let { if (it.startsWith("http")) it else base + it }
                MobileServerSubtitle(
                    url = if ("api_key=" in rawUrl) rawUrl else rawUrl + (if ('?' in rawUrl) "&" else "?") + "api_key=$token",
                    mimeType = when (stream.codec?.lowercase()) {
                        "ass", "ssa" -> "text/x-ssa"
                        "vtt", "webvtt" -> "text/vtt"
                        "ttml" -> "application/ttml+xml"
                        else -> "application/x-subrip"
                    },
                    label = stream.displayTitle ?: stream.language ?: "Subtitles",
                    language = stream.language,
                    isDefault = stream.index == source.defaultSubtitleStreamIndex
                )
            }
    }

    private suspend fun fetchSegments(
        api: ApiClient,
        session: MobileJellyfinSession,
        itemId: String,
        uuid: UUID
    ): List<MobileMediaSegment> {
        val fromServer = runCatching {
            api.mediaSegmentApi.getItemSegments(uuid).content.items.mapNotNull { dto ->
                val kind = when (dto.type) {
                    MediaSegmentType.INTRO -> MobileSegmentKind.INTRO
                    MediaSegmentType.RECAP -> MobileSegmentKind.RECAP
                    MediaSegmentType.PREVIEW -> MobileSegmentKind.PREVIEW
                    MediaSegmentType.COMMERCIAL -> MobileSegmentKind.COMMERCIAL
                    MediaSegmentType.OUTRO -> MobileSegmentKind.OUTRO
                    else -> null
                } ?: return@mapNotNull null
                MobileMediaSegment(kind, dto.startTicks / 10_000L, dto.endTicks / 10_000L)
            }
        }.getOrDefault(emptyList())
        return fromServer.ifEmpty { fetchIntroSkipperSegments(session, itemId) }
            .filter { it.endMs - it.startMs >= 1_000L }
            .sortedBy { it.startMs }
    }

    private fun fetchIntroSkipperSegments(session: MobileJellyfinSession, itemId: String): List<MobileMediaSegment> =
        runCatching {
            val base = session.serverUrl.trimEnd('/')
            val conn = URL("$base/Episode/$itemId/IntroSkipperSegments").openConnection() as HttpURLConnection
            conn.connectTimeout = 4_000
            conn.readTimeout = 4_000
            conn.setRequestProperty("Authorization", "MediaBrowser Token=\"${session.accessToken}\"")
            if (conn.responseCode != 200) return emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            Json.parseToJsonElement(body).jsonObject.mapNotNull { (key, value) ->
                val kind = when (key.lowercase()) {
                    "introduction", "intro" -> MobileSegmentKind.INTRO
                    "credits", "outro" -> MobileSegmentKind.OUTRO
                    "recap" -> MobileSegmentKind.RECAP
                    "preview" -> MobileSegmentKind.PREVIEW
                    "commercial" -> MobileSegmentKind.COMMERCIAL
                    else -> null
                } ?: return@mapNotNull null
                val fields = runCatching { value.jsonObject }.getOrNull() ?: return@mapNotNull null
                if (fields["Valid"]?.jsonPrimitive?.booleanOrNull == false) return@mapNotNull null
                val start = (fields["Start"] ?: fields["IntroStart"])?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                val end = (fields["End"] ?: fields["IntroEnd"])?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                if (end <= start) null else MobileMediaSegment(kind, (start * 1000).toLong(), (end * 1000).toLong())
            }
        }.getOrDefault(emptyList())

    private suspend fun fetchChapters(api: ApiClient, uuid: UUID): List<MobileChapter> =
        runCatching {
            api.libraryApi.getItem(uuid).content.chapters.orEmpty().mapIndexed { idx, ch ->
                MobileChapter(
                    name = ch.name?.takeIf { it.isNotBlank() } ?: "Chapter ${idx + 1}",
                    startMs = ch.startPositionTicks / 10_000L
                )
            }
        }.getOrDefault(emptyList())

    private fun mobileDeviceProfile() = DeviceProfile(
        name = "Aperture Mobile",
        maxStreamingBitrate = MAX_BITRATE,
        maxStaticBitrate = MAX_BITRATE,
        directPlayProfiles = listOf(
            DirectPlayProfile(
                container = "mkv,mp4,m4v,mov,webm,ts,mpegts,m2ts,avi",
                type = DlnaProfileType.VIDEO,
                videoCodec = "h264,hevc,vp9,av1",
                audioCodec = "aac,mp3,mp2,ac3,eac3,truehd,dts,flac,opus,vorbis,alac,pcm_s16le,pcm_s24le"
            )
        ),
        transcodingProfiles = listOf(
            TranscodingProfile(
                container = "ts",
                type = DlnaProfileType.VIDEO,
                videoCodec = "hevc,h264",
                audioCodec = "aac,ac3,eac3,mp3",
                protocol = MediaStreamProtocol.HLS,
                conditions = emptyList(),
                minSegments = 1,
                breakOnNonKeyFrames = true
            )
        ),
        containerProfiles = emptyList(),
        codecProfiles = emptyList(),
        subtitleProfiles = listOf("srt", "subrip", "ass", "ssa", "vtt", "webvtt", "ttml").flatMap { format ->
            listOf(
                SubtitleProfile(format = format, method = SubtitleDeliveryMethod.EMBED),
                SubtitleProfile(format = format, method = SubtitleDeliveryMethod.EXTERNAL)
            )
        } + listOf("pgssub", "dvdsub", "dvbsub").map {
            SubtitleProfile(format = it, method = SubtitleDeliveryMethod.EMBED)
        }
    )

    suspend fun reportStart(item: MobilePlaybackItem, positionMs: Long) = withContext(Dispatchers.IO) {
        val current = _session.value ?: return@withContext
        runCatching {
            apiFor(current).sessionApi.reportPlaybackStart(
                PlaybackStartInfo(
                    itemId = UUID.fromString(item.jellyfinItemId),
                    mediaSourceId = item.mediaSourceId,
                    playSessionId = item.playSessionId,
                    positionTicks = positionMs * 10_000L,
                    canSeek = true,
                    isPaused = false,
                    isMuted = false,
                    playMethod = item.playMethod,
                    repeatMode = RepeatMode.REPEAT_NONE,
                    playbackOrder = PlaybackOrder.DEFAULT
                )
            )
        }
    }

    suspend fun reportProgress(item: MobilePlaybackItem, positionMs: Long, isPaused: Boolean) = withContext(Dispatchers.IO) {
        val current = _session.value ?: return@withContext
        runCatching {
            apiFor(current).sessionApi.reportPlaybackProgress(
                PlaybackProgressInfo(
                    itemId = UUID.fromString(item.jellyfinItemId),
                    mediaSourceId = item.mediaSourceId,
                    playSessionId = item.playSessionId,
                    positionTicks = positionMs * 10_000L,
                    canSeek = true,
                    isPaused = isPaused,
                    isMuted = false,
                    playMethod = item.playMethod,
                    repeatMode = RepeatMode.REPEAT_NONE,
                    playbackOrder = PlaybackOrder.DEFAULT
                )
            )
        }
    }

    suspend fun reportStop(item: MobilePlaybackItem, positionMs: Long, durationMs: Long) = withContext(Dispatchers.IO) {
        val current = _session.value ?: return@withContext
        runCatching {
            apiFor(current).sessionApi.reportPlaybackStopped(
                PlaybackStopInfo(
                    itemId = UUID.fromString(item.jellyfinItemId),
                    mediaSourceId = item.mediaSourceId,
                    playSessionId = item.playSessionId,
                    positionTicks = positionMs * 10_000L,
                    failed = false
                )
            )
        }
        val finished = durationMs > 0L && positionMs >= durationMs * 0.9
        val now = System.currentTimeMillis()
        _library.value = _library.value?.let { snap ->
            snap.copy(
                items = snap.items.map { existing ->
                    if (existing.id == item.media.id) {
                        existing.copy(
                            positionMs = if (finished) 0L else positionMs.takeIf { it > 0L },
                            completed = finished || existing.completed,
                            lastWatchedAt = now
                        )
                    } else existing
                }
            )
        }
    }

    private fun broadcastAddresses(): List<InetAddress> {
        val subnets = runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.interfaceAddresses }
                .mapNotNull { it.broadcast }
        }.getOrDefault(emptyList())
        return (subnets + InetAddress.getByName("255.255.255.255")).distinct()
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
        val next = _sessions.value
            .filterNot { it.userId.equals(s.userId, ignoreCase = true) && normaliseUrl(it.serverUrl).equals(normaliseUrl(s.serverUrl), ignoreCase = true) }
            .plus(s)
        persistSessions(next)
        _session.value = s
        prefs.edit().putString("active_uid", s.userId).apply()
    }

    private fun persistSessions(list: List<MobileJellyfinSession>) {
        _sessions.value = list
        prefs.edit()
            .putString("sessions_json", json.encodeToString(ListSerializer(MobileJellyfinSession.serializer()), list))
            .apply()
    }

    private fun loadSessions(): List<MobileJellyfinSession> {
        val raw = prefs.getString("sessions_json", null)
        if (raw != null) {
            return runCatching { json.decodeFromString(ListSerializer(MobileJellyfinSession.serializer()), raw) }
                .getOrDefault(emptyList())
        }
        val url = prefs.getString("session_url", null) ?: return emptyList()
        val uid = prefs.getString("session_uid", null) ?: return emptyList()
        val token = prefs.getString("session_token", null) ?: return emptyList()
        return listOf(
            MobileJellyfinSession(
                serverUrl = url,
                serverName = prefs.getString("session_name", "Jellyfin").orEmpty().ifBlank { "Jellyfin" },
                userId = uid,
                userName = prefs.getString("session_user", "").orEmpty(),
                accessToken = token
            )
        )
    }

    private fun loadActiveSession(list: List<MobileJellyfinSession>): MobileJellyfinSession? {
        val activeUid = prefs.getString("active_uid", null)
        return list.firstOrNull { it.userId.equals(activeUid, ignoreCase = true) } ?: list.firstOrNull()
    }

    private companion object {
        const val DISCOVERY_PORT = 7359
        const val DISCOVERY_MESSAGE = "who is JellyfinServer?"
        const val PAGE_SIZE = 500
        const val MAX_BITRATE = 120_000_000
    }
}
