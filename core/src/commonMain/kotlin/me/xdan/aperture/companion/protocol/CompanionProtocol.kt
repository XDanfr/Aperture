package me.xdan.aperture.companion.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * wire format shared by the TV (server) and phone companion (client)
 * plain HTTP on the local network, found over mDNS. pairing swaps a short code for a token.
 * only metadata and controls travel here; video never leaves the TV
 */
object CompanionProtocol {
    const val VERSION = 1
    const val SERVICE_TYPE = "_aperture._tcp"
    const val DEFAULT_PORT = 47_650
    const val PORT_ATTEMPTS = 8
    const val CODE_LENGTH = 6

    const val PATH_INFO = "/v1/info"
    const val PATH_PAIR_REQUEST = "/v1/pair/request"
    const val PATH_PAIR = "/v1/pair"
    const val PATH_UNPAIR = "/v1/unpair"
    const val PATH_LIBRARY = "/v1/library"
    const val PATH_STATE = "/v1/state"
    const val PATH_EVENTS = "/v1/events"
    const val PATH_COMMAND = "/v1/command"
    const val PATH_COLORS = "/v1/colors"
    const val PATH_PREFS_SYNC = "/v1/prefs/sync"
    const val PATH_SETTINGS = "/v1/settings"
    /** optional header letting a phone browse/favourite under any profile without changing the TV */
    const val HEADER_PROFILE_ID = "X-Aperture-Profile-Id"
    /** A JPEG frame from what's playing: `/v1/frame/{positionMs}`, for chapter thumbnails */
    const val PATH_FRAME = "/v1/frame/"

    const val TXT_TV_ID = "id"
    const val TXT_VERSION = "v"
    const val TXT_DEVICE_KIND = "k"
    /** The server's operating system ([DeviceOs]); older servers don't send it */
    const val TXT_DEVICE_OS = "o"

    const val TMDB_IMAGE_BASE_URL = "https://image.tmdb.org/t/p/"

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    /** `aperture://pair?h=<host>&p=<port>&c=<code>&id=<tvId>&n=<name>&k=<deviceKind>` */
    fun pairingUri(
        host: String,
        port: Int,
        code: String,
        tvId: String,
        tvName: String,
        deviceKind: String = DeviceKind.TV,
        deviceOs: String = ""
    ): String =
        buildPairingUri(
            linkedMapOf(
                "h" to host, "p" to port.toString(), "c" to code, "id" to tvId, "n" to tvName, "k" to deviceKind, "o" to deviceOs
            )
        )

    fun parsePairingUri(raw: String): PairingInvite? {
        val query = parsePairingQuery(raw.trim()) ?: return null
        val host = query["h"]?.takeIf { it.isNotBlank() } ?: return null
        val port = query["p"]?.toIntOrNull()?.takeIf { it in 1..65_535 } ?: return null
        val code = query["c"]?.takeIf { it.length == CODE_LENGTH && it.all(Char::isDigit) }
            ?: return null
        return PairingInvite(
            host = host,
            port = port,
            code = code,
            tvId = query["id"].orEmpty(),
            tvName = query["n"].orEmpty().ifBlank { "Aperture TV" },
            deviceKind = query["k"].orEmpty().ifBlank { DeviceKind.TV },
            deviceOs = query["o"].orEmpty()
        )
    }
}

/** Builds `aperture://pair?…` with each parameter encoded the platform's usual way. */
internal expect fun buildPairingUri(parameters: Map<String, String>): String

/** Query parameters of an `aperture://pair` URI, or null when [raw] is anything else. */
internal expect fun parsePairingQuery(raw: String): Map<String, String>?

data class PairingInvite(
    val host: String,
    val port: Int,
    val code: String,
    val tvId: String,
    val tvName: String,
    val deviceKind: String = DeviceKind.TV,
    val deviceOs: String = ""
)

/**
 * what kind of device runs the Aperture server, so the phone can show a fitting icon. Sent as a
 * plain string: an older phone ignores it, and a newer kind falls back to [TV] on older phones
 */
object DeviceKind {
    const val TV = "tv"
    const val DESKTOP = "desktop"
    const val LAPTOP = "laptop"

    /**
     * what to call a server in text: "TV" for a TV, "Mac" or "PC" for those computers, and
     * "computer" when the operating system isn't known (Linux, or an older version of Aperture)
     */
    fun noun(kind: String, os: String): String = when {
        kind == TV -> "TV"
        os == DeviceOs.MAC -> "Mac"
        os == DeviceOs.WINDOWS -> "PC"
        else -> "computer"
    }
}

/** The server's operating system, sent beside [DeviceKind] so the phone can say "Mac" or "PC" */
object DeviceOs {
    const val ANDROID = "android"
    const val MAC = "mac"
    const val WINDOWS = "windows"
    const val LINUX = "linux"
}

@Serializable
data class TvInfo(
    val tvId: String,
    val tvName: String,
    val protocol: Int = CompanionProtocol.VERSION,
    val appVersion: String = "",
    val deviceKind: String = DeviceKind.TV,
    val deviceOs: String = ""
)

@Serializable
data class PairRequest(
    val deviceId: String,
    val deviceName: String
)

@Serializable
data class PairBody(
    val code: String,
    val deviceId: String,
    val deviceName: String
)

@Serializable
data class PairResponse(
    val token: String,
    val tvId: String,
    val tvName: String,
    val deviceKind: String = DeviceKind.TV,
    val deviceOs: String = ""
)

@Serializable
data class ErrorBody(val error: String)

@Serializable
enum class CompanionMediaType { MOVIE, TV_SHOW, EPISODE }

@Serializable
data class CompanionMedia(
    val id: Long,
    val type: CompanionMediaType,
    val title: String,
    val year: Int? = null,
    val overview: String? = null,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val logoPath: String? = null,
    val stillPath: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodeTitle: String? = null,
    val episodeOverview: String? = null,
    val durationMs: Long? = null,
    val positionMs: Long? = null,
    val lastWatchedAt: Long? = null,
    val completed: Boolean = false,
    val isFavorite: Boolean = false,
    val dateAdded: Long = 0,
    /**
     * Where the title is: [MediaSource.LOCAL] on the TV, or [MediaSource.JELLYFIN] on its server
     * Jellyfin titles have negative ids, and their artwork paths are full image URLs
     */
    val source: String = MediaSource.LOCAL,
    /** The [CompanionCollection.key] this title belongs to; null from older TVs */
    val collection: String? = null
)

/**
 * one of the TV's library entries, as its sidebar shows them: the profile's order, name and
 * icon (an id from the TV's sidebar icon set, which the phone mirrors)
 */
@Serializable
data class CompanionCollection(
    val key: String,
    val name: String,
    /** A [CollectionKind] */
    val kind: String,
    val icon: String = ""
)

object CollectionKind {
    const val MOVIES = "movies"
    const val SHOWS = "shows"
    const val HOME_VIDEOS = "homevideos"
    /** requestable titles (JellyBridge and the like): favouriting one asks for a download */
    const val DISCOVER = "discover"
    const val OTHER = "other"
}

object MediaSource {
    const val LOCAL = "local"
    const val JELLYFIN = "jellyfin"
    const val BOTH = "both"
}

@Serializable
data class LibrarySnapshot(
    val revision: Long,
    val items: List<CompanionMedia>,
    /** the TV's library entries in its sidebar order; empty from older TVs */
    val collections: List<CompanionCollection> = emptyList()
)

@Serializable
data class CompanionTrack(
    val id: String,
    val label: String,
    val language: String? = null,
    val selected: Boolean = false
)

@Serializable
data class NowPlaying(
    val mediaId: Long,
    val title: String,
    val subtitle: String? = null,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val logoPath: String? = null,
    val isPlaying: Boolean,
    val isBuffering: Boolean = false,
    val positionMs: Long,
    val durationMs: Long,
    val hasNextEpisode: Boolean = false,
    val audioTracks: List<CompanionTrack> = emptyList(),
    val subtitleTracks: List<CompanionTrack> = emptyList(),
    val subtitleDelayMs: Long = 0L,
    val volume: Float = 1f,
    val isMuted: Boolean = false,
    /** "Skip Intro", "Skip Credits"…: a Jellyfin segment is playing that [CompanionCommand.SkipSegment] skips. Null from older TVs. */
    val skipLabel: String? = null,
    /** the title split at its Jellyfin segments (recap, intro, credits…), in order; empty when it has none. */
    val chapters: List<CompanionChapter> = emptyList(),
    /** wall-clock time the position was sampled, so the phone can interpolate smoothly */
    val sampledAt: Long = System.currentTimeMillis()
)

/** one piece of the title, as the TV's split progress bar shows it */
@Serializable
data class CompanionChapter(val name: String, val startMs: Long, val endMs: Long)

/**
 * a phone's Material You accents (dark-theme roles, ARGB), reported so the TV can offer
 * a theme that matches it
 */
@Serializable
data class PhoneColors(
    val primary: Int,
    val secondary: Int,
    val tertiary: Int,
    val inversePrimary: Int
)

@Serializable
data class CompanionProfile(
    val id: Long,
    val name: String,
    val colorId: String,
    val activeOnTv: Boolean = false
)

@Serializable
data class TvState(
    val tvName: String,
    val themeId: String,
    val nowPlaying: NowPlaying? = null,
    val libraryRevision: Long = 0,
    /** when [themeId] is the phone theme: whose colours the TV is using, and the colours */
    val themeDeviceId: String? = null,
    val themeColors: PhoneColors? = null,
    val deviceKind: String = DeviceKind.TV,
    val deviceOs: String = "",
    /** who's watching on the TV; favourites and progress the phone sees are this profile's */
    val profileName: String? = null,
    /**
     * Where that profile's library comes from: [MediaSource.LOCAL], [MediaSource.JELLYFIN], or
     * [MediaSource.BOTH]. Blank from TVs that predate Jellyfin.
     */
    val librarySource: String = "",
    /** all profiles on the TV, so a phone can browse independently without switching the TV */
    val profiles: List<CompanionProfile> = emptyList(),
    val activeProfileId: Long? = null,
    /** stable fingerprint of the active profile's Jellyfin server (serverId or normalised host:port), for shared-library detection. */
    val jellyfinServerId: String? = null,
    val jellyfinServerName: String? = null
)

/** produces a canonical identifier for matching Jellyfin servers across TV, desktop, and mobile */
fun jellyfinServerFingerprint(serverId: String?, baseUrl: String?): String? {
    val id = serverId?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    if (id != null) return "id:$id"
    val raw = baseUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val stripped = raw
        .removePrefix("https://")
        .removePrefix("http://")
        .trimEnd('/')
        .lowercase()
    return stripped.takeIf { it.isNotEmpty() }?.let { "url:$it" }
}

@Serializable
sealed interface CompanionCommand {
    @Serializable @SerialName("play_media")
    data class PlayMedia(val mediaId: Long, val fromStart: Boolean = false) : CompanionCommand

    @Serializable @SerialName("toggle")
    data object TogglePlayback : CompanionCommand

    @Serializable @SerialName("seek_to")
    data class SeekTo(val positionMs: Long) : CompanionCommand

    @Serializable @SerialName("seek_by")
    data class SeekBy(val deltaMs: Long) : CompanionCommand

    @Serializable @SerialName("next_episode")
    data object NextEpisode : CompanionCommand

    @Serializable @SerialName("skip_segment")
    data object SkipSegment : CompanionCommand

    @Serializable @SerialName("stop")
    data object Stop : CompanionCommand

    @Serializable @SerialName("favorite")
    data class SetFavorite(val mediaId: Long, val favorite: Boolean) : CompanionCommand

    @Serializable @SerialName("select_audio")
    data class SelectAudioTrack(val trackId: String) : CompanionCommand

    @Serializable @SerialName("select_subtitle")
    data class SelectSubtitleTrack(val trackId: String? = null) : CompanionCommand

    @Serializable @SerialName("subtitle_delay_by")
    data class AdjustSubtitleDelay(val deltaMs: Long) : CompanionCommand

    @Serializable @SerialName("subtitle_delay_reset")
    data object ResetSubtitleDelay : CompanionCommand

    @Serializable @SerialName("set_volume")
    data class SetVolume(val volume: Float) : CompanionCommand

    @Serializable @SerialName("toggle_mute")
    data object ToggleMute : CompanionCommand

    @Serializable @SerialName("rescan_library")
    data object RescanLibrary : CompanionCommand

    @Serializable @SerialName("update_setting")
    data class UpdateSetting(val key: String, val value: String) : CompanionCommand

    @Serializable @SerialName("request_sync_prefs")
    data object RequestSyncPrefs : CompanionCommand

    @Serializable @SerialName("apply_sync_prefs")
    data class ApplySyncPrefs(
        val prefs: ApertureSyncPrefs,
        val forceOverwriteOlder: Boolean = false
    ) : CompanionCommand
}

/**
 * versioned Aperture-only preferences synced over LAN (explicitly excludes auth tokens).
 * watch state, playback permissions, and Jellyfin tokens always remain on Jellyfin
 */
@Serializable
data class ApertureSyncPrefs(
    val schemaVersion: Int = SCHEMA_VERSION,
    val updatedAt: Long,
    val deviceId: String,
    val themeId: String? = null,
    val roundedSpotlight: Boolean? = null,
    val hideFinishedFromSpotlight: Boolean? = null,
    val finishedSpotlightExclusionDays: Int? = null,
    val expressiveFlourishes: Boolean? = null,
    val motionFeel: String? = null,
    val seasonalTouches: Boolean? = null,
    val showPresentationMode: String? = null,
    val sidebarLayoutEncoded: String? = null,
    val homeRowsEncoded: String? = null,
    val subtitleTextScale: Float? = null,
    val subtitleColour: String? = null,
    val subtitleBackgroundOpacity: Float? = null
) {
    companion object {
        const val SCHEMA_VERSION = 1
    }
}

@Serializable
data class ApplySyncPrefsResponse(
    val applied: Boolean,
    val requiresConfirmation: Boolean = false,
    val localUpdatedAt: Long = 0L
)

/** legacy alias kept for backwards compatibility with older LAN sync callers */
typealias SyncedPreferencesPayload = ApertureSyncPrefs

/** Snapshot of remote-editable host settings returned by `GET /v1/settings` */
@Serializable
data class RemoteSettingsSnapshot(
    val themeId: String,
    val roundedSpotlight: Boolean,
    val hideFinishedFromSpotlight: Boolean,
    val finishedSpotlightExclusionDays: Int,
    val expressiveFlourishes: Boolean,
    val motionFeel: String,
    val seasonalTouches: Boolean,
    val autoSkipSegments: Boolean,
    val showPresentationMode: String,
    val ambientMode: String,
    val ambientShowClock: Boolean,
    val profileMode: String = "local",
    val lanPrefSyncEnabled: Boolean = true
)

/** A TMDB path at [size], or a Jellyfin title's artwork, which arrives as a full URL */
fun tmdbImageUrl(path: String?, size: String = "w342"): String? =
    path?.takeIf { it.isNotBlank() }?.let {
        if (it.startsWith("http://") || it.startsWith("https://")) it else CompanionProtocol.TMDB_IMAGE_BASE_URL + size + it
    }
