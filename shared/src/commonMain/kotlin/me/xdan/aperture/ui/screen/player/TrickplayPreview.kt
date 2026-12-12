package me.xdan.aperture.ui.screen.player

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicLong

/**
 * Jellyfin Trickplay sprite-sheet specification for an active stream
 * Each JPEG tile at [tileUrl] contains a [tileWidth] x [tileHeight] grid of [width] x [height]
 * thumbnails spaced [intervalMs] apart
 */
data class TrickplaySpec(
    val baseUrl: String,
    val itemId: String,
    val mediaSourceId: String,
    val accessToken: String,
    val width: Int,
    val height: Int,
    val tileWidth: Int,
    val tileHeight: Int,
    val thumbnailCount: Int,
    val intervalMs: Int,
) {
    val tilesPerSheet: Int get() = (tileWidth * tileHeight).coerceAtLeast(1)

    fun isValid(): Boolean =
        baseUrl.isNotBlank() &&
            itemId.isNotBlank() &&
            width > 0 &&
            height > 0 &&
            tileWidth > 0 &&
            tileHeight > 0 &&
            thumbnailCount > 0 &&
            intervalMs > 0

    fun frameIndexFor(positionMs: Long): Int {
        if (!isValid()) return -1
        return (positionMs.coerceAtLeast(0L) / intervalMs).toInt()
            .coerceIn(0, thumbnailCount - 1)
    }

    fun quantise(positionMs: Long): Long {
        if (!isValid()) return positionMs.coerceAtLeast(0L)
        return frameIndexFor(positionMs).toLong() * intervalMs.toLong()
    }

    /** Returns (tileIndex, cropX, cropY) for [frameIndex], or null if invalid */
    fun tileLocation(frameIndex: Int): Triple<Int, Int, Int>? {
        if (!isValid() || frameIndex < 0 || frameIndex >= thumbnailCount) return null
        val tileIndex = frameIndex / tilesPerSheet
        val indexInTile = frameIndex % tilesPerSheet
        val col = indexInTile % tileWidth
        val row = indexInTile / tileWidth
        return Triple(tileIndex, col * width, row * height)
    }

    fun tileUrl(tileIndex: Int): String {
        val base = baseUrl.trimEnd('/')
        val query = buildList {
            if (mediaSourceId.isNotBlank()) add("mediaSourceId=$mediaSourceId")
            if (accessToken.isNotBlank()) add("api_key=$accessToken")
        }.joinToString("&")
        return if (query.isNotEmpty()) {
            "$base/Videos/$itemId/Trickplay/$width/$tileIndex.jpg?$query"
        } else {
            "$base/Videos/$itemId/Trickplay/$width/$tileIndex.jpg"
        }
    }
}

/** current stream's Trickplay spec when available, null for local files or servers without Trickplay. */
val LocalTrickplaySpec = staticCompositionLocalOf<TrickplaySpec?> { null }

/** Platform-decoded sprite sheet capable of cropping individual thumbnails */
interface SpriteSheet {
    fun crop(x: Int, y: Int, width: Int, height: Int): ImageBitmap?
    fun close() {}
}

expect fun decodeSpriteSheet(bytes: ByteArray): SpriteSheet?

/**
 * Tier-1 Jellyfin Trickplay preview loader with decoded sprite-sheet LRU (8 sheets = ~800 frames),
 * cropped-frame LRU (96 frames), instant 0ms [peek], and latest-wins coalescing
 * returns null if a tile can't be fetched so callers can fall back seamlessly to Tier-2 decoding.
 */
class TrickplayPreviewLoader(val spec: TrickplaySpec) {
    private val mutex = Mutex()
    private val requestGen = AtomicLong(0L)
    private val failedTiles = HashSet<Int>()

    private val sheets = object : LinkedHashMap<Int, SpriteSheet>(SHEET_CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, SpriteSheet>?): Boolean {
            if (size > SHEET_CACHE_SIZE) {
                eldest?.value?.close()
                return true
            }
            return false
        }
    }

    private val frames = object : LinkedHashMap<Int, ImageBitmap>(FRAME_CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, ImageBitmap>?): Boolean =
            size > FRAME_CACHE_SIZE
    }

    /** instant 0ms lookup from the frame cache or an already-decoded sprite sheet */
    fun peek(positionMs: Long): ImageBitmap? {
        val frameIndex = spec.frameIndexFor(positionMs)
        if (frameIndex < 0) return null
        synchronized(this) {
            frames[frameIndex]?.let { return it }
            val (tileIndex, x, y) = spec.tileLocation(frameIndex) ?: return null
            val sheet = sheets[tileIndex] ?: return null
            val cropped = runCatching { sheet.crop(x, y, spec.width, spec.height) }.getOrNull() ?: return null
            frames[frameIndex] = cropped
            return cropped
        }
    }

    suspend fun load(positionMs: Long): ImageBitmap? {
        peek(positionMs)?.let { return it }
        val frameIndex = spec.frameIndexFor(positionMs)
        if (frameIndex < 0) return null
        val (tileIndex, x, y) = spec.tileLocation(frameIndex) ?: return null
        synchronized(this) {
            if (tileIndex in failedTiles) return null
        }

        val gen = requestGen.incrementAndGet()
        return withContext(Dispatchers.IO) {
            if (requestGen.get() != gen) return@withContext null
            mutex.withLock {
                if (requestGen.get() != gen) return@withLock null
                peek(positionMs)?.let { return@withLock it }
                synchronized(this@TrickplayPreviewLoader) {
                    if (tileIndex in failedTiles) return@withLock null
                }

                val bytes = fetchTileBytes(spec.tileUrl(tileIndex))
                if (bytes == null) {
                    synchronized(this@TrickplayPreviewLoader) { failedTiles.add(tileIndex) }
                    return@withLock null
                }
                val sheet = runCatching { decodeSpriteSheet(bytes) }.getOrNull()
                if (sheet == null) {
                    synchronized(this@TrickplayPreviewLoader) { failedTiles.add(tileIndex) }
                    return@withLock null
                }
                val cropped = runCatching { sheet.crop(x, y, spec.width, spec.height) }.getOrNull()
                synchronized(this@TrickplayPreviewLoader) {
                    sheets[tileIndex] = sheet
                    if (cropped != null) frames[frameIndex] = cropped
                }
                cropped
            }
        }
    }

    fun clear() {
        requestGen.incrementAndGet()
        synchronized(this) {
            frames.clear()
            sheets.values.forEach { runCatching { it.close() } }
            sheets.clear()
            failedTiles.clear()
        }
    }

    private fun fetchTileBytes(url: String): ByteArray? = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4_000
            readTimeout = 6_000
            instanceFollowRedirects = true
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private companion object {
        const val SHEET_CACHE_SIZE = 8
        const val FRAME_CACHE_SIZE = 96
    }
}
