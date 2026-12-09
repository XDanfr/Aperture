package me.xdan.aperture.ui.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.xdan.aperture.desktop.mpv.MpvFrameGrabber
import java.util.concurrent.atomic.AtomicLong

/**
 * Low-res desktop scrub frame loader with a 96-frame LRU cache, 0ms [peek], and latest-wins
 * coalescing so rapid scrubbing never queues stale seeks behind earlier positions
 */
private class DesktopPreviewFrames : PreviewFrames {
    private val mutex = Mutex()
    private val requestGen = AtomicLong(0L)
    private var grabber: MpvFrameGrabber? = null
    private var source: String? = null
    private val cache = object : LinkedHashMap<Long, ImageBitmap>(CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, ImageBitmap>?) = size > CACHE_SIZE
    }

    override fun peek(sourcePath: String, positionMs: Long): ImageBitmap? = synchronized(cache) {
        if (source != sourcePath) return@synchronized null
        cache[positionMs]
    }

    override suspend fun load(sourcePath: String, positionMs: Long): ImageBitmap? {
        peek(sourcePath, positionMs)?.let { return it }
        val gen = requestGen.incrementAndGet()
        return withContext(Dispatchers.IO) {
            if (requestGen.get() != gen) return@withContext null
            mutex.withLock {
                if (requestGen.get() != gen) return@withLock null
                synchronized(cache) {
                    if (source != sourcePath) {
                        cache.clear()
                        source = sourcePath
                    } else {
                        cache[positionMs]?.let { return@withLock it }
                    }
                }
                val activeGrabber = grabber ?: MpvFrameGrabber.create()?.also { grabber = it } ?: return@withLock null
                val frame = runCatching {
                    activeGrabber.grab(
                        path = sourcePath,
                        positionMs = positionMs,
                        width = PreviewFrameLoader.PREVIEW_WIDTH,
                        height = PreviewFrameLoader.PREVIEW_HEIGHT,
                        shouldCancel = { requestGen.get() != gen }
                    )
                }.getOrNull()?.use { it.toComposeImageBitmap() }
                if (frame != null) {
                    synchronized(cache) { cache[positionMs] = frame }
                }
                frame
            }
        }
    }

    override fun clear() {
        requestGen.incrementAndGet()
        val released = grabber
        grabber = null
        synchronized(cache) {
            source = null
            cache.clear()
        }
        // off the UI thread, and only once any in-flight grab has finished with it
        if (released != null) {
            Thread({ kotlinx.coroutines.runBlocking { mutex.withLock { released.release() } } }, "mpv-preview-release").start()
        }
    }

    private companion object {
        const val CACHE_SIZE = 96
    }
}

@Composable
actual fun rememberPreviewFrames(): PreviewFrames = remember { DesktopPreviewFrames() }
