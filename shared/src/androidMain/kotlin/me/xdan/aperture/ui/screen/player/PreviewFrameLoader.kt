package me.xdan.aperture.ui.screen.player

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.util.LinkedHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * extracts low-res video preview frames without disturbing the active Media3 player
 * Uses native API 27+ [MediaMetadataRetriever.getScaledFrameAtTime] (240×135), supports both
 * local files and HTTP/HTTPS Jellyfin streams, caches up to 64 frames, and coalesces rapid scrubs.
 */
class AndroidPreviewFrameLoader(
    private val context: Context,
    private val cacheSize: Int = DEFAULT_CACHE_SIZE
) {
    private val mutex = Mutex()
    private val requestGen = AtomicLong(0L)
    private val cache = object : LinkedHashMap<Long, ImageBitmap>(cacheSize, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, ImageBitmap>?): Boolean =
            size > cacheSize
    }

    private var source: String? = null
    private var retriever: MediaMetadataRetriever? = null

    fun peek(sourcePath: String, positionMs: Long): ImageBitmap? = synchronized(cache) {
        if (source != sourcePath) return@synchronized null
        cache[positionMs]
    }

    suspend fun load(
        sourcePath: String,
        positionMs: Long
    ): ImageBitmap? {
        peek(sourcePath, positionMs)?.let { return it }
        val gen = requestGen.incrementAndGet()
        return withContext(Dispatchers.IO) {
            if (requestGen.get() != gen) return@withContext null
            mutex.withLock {
                if (requestGen.get() != gen) return@withLock null
                ensureRetriever(sourcePath)
                synchronized(cache) {
                    cache[positionMs]?.let { return@withLock it }
                }
                val bitmap: Bitmap? = runCatching {
                    retriever?.getScaledFrameAtTime(
                        positionMs * 1_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        PreviewFrameLoader.PREVIEW_WIDTH,
                        PreviewFrameLoader.PREVIEW_HEIGHT
                    )
                }.getOrNull()

                val image = bitmap?.asImageBitmap()
                if (image != null) {
                    synchronized(cache) {
                        cache[positionMs] = image
                    }
                }
                image
            }
        }
    }

    fun clear() {
        requestGen.incrementAndGet()
        synchronized(cache) {
            cache.clear()
            source = null
        }
        releaseRetriever()
    }

    private fun ensureRetriever(sourcePath: String) {
        if (source == sourcePath && retriever != null) return

        synchronized(cache) {
            cache.clear()
            source = sourcePath
        }

        releaseRetriever()
        retriever = runCatching {
            MediaMetadataRetriever().apply {
                when {
                    sourcePath.startsWith("http://") || sourcePath.startsWith("https://") -> {
                        setDataSource(sourcePath, emptyMap())
                    }
                    sourcePath.startsWith("content://") -> {
                        context.contentResolver.openFileDescriptor(Uri.parse(sourcePath), "r")
                            ?.use { descriptor ->
                                setDataSource(descriptor.fileDescriptor)
                            }
                            ?: error("Unable to open preview source: $sourcePath")
                    }
                    else -> {
                        setDataSource(File(sourcePath).absolutePath)
                    }
                }
            }
        }.getOrNull()
    }

    private fun releaseRetriever() {
        retriever?.runCatching { release() }
        retriever = null
    }

    companion object {
        private const val DEFAULT_CACHE_SIZE = 64

        fun quantise(positionMs: Long, durationMs: Long = 0L): Long =
            PreviewFrameLoader.quantise(positionMs, durationMs)
    }
}

@Composable
actual fun rememberPreviewFrames(): PreviewFrames {
    val context = LocalContext.current
    return remember(context) {
        val loader = AndroidPreviewFrameLoader(context)
        object : PreviewFrames {
            override fun peek(sourcePath: String, positionMs: Long): ImageBitmap? =
                loader.peek(sourcePath, positionMs)

            override suspend fun load(sourcePath: String, positionMs: Long): ImageBitmap? =
                loader.load(sourcePath, positionMs)

            override fun clear() = loader.clear()
        }
    }
}
