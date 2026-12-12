package me.xdan.aperture.data.watchnext

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import me.xdan.aperture.data.jellyfin.JellyfinCatalog
import me.xdan.aperture.data.local.entity.JellyfinAccountEntity
import me.xdan.aperture.data.local.entity.MediaEntity
import me.xdan.aperture.data.local.entity.PlaybackProgressEntity
import me.xdan.aperture.data.remote.api.TmdbApi
import me.xdan.aperture.domain.catalog.CatalogItem
import me.xdan.aperture.domain.model.MediaKey
import me.xdan.aperture.domain.playback.nextEpisodeForContinueWatching
import me.xdan.aperture.domain.repository.MediaRepository
import org.json.JSONArray
import org.json.JSONObject

/**
 * publishes Aperture's active Continue Watching items (both local library and Jellyfin)
 * to Android TV's public [TvContract.WatchNextPrograms] provider so launchers like Hearth
 * and Google TV can display and deep-link straight back into playback
 *
 * For local files, reads only [MediaRepository.getAllProgress] and fetches individual items
 * via [MediaRepository.getMediaById] / [MediaRepository.getEpisodesForShow] to avoid competing
 * with Home for a full `media` table CursorWindow read
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AndroidWatchNextPublisher(
    private val context: Context,
    private val repository: MediaRepository,
    private val jellyfinCatalog: JellyfinCatalog,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var syncJob: Job? = null

    fun start() {
        if (syncJob?.isActive == true) return
        syncJob = scope.launch {
            runCatching {
                val jellyfinFlow = jellyfinCatalog.activeAccount.flatMapLatest { account ->
                    if (account == null) {
                        flowOf(null to emptyList())
                    } else {
                        jellyfinCatalog.continueWatching(account, MAX_ITEMS).map { account to it }
                    }
                }
                combine(
                    repository.getAllProgress(),
                    jellyfinFlow,
                ) { progressList, (account, jellyfinContinue) ->
                    Triple(progressList, account, jellyfinContinue)
                }.collectLatest { (progressList, account, jellyfinContinue) ->
                    delay(1_500L)
                    runCatching { syncWatchNext(progressList, account, jellyfinContinue) }
                        .onFailure { Log.w(TAG, "Failed to sync Watch Next programs", it) }
                }
            }.onFailure { Log.w(TAG, "Watch Next observer stopped", it) }
        }
    }

    private suspend fun syncWatchNext(
        progressList: List<PlaybackProgressEntity>,
        jellyfinAccount: JellyfinAccountEntity?,
        jellyfinContinue: List<CatalogItem>,
    ) {
        val localRecords = buildLocalRecords(progressList)
        val now = System.currentTimeMillis()
        val jellyfinContinueRecords = jellyfinContinue.mapIndexed { idx, item ->
            fromJellyfin(item, fallbackTimestamp = now - idx * 1_000L)
        }
        val continueProviderIds = jellyfinContinueRecords.mapTo(mutableSetOf()) { it.providerId }
        val continueShowTitles = jellyfinContinueRecords
            .filter { it.isEpisode }
            .mapTo(mutableSetOf()) { it.title.lowercase() }
        val jellyfinNextUpItems = jellyfinAccount?.let { jellyfinCatalog.nextUp(it, MAX_ITEMS) }.orEmpty()
        val jellyfinNextUpRecords = jellyfinNextUpItems
            .mapIndexedNotNull { idx, item ->
                val record = fromJellyfin(
                    item,
                    fallbackTimestamp = now - (jellyfinContinueRecords.size + idx + 1) * 1_000L,
                )
                if (record.providerId in continueProviderIds) return@mapIndexedNotNull null
                if (record.isEpisode && record.title.lowercase() in continueShowTitles) return@mapIndexedNotNull null
                continueProviderIds.add(record.providerId)
                if (record.isEpisode) continueShowTitles.add(record.title.lowercase())
                record
            }
        val jellyfinRecords = jellyfinContinueRecords + jellyfinNextUpRecords

        val desired = (localRecords + jellyfinRecords)
            .sortedByDescending { it.lastEngagementMs }
            .take(MAX_ITEMS)

        persistForProvider(desired)

        val desiredByKey = desired.associateBy { it.providerId }
        val resolver = context.contentResolver

        val existing = mutableMapOf<String, Long>()
        var deleted = 0
        val projection = arrayOf(
            TvContract.WatchNextPrograms._ID,
            TvContract.WatchNextPrograms.COLUMN_PACKAGE_NAME,
            TvContract.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID,
        )
        val cursor = resolver.query(
            TvContract.WatchNextPrograms.CONTENT_URI,
            projection,
            null,
            null,
            null,
        )
        if (cursor == null) {
            Log.w(TAG, "WatchNextPrograms query returned null")
            return
        }

        cursor.use { c ->
            val idxId = c.getColumnIndex(TvContract.WatchNextPrograms._ID)
            val idxPkg = c.getColumnIndex(TvContract.WatchNextPrograms.COLUMN_PACKAGE_NAME)
            val idxProviderId = c.getColumnIndex(TvContract.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID)
            while (c.moveToNext()) {
                val pkg = if (idxPkg >= 0) c.getString(idxPkg) else null
                if (pkg != context.packageName) continue
                val id = if (idxId >= 0) c.getLong(idxId) else continue
                val providerId = if (idxProviderId >= 0) c.getString(idxProviderId) else null
                if (providerId != null && providerId in desiredByKey) {
                    existing[providerId] = id
                } else {
                    resolver.delete(ContentUris.withAppendedId(TvContract.WatchNextPrograms.CONTENT_URI, id), null, null)
                    deleted++
                }
            }
        }

        var inserted = 0
        var updated = 0
        for (record in desired) {
            val values = toContentValues(record)
            val existingId = existing[record.providerId]
            if (existingId != null) {
                resolver.update(
                    ContentUris.withAppendedId(TvContract.WatchNextPrograms.CONTENT_URI, existingId),
                    values,
                    null,
                    null,
                )
                updated++
            } else {
                val uri = resolver.insert(TvContract.WatchNextPrograms.CONTENT_URI, values)
                if (uri != null) inserted++
            }
        }
        Log.i(
            TAG,
            "Synced ${desired.size} Watch Next items (local=${localRecords.size}, jellyfinContinue=${jellyfinContinueRecords.size}, jellyfinNextUp=${jellyfinNextUpRecords.size}, inserted=$inserted, updated=$updated, deleted=$deleted)",
        )
    }

    private suspend fun buildLocalRecords(progressList: List<PlaybackProgressEntity>): List<WatchNextRecord> {
        val progressMap = progressList.associateBy { it.mediaId }
        val relevant = progressList
            .filter { p ->
                p.isCompleted || p.keepInContinueWatching ||
                    (p.duration > 0L && p.position >= p.duration * RESUME_THRESHOLD)
            }
            .sortedByDescending { it.lastUpdated }

        val movieItems = mutableListOf<Pair<MediaEntity, Long>>()
        val seenShows = mutableSetOf<String>()
        val episodeItems = mutableListOf<Pair<MediaEntity, Long>>()

        for (progress in relevant) {
            if (movieItems.size + episodeItems.size >= MAX_ITEMS * 2) break
            val media = repository.getMediaById(progress.mediaId) ?: continue
            if (media.missingSince != null) continue
            when (media.type) {
                "MOVIE" -> {
                    if (
                        !progress.isCompleted &&
                        progress.duration > 0L &&
                        progress.position >= progress.duration * RESUME_THRESHOLD &&
                        progress.position < progress.duration * COMPLETION_THRESHOLD
                    ) {
                        movieItems += media to progress.lastUpdated
                    }
                }
                "EPISODE" -> {
                    if (seenShows.add(media.title)) {
                        val episodes = repository.getEpisodesForShow(media.title)
                            .filter { it.missingSince == null }
                        nextEpisodeForContinueWatching(episodes, progressMap)?.let {
                            episodeItems += it
                        }
                    }
                }
            }
        }

        return (movieItems + episodeItems)
            .sortedByDescending { it.second }
            .take(MAX_ITEMS)
            .map { (media, lastUpdated) -> fromLocal(media, progressMap[media.id], lastUpdated) }
    }

    private fun fromLocal(
        media: MediaEntity,
        progress: PlaybackProgressEntity?,
        lastUpdated: Long,
    ): WatchNextRecord {
        val isEpisode = media.type == "EPISODE"
        val inProgress = progress != null &&
            !progress.isCompleted &&
            progress.duration > 0L &&
            progress.position >= progress.duration * RESUME_THRESHOLD
        val durationMs = progress?.duration?.takeIf { it > 0L } ?: media.duration ?: 0L
        val positionMs = if (inProgress) progress.position else 0L
        return WatchNextRecord(
            providerId = "aperture:${MediaKey.Local(media.id).stableId}",
            key = MediaKey.Local(media.id),
            isEpisode = isEpisode,
            inProgress = inProgress,
            title = media.title,
            episodeTitle = if (isEpisode) media.episodeTitle else null,
            seasonNumber = if (isEpisode) media.seasonNumber else null,
            episodeNumber = if (isEpisode) media.episodeNumber else null,
            overview = media.episodeOverview ?: media.overview,
            posterUri = tmdbUrl(media.posterPath, "w500"),
            thumbUri = tmdbUrl(media.stillPath ?: media.backdropPath ?: media.posterPath, "w780"),
            positionMs = positionMs,
            durationMs = durationMs,
            lastEngagementMs = lastUpdated,
        )
    }

    private fun fromJellyfin(item: CatalogItem, fallbackTimestamp: Long): WatchNextRecord {
        val isEpisode = item.kind == CatalogItem.Kind.EPISODE
        val inProgress = !item.played && item.progress > 0f
        val durationMs = item.runtimeMs ?: 0L
        val positionMs = if (inProgress && durationMs > 0L) (item.progress * durationMs).toLong() else 0L
        return WatchNextRecord(
            providerId = "aperture:${item.key.stableId}",
            key = item.key,
            isEpisode = isEpisode,
            inProgress = inProgress,
            title = item.title,
            episodeTitle = if (isEpisode) item.episodeTitle else null,
            seasonNumber = if (isEpisode) item.seasonNumber else null,
            episodeNumber = if (isEpisode) item.episodeNumber else null,
            overview = item.overview,
            posterUri = item.poster,
            thumbUri = item.backdrop ?: item.thumb ?: item.poster,
            positionMs = positionMs,
            durationMs = durationMs,
            lastEngagementMs = fallbackTimestamp,
        )
    }

    private fun persistForProvider(records: List<WatchNextRecord>) {
        val arr = JSONArray()
        records.forEachIndexed { idx, record ->
            val deepLink = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("aperture://watch?key=${Uri.encode(record.key.stableId)}"),
            )
                .setPackage(context.packageName)
                .toUri(Intent.URI_INTENT_SCHEME)
            arr.put(
                JSONObject().apply {
                    put(ApertureWatchNextProvider.COL_ID, (idx + 1).toLong())
                    put(ApertureWatchNextProvider.COL_PACKAGE_NAME, context.packageName)
                    put(ApertureWatchNextProvider.COL_TITLE, record.title)
                    record.episodeTitle?.takeIf { it.isNotBlank() }?.let {
                        put(ApertureWatchNextProvider.COL_EPISODE_TITLE, it)
                    }
                    record.overview?.takeIf { it.isNotBlank() }?.let {
                        put(ApertureWatchNextProvider.COL_SHORT_DESCRIPTION, it)
                    }
                    record.posterUri?.let { put(ApertureWatchNextProvider.COL_POSTER_ART_URI, it) }
                    record.thumbUri?.let { put(ApertureWatchNextProvider.COL_THUMBNAIL_URI, it) }
                    put(ApertureWatchNextProvider.COL_INTENT_URI, deepLink)
                    put(ApertureWatchNextProvider.COL_LAST_PLAYBACK_POSITION_MILLIS, record.positionMs)
                    put(ApertureWatchNextProvider.COL_DURATION_MILLIS, record.durationMs)
                    put(ApertureWatchNextProvider.COL_LAST_ENGAGEMENT_TIME_UTC_MILLIS, record.lastEngagementMs)
                },
            )
        }
        context.getSharedPreferences(ApertureWatchNextProvider.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(ApertureWatchNextProvider.KEY_ITEMS_JSON, arr.toString())
            .apply()
        runCatching {
            context.contentResolver.notifyChange(ApertureWatchNextProvider.CONTENT_URI, null)
        }
    }

    private fun toContentValues(record: WatchNextRecord): ContentValues {
        val deepLink = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("aperture://watch?key=${Uri.encode(record.key.stableId)}"),
        )
            .setPackage(context.packageName)
            .toUri(Intent.URI_INTENT_SCHEME)

        return ContentValues().apply {
            put(TvContract.WatchNextPrograms.COLUMN_PACKAGE_NAME, context.packageName)
            put(TvContract.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID, record.providerId)
            put(
                TvContract.WatchNextPrograms.COLUMN_TYPE,
                if (record.isEpisode) TvContract.WatchNextPrograms.TYPE_TV_EPISODE
                else TvContract.WatchNextPrograms.TYPE_MOVIE,
            )
            put(
                TvContract.WatchNextPrograms.COLUMN_WATCH_NEXT_TYPE,
                if (record.inProgress) TvContract.WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE
                else TvContract.WatchNextPrograms.WATCH_NEXT_TYPE_NEXT,
            )
            put(TvContract.WatchNextPrograms.COLUMN_TITLE, record.title)
            if (record.isEpisode) {
                record.episodeTitle?.takeIf { it.isNotBlank() }?.let {
                    put(TvContract.WatchNextPrograms.COLUMN_EPISODE_TITLE, it)
                }
                record.seasonNumber?.let {
                    put(TvContract.WatchNextPrograms.COLUMN_SEASON_DISPLAY_NUMBER, it.toString())
                }
                record.episodeNumber?.let {
                    put(TvContract.WatchNextPrograms.COLUMN_EPISODE_DISPLAY_NUMBER, it.toString())
                }
            }
            record.overview?.takeIf { it.isNotBlank() }?.let {
                put(TvContract.WatchNextPrograms.COLUMN_SHORT_DESCRIPTION, it)
            }
            record.posterUri?.let { put(TvContract.WatchNextPrograms.COLUMN_POSTER_ART_URI, it) }
            record.thumbUri?.let { put(TvContract.WatchNextPrograms.COLUMN_THUMBNAIL_URI, it) }
            put(TvContract.WatchNextPrograms.COLUMN_INTENT_URI, deepLink)
            put(TvContract.WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS, record.positionMs)
            put(TvContract.WatchNextPrograms.COLUMN_DURATION_MILLIS, record.durationMs)
            put(TvContract.WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS, record.lastEngagementMs)
        }
    }

    private fun tmdbUrl(path: String?, size: String): String? {
        if (path.isNullOrBlank()) return null
        return if (path.startsWith("http://") || path.startsWith("https://") || path.startsWith("content://")) {
            path
        } else if (path.startsWith("/")) {
            "${TmdbApi.IMAGE_BASE_URL}$size$path"
        } else {
            null
        }
    }

    private data class WatchNextRecord(
        val providerId: String,
        val key: MediaKey,
        val isEpisode: Boolean,
        val inProgress: Boolean,
        val title: String,
        val episodeTitle: String?,
        val seasonNumber: Int?,
        val episodeNumber: Int?,
        val overview: String?,
        val posterUri: String?,
        val thumbUri: String?,
        val positionMs: Long,
        val durationMs: Long,
        val lastEngagementMs: Long,
    )

    companion object {
        private const val TAG = "WatchNextPublisher"
        private const val MAX_ITEMS = 12
        private const val RESUME_THRESHOLD = 0.05
        private const val COMPLETION_THRESHOLD = 0.95
    }
}
