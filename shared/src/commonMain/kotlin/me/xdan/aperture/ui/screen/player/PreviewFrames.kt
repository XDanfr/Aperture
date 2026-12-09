package me.xdan.aperture.ui.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/** small low-res frames for the scrubbing preview, decoded apart from the active player */
interface PreviewFrames {
    /** instant cache lookup without suspending or blocking; returns null on a cache miss */
    fun peek(sourcePath: String, positionMs: Long): ImageBitmap? = null
    suspend fun load(sourcePath: String, positionMs: Long): ImageBitmap?
    fun clear()
}

object PreviewFrameLoader {
    const val PREVIEW_WIDTH = 240
    const val PREVIEW_HEIGHT = 135
    private const val QUANTUM_MS = 2_000L

    /**
     * positions are quantised so scrubbing reuses frames and hits keyframes cleanly
     * long titles use a slightly wider quantum to avoid decoding redundant frames over HTTP/4K
     */
    fun quantise(positionMs: Long, durationMs: Long = 0L): Long {
        val quantum = when {
            durationMs >= 2 * 60 * 60 * 1_000L -> 10_000L
            durationMs >= 45 * 60 * 1_000L -> 5_000L
            else -> QUANTUM_MS
        }
        return (positionMs.coerceAtLeast(0L) / quantum) * quantum
    }
}

@Composable
expect fun rememberPreviewFrames(): PreviewFrames
