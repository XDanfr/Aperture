package me.xdan.aperture.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.xdan.aperture.platform.AppBuild
import me.xdan.aperture.data.artwork.ArtworkPrefetcher
import me.xdan.aperture.data.local.dao.MediaDao
import me.xdan.aperture.data.local.dao.PlaybackProgressDao
import me.xdan.aperture.data.local.entity.MediaEntity
import me.xdan.aperture.data.local.entity.PlaybackProgressEntity
import me.xdan.aperture.data.local.entity.MediaRecord
import me.xdan.aperture.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import me.xdan.aperture.data.remote.api.TmdbApi
import me.xdan.aperture.domain.repository.MediaRepository
import me.xdan.aperture.domain.repository.MediaFolder
import me.xdan.aperture.domain.repository.LibraryPreparationProgress
import me.xdan.aperture.domain.repository.LibraryPreparationStage
import me.xdan.aperture.util.FilenameParser
import me.xdan.aperture.data.library.MediaLibrarySource
import me.xdan.aperture.data.library.VideoFiles
import me.xdan.aperture.platform.KeyValueStores
import me.xdan.aperture.data.remote.dto.TmdbResult
import me.xdan.aperture.data.remote.dto.selectBestTmdbLogo
import retrofit2.HttpException
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class MediaRepositoryImpl constructor(
    private val mediaDao: MediaDao,
    private val progressDao: PlaybackProgressDao,
    private val tmdbApi: TmdbApi,
    private val artworkPrefetcher: ArtworkPrefetcher,
    private val source: MediaLibrarySource,
    stores: KeyValueStores,
    private val profiles: ProfileRepository,
    private val palettes: me.xdan.aperture.data.artwork.ArtworkPaletteStore? = null
) : MediaRepository {

    private suspend fun profile(): Long = profiles.activeProfileId.first()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun <T> perProfile(query: (Long) -> Flow<T>): Flow<T> =
        profiles.activeProfileId.flatMapLatest(query)

    private val scanMutex = Mutex()
    private val showMatchCache = ConcurrentHashMap<String, TmdbResult>()
    private val logoCache = ConcurrentHashMap<Pair<String, Int>, String>()
    private val _preparationProgress = MutableStateFlow(LibraryPreparationProgress())
    override val preparationProgress: StateFlow<LibraryPreparationProgress> = _preparationProgress
    private val folderPreferences = stores.open(MEDIA_FOLDER_PREFERENCES)
    private val _mediaFolders = MutableStateFlow(loadMediaFolders())
    override val mediaFolders: StateFlow<List<MediaFolder>> = _mediaFolders

    override fun getAllMedia(): Flow<List<MediaEntity>> = perProfile(mediaDao::getAllMedia)

    override fun getMediaByType(type: String): Flow<List<MediaEntity>> =
        perProfile { mediaDao.getMediaByType(it, type) }

    override fun getFavoriteMedia(): Flow<List<MediaEntity>> = perProfile(mediaDao::getFavoriteMedia).map { items ->
        val movies = items.filter { it.type != "EPISODE" }
        val shows = items.filter { it.type == "EPISODE" }.groupBy { it.title }.values.map { episodes ->
            val firstEpisode = episodes.minWith(
                compareBy<MediaEntity>(
                    { it.seasonNumber ?: Int.MAX_VALUE },
                    { it.episodeNumber ?: Int.MAX_VALUE },
                    { it.filePath }
                )
            )
            firstEpisode.copy(isFavorite = true, favoriteAddedAt = episodes.mapNotNull { it.favoriteAddedAt }.maxOrNull())
        }
        (movies + shows).sortedWith(
            compareByDescending<MediaEntity> { it.favoriteAddedAt ?: it.dateAdded }.thenByDescending { it.dateAdded }
        )
    }

    override fun getHiddenMedia(): Flow<List<MediaEntity>> = perProfile(mediaDao::getHiddenMedia)

    override suspend fun getMediaById(id: Long): MediaEntity? {
        val profileId = profile()
        val media = mediaDao.getMediaById(profileId, id) ?: return null
        if (media.type != "EPISODE") return media
        val savedEpisode = mediaDao.getFavoriteEpisodeForShow(profileId, media.title)
        return media.copy(isFavorite = savedEpisode != null, favoriteAddedAt = savedEpisode?.favoriteAddedAt)
    }

    override suspend fun getEpisodesForShow(showTitle: String): List<MediaEntity> =
        mediaDao.getEpisodesForShow(profile(), showTitle)

    override suspend fun insertMedia(media: MediaEntity): Long = mediaDao.insertMedia(media.toRecord())

    override suspend fun updateMedia(media: MediaEntity) = mediaDao.updateMedia(media.toRecord())

    override suspend fun setFavorite(mediaId: Long, isFavorite: Boolean) {
        val media = mediaDao.getRecordById(mediaId) ?: return
        val changedAt = System.currentTimeMillis()
        if (media.type == "EPISODE") {
            mediaDao.setShowFavorite(profile(), media.title, isFavorite, changedAt)
        } else {
            mediaDao.setFavorite(profile(), mediaId, isFavorite, changedAt)
        }
    }

    override suspend fun setHidden(mediaId: Long, isHidden: Boolean) =
        mediaDao.setHidden(profile(), mediaId, isHidden)

    override suspend fun deleteMedia(media: MediaEntity) = mediaDao.deleteMedia(media.id)

    override fun searchMedia(query: String): Flow<List<MediaEntity>> =
        perProfile { mediaDao.searchMedia(it, query) }

    override suspend fun getProgress(mediaId: Long): PlaybackProgressEntity? =
        progressDao.getProgressForMedia(profile(), mediaId)

    override fun getAllProgress(): Flow<List<PlaybackProgressEntity>> = perProfile(progressDao::getAllProgress)

    override suspend fun saveProgress(progress: PlaybackProgressEntity) =
        progressDao.saveProgress(progress.copy(profileId = profile()))

    override suspend fun clearProgress(mediaId: Long) = progressDao.deleteProgress(profile(), mediaId)

    override suspend fun addMediaFolder(uri: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            source.grantFolder(uri)
            val updated = selectedFolderUris() + uri
            saveFolderUris(updated)
            refreshMediaFolders()
        }
    }

    override suspend fun removeMediaFolder(uri: String) = withContext(Dispatchers.IO) {
        mediaDao.getMediaFromSource(uri).forEach { media -> mediaDao.deleteMedia(media.id) }
        saveFolderUris(selectedFolderUris() - uri)
        runCatching { source.releaseFolder(uri) }
        refreshMediaFolders()
    }

    override suspend fun scanLocalFiles() {
        // A scan may be started by onboarding, Settings, or another screen-scoped
        // ViewModel. Once it has acquired the lock, keep the actual library work
        // alive if that screen is closed; otherwise a Back press can leave an
        // externally selected folder only partly imported
        withContext(Dispatchers.IO + NonCancellable) {
            scanMutex.withLock {
                try {
                    _preparationProgress.value = LibraryPreparationProgress(
                        stage = LibraryPreparationStage.DISCOVERING
                    )

                    missingPool.clear()
                    missingPool += mediaDao.getAllMediaOnce().filter { it.missingSince != null }
                    val systemSeen = mutableSetOf<String>()
                    runCatching {
                        source.discoverSystemMedia { file ->
                            systemSeen += file.location
                            processFile(file.name, file.location, file.durationMs)
                        }
                        // files the device's own index no longer lists, if they really are gone
                        markMissing(
                            mediaDao.getAllMediaOnce().filter {
                                it.sourceRootUri == null && it.filePath !in systemSeen && source.isGone(it.filePath, it.parentDocumentUri)
                            }
                        )
                    }.onFailure { it.printStackTrace() }

                    selectedFolderUris().forEach { folderUri ->
                        runCatching { scanSelectedFolder(folderUri) }
                            .onFailure { it.printStackTrace() }
                    }

                    refreshMediaFolders()

                    prepareMetadata(mediaDao.getAllMediaOnce().map { it.toEntity() })
                } catch (exception: Exception) {
                    exception.printStackTrace()
                    _preparationProgress.value = _preparationProgress.value.copy(
                        stage = LibraryPreparationStage.ERROR,
                        currentTitle = null,
                        currentItemProgress = 0f,
                        errorMessage = exception.message ?: "Library preparation failed"
                    )
                }
            }
        }
    }

    private suspend fun processFile(
        name: String,
        path: String,
        duration: Long,
        parserPath: String = path,
        sourceRootUri: String? = null,
        parentDocumentUri: String? = null
    ) {
        val existing = mediaDao.getMediaByPath(path)
        val cleanedInfo = FilenameParser.parse(name, parserPath)
        // back where it was (a drive plugged in again, a share reachable again): no longer missing
        if (existing?.missingSince != null) mediaDao.updateMedia(existing.copy(missingSince = null))
        if (existing == null) {
            // A missing title that moved or was renamed: keep it (and its progress and My List)
            // at the new location rather than adding the file as a new title
            val moved = relinkCandidate(name, cleanedInfo)
            if (moved != null) {
                missingPool.remove(moved)
                mediaDao.updateMedia(
                    moved.copy(
                        filePath = path,
                        sourceRootUri = sourceRootUri,
                        parentDocumentUri = parentDocumentUri,
                        missingSince = null
                    )
                )
                return
            }
            val media = MediaRecord(
                filePath = path,
                sourceRootUri = sourceRootUri,
                parentDocumentUri = parentDocumentUri,
                title = cleanedInfo.title,
                year = cleanedInfo.year,
                duration = duration,
                type = if (cleanedInfo.season != null) "EPISODE" else "MOVIE",
                seasonNumber = cleanedInfo.season,
                episodeNumber = cleanedInfo.episode,
                videoHeight = me.xdan.aperture.util.FilenameParser.videoHeight(name)
            )
            mediaDao.insertMedia(media)
        } else if (sourceRootUri != null &&
            (existing.sourceRootUri != sourceRootUri ||
                existing.parentDocumentUri != parentDocumentUri)) {
            mediaDao.updateMedia(
                existing.copy(
                    sourceRootUri = sourceRootUri,
                    parentDocumentUri = parentDocumentUri
                )
            )
        } else if (cleanedInfo.season != null &&
            (existing.seasonNumber == null || existing.episodeNumber == null)) {
            mediaDao.updateMedia(
                existing.copy(
                    title = cleanedInfo.title,
                    type = "EPISODE",
                    seasonNumber = cleanedInfo.season,
                    episodeNumber = cleanedInfo.episode,
                    tmdbId = null,
                    posterPath = null,
                    backdropPath = null,
                    logoPath = null,
                    overview = null,
                    metadataAttemptedAt = null
                )
            )
        }
    }

    private suspend fun scanSelectedFolder(folderUri: String) {
        val seenUris = mutableSetOf<String>()
        val readable = source.walkFolder(folderUri) { file ->
            if (!VideoFiles.isVideoFile(file.name)) return@walkFolder
            seenUris += file.location
            processFile(
                name = file.name,
                path = file.location,
                duration = file.durationMs,
                parserPath = file.parserPath,
                sourceRootUri = folderUri,
                parentDocumentUri = file.parentLocation
            )
        }
        if (!readable) return
        markMissing(mediaDao.getMediaFromSource(folderUri).filterNot { it.filePath in seenUris })
    }

    /** takes titles out of the library, with the artwork only they used */
    private suspend fun removeRecords(records: List<MediaRecord>) {
        if (records.isEmpty()) return
        records.forEach { mediaDao.deleteMedia(it.id) }
        val stillUsed = mediaDao.getAllMediaOnce().flatMap { listOfNotNull(it.posterPath, it.backdropPath, it.stillPath) }.toSet()
        val unused = records.flatMap { listOfNotNull(it.posterPath, it.backdropPath, it.stillPath) }.filter { it.isNotBlank() && it !in stillUsed }.toSet()
        runCatching { palettes?.forget(unused) }
    }

    /**
     * titles whose files have gone stay in the library, marked missing: a moved or renamed file
     * relinks to them on the next scan, keeping progress and My List. Only the user removes them.
     */
    private suspend fun markMissing(records: List<MediaRecord>) {
        val now = System.currentTimeMillis()
        records.filter { it.missingSince == null }.forEach { mediaDao.updateMedia(it.copy(missingSince = now)) }
    }

    /** missing titles, gathered once per scan, that a newly found file might be */
    private val missingPool = mutableListOf<MediaRecord>()

    private fun relinkCandidate(name: String, info: me.xdan.aperture.util.CleanedMediaInfo): MediaRecord? {
        missingPool.firstOrNull { source.fileName(it.filePath).equals(name, ignoreCase = true) }?.let { return it }
        return missingPool.firstOrNull { record ->
            val was = FilenameParser.parse(source.fileName(record.filePath), source.parserPath(record.filePath))
            was.title.equals(info.title, ignoreCase = true) && was.year == info.year &&
                was.season == info.season && was.episode == info.episode
        }
    }

    override suspend fun markMissingIfGone(mediaId: Long): Boolean = withContext(Dispatchers.IO) {
        val record = mediaDao.getRecordById(mediaId) ?: return@withContext false
        if (!source.isGone(record.filePath, record.parentDocumentUri)) return@withContext false
        markMissing(listOf(record))
        true
    }

    override fun getMissingMedia(): Flow<List<MediaEntity>> = getAllMedia().map { all -> all.filter { it.missingSince != null } }

    override suspend fun removeMissing(mediaId: Long) = withContext(Dispatchers.IO) {
        val record = mediaDao.getRecordById(mediaId) ?: return@withContext
        if (record.missingSince != null) removeRecords(listOf(record))
    }

    private fun selectedFolderUris(): Set<String> =
        folderPreferences.getStringSet(MEDIA_FOLDER_URIS, emptySet())?.toSet().orEmpty()

    private fun saveFolderUris(uris: Set<String>) {
        folderPreferences.edit().putStringSet(MEDIA_FOLDER_URIS, uris).apply()
    }

    private fun refreshMediaFolders() {
        _mediaFolders.value = loadMediaFolders()
    }

    private fun loadMediaFolders(): List<MediaFolder> = selectedFolderUris()
        .map(source::describeFolder)
        .sortedBy { it.name.lowercase() }

    private suspend fun prepareMetadata(mediaItems: List<MediaEntity>) {
        var firstError: String? = null
        val initialPosters = mediaItems.mapNotNull { it.posterPath }.distinct()
        _preparationProgress.value = LibraryPreparationProgress(
            stage = LibraryPreparationStage.MATCHING,
            totalItems = mediaItems.size,
            posterPaths = initialPosters
        )

        mediaItems.forEachIndexed { index, media ->
            updateCurrentItem(media.title, 0.1f)

            val shouldRefreshMissingMatch = (
                media.tmdbId == null ||
                    (media.type == "EPISODE" && media.episodeTitle == null)
                ) && (
                    media.metadataAttemptedAt == null ||
                        media.type == "EPISODE" ||
                        System.currentTimeMillis() - media.metadataAttemptedAt > METADATA_RETRY_INTERVAL_MS
                    )

            val updated = if (shouldRefreshMissingMatch) {
                runCatching {
                    syncMetadataInternal(media) { progress ->
                        updateCurrentItem(media.title, progress)
                    }
                }.getOrElse { exception ->
                    exception.printStackTrace()
                    if (firstError == null) firstError = exception.message
                    media
                }
            } else {
                updateCurrentItem(media.title, 0.9f)
                media
            }

            // warm backdrops while the library is being prepared so Home and Ambient can reuse the same cached asset.
            artworkPrefetcher.prefetchBackdrop(updated.backdropPath)
            artworkPrefetcher.prefetchLogo(updated.logoPath)

            val posters = (_preparationProgress.value.posterPaths + listOfNotNull(updated.posterPath))
                .distinct()
            _preparationProgress.value = _preparationProgress.value.copy(
                completedItems = index + 1,
                currentItemProgress = 1f,
                posterPaths = posters
            )
        }

        _preparationProgress.value = _preparationProgress.value.copy(
            stage = LibraryPreparationStage.COMPLETE,
            completedItems = mediaItems.size,
            currentTitle = null,
            currentItemProgress = 1f,
            errorMessage = firstError
        )
        backfillFilterMetadata()
    }

    /**
     * titles matched before genres, ratings and resolution were kept: the resolution comes from
     * the file name, and genres and rating from TMDB, looked up once per show or film
     */
    private suspend fun backfillFilterMetadata() {
        val records = mediaDao.getAllMediaOnce()
        records.filter { it.videoHeight == null }.forEach { record ->
            val height = me.xdan.aperture.util.FilenameParser.videoHeight(record.filePath.substringAfterLast('/')) ?: return@forEach
            mediaDao.updateMedia(record.copy(videoHeight = height))
        }
        if (AppBuild.TMDB_API_KEY.isBlank()) return
        val found = mutableMapOf<Pair<String, Int>, TmdbResult?>()
        mediaDao.getAllMediaOnce().filter { it.tmdbId != null && it.genres == null }.forEach { record ->
            val media = record.toEntity()
            val kind = if (media.type == "EPISODE") "tv" else "movie"
            val match = found.getOrPut(kind to media.tmdbId!!) {
                runCatching { searchWithRetry(mediaForMetadataLookup(media)).results.firstOrNull { it.id == media.tmdbId } }.getOrNull()
            } ?: return@forEach
            mediaDao.updateMedia(record.copy(genres = match.genreNames ?: "", rating = match.rating))
        }
        // backfill clearlogos for already-matched titles ("" marks titles with no TMDB logo)
        mediaDao.getAllMediaOnce().filter { it.tmdbId != null && it.logoPath == null }.forEach { record ->
            val tmdbId = record.tmdbId ?: return@forEach
            val isMovie = record.type == "MOVIE"
            val logo = fetchLogoPath(isMovie, tmdbId) ?: return@forEach
            mediaDao.updateMedia(record.copy(logoPath = logo))
            artworkPrefetcher.prefetchLogo(logo)
        }
    }

    private fun updateCurrentItem(title: String, progress: Float) {
        _preparationProgress.value = _preparationProgress.value.copy(
            currentTitle = title,
            currentItemProgress = progress.coerceIn(0f, 1f)
        )
    }

    override suspend fun syncMetadata(media: MediaEntity) {
        withContext(Dispatchers.IO) {
            runCatching { syncMetadataInternal(media) }.onFailure { it.printStackTrace() }
        }
    }

    override suspend fun searchMetadataCandidates(media: MediaEntity, query: String?): List<TmdbResult> =
        withContext(Dispatchers.IO) {
            val lookupMedia = if (query.isNullOrBlank()) {
                mediaForMetadataLookup(media)
            } else {
                media.copy(title = query.trim(), year = null)
            }
            searchWithRetry(lookupMedia).results
                .sortedByDescending { metadataMatchScore(lookupMedia, it) }
                .take(20)
        }

    override suspend fun applyMetadataCandidate(mediaId: Long, candidate: TmdbResult) {
        val media = mediaDao.getRecordById(mediaId)?.toEntity() ?: return
        val showTitle = candidate.title ?: candidate.name ?: media.title
        val logoPath = fetchLogoPath(media.type == "MOVIE", candidate.id)
        var updated = media.copy(
            tmdbId = candidate.id,
            genres = candidate.genreNames ?: media.genres,
            rating = candidate.rating ?: media.rating,
            title = showTitle,
            posterPath = candidate.posterPath,
            backdropPath = candidate.backdropPath,
            logoPath = logoPath,
            overview = candidate.overview,
            year = (candidate.releaseDate ?: candidate.firstAirDate)
                ?.take(4)?.toIntOrNull() ?: media.year,
            metadataAttemptedAt = System.currentTimeMillis()
        )
        if (media.type == "EPISODE") {
            updated = attachEpisodeMetadata(updated)
            // A manual show correction should correct every episode parsed under the old show title
            mediaDao.getEpisodeRecordsForShow(media.title).map { it.toEntity() }
                .filterNot { it.id == media.id }
                .forEach { sibling ->
                    mediaDao.updateMedia(
                        attachEpisodeMetadata(
                            sibling.copy(
                                title = showTitle,
                                tmdbId = candidate.id,
                                genres = candidate.genreNames ?: sibling.genres,
                                rating = candidate.rating ?: sibling.rating,
                                posterPath = candidate.posterPath,
                                backdropPath = candidate.backdropPath,
                                logoPath = logoPath,
                                overview = candidate.overview,
                                year = (candidate.firstAirDate ?: candidate.releaseDate)
                                    ?.take(4)?.toIntOrNull() ?: sibling.year,
                                metadataAttemptedAt = System.currentTimeMillis()
                            )
                        ).toRecord()
                    )
                }
        }
        mediaDao.updateMedia(updated.toRecord())
        artworkPrefetcher.prefetchBackdrop(updated.backdropPath)
        artworkPrefetcher.prefetchLogo(updated.logoPath)
    }

    private suspend fun syncMetadataInternal(
        media: MediaEntity,
        onProgress: (Float) -> Unit = {}
    ): MediaEntity {
        check(AppBuild.TMDB_API_KEY.isNotBlank()) { "TMDB API key is not configured" }

        if (media.type == "EPISODE" && media.tmdbId != null) {
            onProgress(0.45f)
            val resolvedLogo = media.logoPath ?: fetchLogoPath(isMovie = false, tmdbId = media.tmdbId)
            val updated = attachEpisodeMetadata(media).copy(
                logoPath = resolvedLogo,
                metadataAttemptedAt = System.currentTimeMillis()
            )
            mediaDao.updateMedia(updated.toRecord())
            artworkPrefetcher.prefetchBackdrop(updated.backdropPath)
            artworkPrefetcher.prefetchLogo(updated.logoPath)
            onProgress(0.95f)
            return updated
        }

        onProgress(0.3f)
        val lookupMedia = mediaForMetadataLookup(media)
        val showCacheKey = normaliseTitle(lookupMedia.title).takeIf { media.type == "EPISODE" }
        val result = showCacheKey?.let(showMatchCache::get) ?: run {
            val response = searchWithRetry(lookupMedia)
            response.results.maxByOrNull { metadataMatchScore(lookupMedia, it) }
                ?.also { match -> showCacheKey?.let { showMatchCache[it] = match } }
        }
        onProgress(0.75f)
        var updatedMedia = if (result == null) {
            media.copy(metadataAttemptedAt = System.currentTimeMillis())
        } else {
            val logoPath = fetchLogoPath(isMovie = media.type == "MOVIE", tmdbId = result.id)
            media.copy(
                tmdbId = result.id,
                genres = result.genreNames ?: media.genres,
                rating = result.rating ?: media.rating,
                posterPath = result.posterPath,
                backdropPath = result.backdropPath,
                logoPath = logoPath ?: media.logoPath,
                overview = result.overview,
                title = result.title ?: result.name ?: media.title,
                year = (result.releaseDate ?: result.firstAirDate)
                    ?.take(4)?.toIntOrNull() ?: media.year,
                metadataAttemptedAt = System.currentTimeMillis()
            )
        }
        if (result != null && updatedMedia.type == "EPISODE") {
            updatedMedia = attachEpisodeMetadata(updatedMedia)
        }
        mediaDao.updateMedia(updatedMedia.toRecord())
        artworkPrefetcher.prefetchBackdrop(updatedMedia.backdropPath)
        artworkPrefetcher.prefetchLogo(updatedMedia.logoPath)
        onProgress(0.95f)
        return updatedMedia
    }

    private fun mediaForMetadataLookup(media: MediaEntity): MediaEntity {
        val parsed = runCatching {
            FilenameParser.parse(source.fileName(media.filePath), source.parserPath(media.filePath))
        }.getOrNull() ?: return media
        return media.copy(
            title = parsed.title.ifBlank { media.title },
            year = parsed.year ?: media.year,
            type = if (parsed.season != null) "EPISODE" else media.type
        )
    }

    private suspend fun searchWithRetry(media: MediaEntity): me.xdan.aperture.data.remote.dto.TmdbSearchResponse {
        var lastFailure: Exception? = null
        repeat(MAX_METADATA_ATTEMPTS) { attempt ->
            try {
                return searchTmdb(media)
            } catch (exception: HttpException) {
                val retryable = exception.code() == 429 || exception.code() in 500..599
                if (!retryable || attempt == MAX_METADATA_ATTEMPTS - 1) throw exception
                lastFailure = exception
                val retryAfterMillis = exception.response()?.headers()?.get("Retry-After")
                    ?.toLongOrNull()
                    ?.times(1_000L)
                delay(retryAfterMillis ?: (1_000L shl attempt))
            } catch (exception: IOException) {
                if (attempt == MAX_METADATA_ATTEMPTS - 1) throw exception
                lastFailure = exception
                delay(1_000L shl attempt)
            }
        }
        throw lastFailure ?: IOException("TMDB metadata request failed")
    }

    private suspend fun searchTmdb(media: MediaEntity) = if (media.type == "MOVIE") {
        tmdbApi.searchMovie(media.title, media.year, AppBuild.TMDB_API_KEY)
    } else {
        tmdbApi.searchTvShow(media.title, media.year, AppBuild.TMDB_API_KEY)
    }

    /**
     * Fetches the best clearlogo path from TMDB for a movie or show. Returns `""` when TMDB
     * responded cleanly with no logo (so backfill doesn't re-ask every scan), or `null` on error
     */
    private suspend fun fetchLogoPath(isMovie: Boolean, tmdbId: Int): String? {
        if (AppBuild.TMDB_API_KEY.isBlank()) return null
        val kind = if (isMovie) "movie" else "tv"
        val cacheKey = kind to tmdbId
        logoCache[cacheKey]?.let { return it }
        val preferredLang = Locale.getDefault().language.takeIf { it.isNotBlank() }?.lowercase() ?: "en"
        val languages = if (preferredLang == "en") "en,null" else "$preferredLang,en,null"
        val response = runCatching {
            if (isMovie) {
                tmdbApi.getMovieImages(tmdbId, AppBuild.TMDB_API_KEY, languages)
            } else {
                tmdbApi.getTvImages(tmdbId, AppBuild.TMDB_API_KEY, languages)
            }
        }.getOrNull() ?: return null
        val logo = selectBestTmdbLogo(response.logos, preferredLang).orEmpty()
        logoCache[cacheKey] = logo
        return logo
    }

    private suspend fun attachEpisodeMetadata(media: MediaEntity): MediaEntity {
        val seriesId = media.tmdbId ?: return media
        val season = media.seasonNumber ?: return media
        val episode = media.episodeNumber ?: return media
        val result = runCatching {
            tmdbApi.getTvEpisode(seriesId, season, episode, AppBuild.TMDB_API_KEY)
        }.getOrNull() ?: return media
        return media.copy(
            episodeTitle = result.name,
            episodeOverview = result.overview,
            stillPath = result.stillPath
        )
    }

    private fun metadataMatchScore(media: MediaEntity, result: TmdbResult): Int {
        val candidateTitle = result.title ?: result.name ?: return Int.MIN_VALUE
        val query = normaliseTitle(media.title)
        val candidate = normaliseTitle(candidateTitle)
        val queryTokens = query.split(' ').filter { it.isNotBlank() }.toSet()
        val candidateTokens = candidate.split(' ').filter { it.isNotBlank() }.toSet()
        val overlap = queryTokens.intersect(candidateTokens).size
        val union = queryTokens.union(candidateTokens).size.coerceAtLeast(1)
        val queryNumbers = NUMBER_TOKEN_REGEX.findAll(query).map { it.value }.toSet()
        val candidateNumbers = NUMBER_TOKEN_REGEX.findAll(candidate).map { it.value }.toSet()
        val candidateYear = (result.releaseDate ?: result.firstAirDate)
            ?.take(4)
            ?.toIntOrNull()

        var score = overlap * 100 / union
        if (query == candidate) score += 1_000
        if (candidate.startsWith(query) || query.startsWith(candidate)) score += 80
        score += when {
            queryNumbers == candidateNumbers -> 220
            queryNumbers.isNotEmpty() || candidateNumbers.isNotEmpty() -> -300
            else -> 0
        }
        if (media.year != null && candidateYear != null) {
            score += if (media.year == candidateYear) 140 else -80
        }
        return score
    }

    private fun normaliseTitle(title: String): String = title
        .lowercase()
        .replace(Regex("['’`´]"), "")
        .replace(NON_ALPHANUMERIC_REGEX, " ")
        .replace(MULTIPLE_SPACES_REGEX, " ")
        .trim()

    private companion object {
        const val MEDIA_FOLDER_PREFERENCES = "media_folders"
        const val MEDIA_FOLDER_URIS = "folder_uris"
        const val MAX_METADATA_ATTEMPTS = 3
        const val METADATA_RETRY_INTERVAL_MS = 7L * 24L * 60L * 60L * 1_000L
        val NUMBER_TOKEN_REGEX = Regex("\\b\\d+\\b")
        val NON_ALPHANUMERIC_REGEX = Regex("[^a-z0-9]+")
        val MULTIPLE_SPACES_REGEX = Regex("\\s+")
    }
}
