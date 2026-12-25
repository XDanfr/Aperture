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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import me.xdan.aperture.data.local.entity.MediaEntity
import me.xdan.aperture.data.local.entity.PlaybackProgressEntity
import me.xdan.aperture.data.remote.api.TmdbApi
import me.xdan.aperture.domain.playback.nextEpisodeForContinueWatching
import me.xdan.aperture.domain.repository.MediaRepository

/**
 * Publishes Aperture's active Continue Watching items to Android TV's public
 * [TvContract.WatchNextPrograms] provider so launchers like Hearth and Google TV
 * can display and deep-link straight back into playback.
 */
class AndroidWatchNextPublisher(
    private val context: Context,
    private val repository: MediaRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var syncJob: Job? = null

    fun start() {
        if (syncJob?.isActive == true) return
        syncJob = scope.launch {
            combine(
                repository.getAllMedia(),
                repository.getAllProgress(),
            ) { media, progress ->
                media.filter { it.missingSince == null } to progress
            }.collectLatest { (mediaList, progressList) ->
                delay(500L)
                runCatching { syncWatchNext(mediaList, progressList) }
                    .onFailure { Log.w(TAG, "Failed to sync Watch Next programs", it) }
            }
        }
    }

    private fun syncWatchNext(
        mediaList: List<MediaEntity>,
        progressList: List<PlaybackProgressEntity>,
    ) {
        val resolver = context.contentResolver
        val progressMap = progressList.associateBy { it.mediaId }

        val movies = mediaList.filter { it.type == "MOVIE" }
        val episodeGroups = mediaList.filter { it.type == "EPISODE" }.groupBy { it.title }

        val movieContinue = movies.mapNotNull { media ->
            val progress = progressMap[media.id] ?: return@mapNotNull null
            if (
                progress.duration > 0 &&
                progress.position >= progress.duration * RESUME_THRESHOLD &&
                progress.position < progress.duration * COMPLETION_THRESHOLD
            ) {
                media to progress.lastUpdated
            } else {
                null
            }
        }
        val episodeContinue = episodeGroups.values.mapNotNull { episodes ->
            nextEpisodeForContinueWatching(episodes, progressMap)
        }

        val desired = (movieContinue + episodeContinue)
            .sortedByDescending { it.second }
            .take(MAX_ITEMS)

        val desiredByKey = desired.associateBy { providerIdFor(it.first.id) }

        val existing = mutableMapOf<String, Long>()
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
        ) ?: return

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
                }
            }
        }

        for ((media, lastUpdated) in desired) {
            val providerId = providerIdFor(media.id)
            val values = toContentValues(media, progressMap[media.id], lastUpdated, providerId)
            val existingId = existing[providerId]
            if (existingId != null) {
                resolver.update(
                    ContentUris.withAppendedId(TvContract.WatchNextPrograms.CONTENT_URI, existingId),
                    values,
                    null,
                    null,
                )
            } else {
                resolver.insert(TvContract.WatchNextPrograms.CONTENT_URI, values)
            }
        }
    }

    private fun toContentValues(
        media: MediaEntity,
        progress: PlaybackProgressEntity?,
        lastUpdated: Long,
        providerId: String,
    ): ContentValues {
        val isEpisode = media.type == "EPISODE"
        val inProgress = progress != null &&
            !progress.isCompleted &&
            progress.duration > 0L &&
            progress.position >= progress.duration * RESUME_THRESHOLD
        val durationMs = progress?.duration?.takeIf { it > 0L } ?: media.duration ?: 0L
        val positionMs = if (inProgress) progress.position else 0L
        val posterUri = tmdbUrl(media.posterPath, "w500")
        val thumbUri = tmdbUrl(media.stillPath ?: media.backdropPath ?: media.posterPath, "w780")
        val deepLink = Intent(Intent.ACTION_VIEW, Uri.parse("aperture://watch?mediaId=${media.id}"))
            .setPackage(context.packageName)
            .toUri(Intent.URI_INTENT_SCHEME)

        return ContentValues().apply {
            put(TvContract.WatchNextPrograms.COLUMN_PACKAGE_NAME, context.packageName)
            put(TvContract.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID, providerId)
            put(
                TvContract.WatchNextPrograms.COLUMN_TYPE,
                if (isEpisode) TvContract.WatchNextPrograms.TYPE_TV_EPISODE
                else TvContract.WatchNextPrograms.TYPE_MOVIE,
            )
            put(
                TvContract.WatchNextPrograms.COLUMN_WATCH_NEXT_TYPE,
                if (inProgress) TvContract.WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE
                else TvContract.WatchNextPrograms.WATCH_NEXT_TYPE_NEXT,
            )
            put(TvContract.WatchNextPrograms.COLUMN_TITLE, media.title)
            if (isEpisode) {
                media.episodeTitle?.takeIf { it.isNotBlank() }?.let {
                    put(TvContract.WatchNextPrograms.COLUMN_EPISODE_TITLE, it)
                }
                media.seasonNumber?.let {
                    put(TvContract.WatchNextPrograms.COLUMN_SEASON_DISPLAY_NUMBER, it.toString())
                }
                media.episodeNumber?.let {
                    put(TvContract.WatchNextPrograms.COLUMN_EPISODE_DISPLAY_NUMBER, it.toString())
                }
            }
            (media.episodeOverview ?: media.overview)?.takeIf { it.isNotBlank() }?.let {
                put(TvContract.WatchNextPrograms.COLUMN_SHORT_DESCRIPTION, it)
            }
            posterUri?.let { put(TvContract.WatchNextPrograms.COLUMN_POSTER_ART_URI, it) }
            thumbUri?.let { put(TvContract.WatchNextPrograms.COLUMN_THUMBNAIL_URI, it) }
            put(TvContract.WatchNextPrograms.COLUMN_INTENT_URI, deepLink)
            put(TvContract.WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS, positionMs)
            put(TvContract.WatchNextPrograms.COLUMN_DURATION_MILLIS, durationMs)
            put(TvContract.WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS, lastUpdated)
            put(TvContract.WatchNextPrograms.COLUMN_BROWSABLE, 1)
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

    private fun providerIdFor(mediaId: Long): String = "aperture:$mediaId"

    companion object {
        private const val TAG = "WatchNextPublisher"
        private const val MAX_ITEMS = 12
        private const val RESUME_THRESHOLD = 0.05
        private const val COMPLETION_THRESHOLD = 0.95
    }
}
