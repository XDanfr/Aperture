package me.xdan.aperture.desktop.mpv

import com.sun.jna.Memory
import com.sun.jna.Pointer
import com.sun.jna.ptr.PointerByReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import me.xdan.aperture.platform.Log
import me.xdan.aperture.ui.screen.player.VideoZoomMode
import me.xdan.aperture.ui.screen.player.VideoZoomSettings
import me.xdan.aperture.ui.screen.player.computeVideoTargetRect
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * frames from libmpv's software renderer, drawn by Compose
 *
 * mpv renders on its own thread straight into the back of two Skia bitmaps; the front one is what
 * compose draws. Rendering in software keeps video an ordinary layer in the Compose scene, so the
 * shared player OSD, quick menu and subtitles draw over it exactly as they do over Android's
 * PlayerView. Decoding still uses the GPU where available (hwdec=auto-copy).
 */
internal class MpvVideoOutput(private val lib: LibMpv, private val mpv: Pointer) {
    private val renderContext: Pointer
    // JNA only keeps a weak reference to callbacks; this field keeps it alive
    private val updateCallback = LibMpv.RenderUpdateCallback { requestRender() }

    private val swapLock = ReentrantLock()
    private val wake = Object()
    private var renderPending = false
    @Volatile private var running = true
    @Volatile private var targetWidth = 0
    @Volatile private var targetHeight = 0
    /** Active zoom/scaling mode, handled here rather than with mpv's panscan (see [setZoomSettings]) */
    @Volatile private var zoomSettings = VideoZoomSettings()
    @Volatile private var videoDisplayWidth = 0f
    @Volatile private var videoDisplayHeight = 0f
    @Volatile private var lastKeepAspect: Boolean? = null

    private var front: Bitmap? = null
    private var back: Bitmap? = null

    private val _frames = MutableStateFlow(0L)
    /** increments each time a new frame is ready to draw :/ */
    val frames: StateFlow<Long> = _frames.asStateFlow()

    private val renderThread: Thread

    init {
        val apiType = cString("sw")
        val params = RenderParams(LibMpv.RENDER_PARAM_API_TYPE to apiType)
        val result = PointerByReference()
        val status = lib.mpv_render_context_create(result, mpv, params.memory)
        check(status >= 0) { "mpv_render_context_create failed: ${lib.mpv_error_string(status)}" }
        renderContext = result.value
        lib.mpv_render_context_set_update_callback(renderContext, updateCallback, null)
        renderThread = Thread(::renderLoop, "mpv-render").apply {
            isDaemon = true
            start()
        }
    }

    /**
     * the surface's size in pixels. Rendering is capped at 1080p (keeping the window's shape) and
     * skia scales the rest of the way, which keeps software rendering cheap on 4K displays
     */
    fun setTargetSize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        val scale = min(1f, min(MAX_RENDER_WIDTH.toFloat() / width, MAX_RENDER_HEIGHT.toFloat() / height))
        val w = (width * scale).roundToInt().coerceAtLeast(1)
        val h = (height * scale).roundToInt().coerceAtLeast(1)
        if (w == targetWidth && h == targetHeight) return
        targetWidth = w
        targetHeight = h
        requestRender()
    }

    private fun requestRender() {
        synchronized(wake) {
            renderPending = true
            wake.notifyAll()
        }
    }

    private fun renderLoop() {
        // R, G, B and a padding byte, which mpv leaves at 0. Skia's RGB_888X ignores that byte;
        // declaring BGRA as opaque instead would carry the 0 through as alpha and draw nothing
        val format = cString("rgb0")
        val size = Memory(8)
        val stride = Memory(8)
        while (running) {
            synchronized(wake) {
                while (!renderPending && running) wake.wait()
                renderPending = false
            }
            if (!running) break
            val flags = lib.mpv_render_context_update(renderContext)
            val (width, height) = renderSize() ?: continue
            val target = back?.takeIf { it.width == width && it.height == height }
            val resized = target == null
            if (flags and LibMpv.RENDER_UPDATE_FRAME == 0L && !resized) continue

            val bitmap = target ?: newBitmap(width, height).also { fresh ->
                back?.close()
                back = fresh
            }
            val pixels = bitmap.peekPixels() ?: continue
            size.setInt(0, width)
            size.setInt(4, height)
            stride.setLong(0, bitmap.rowBytes.toLong())
            val params = RenderParams(
                LibMpv.RENDER_PARAM_SW_SIZE to size,
                LibMpv.RENDER_PARAM_SW_FORMAT to format,
                LibMpv.RENDER_PARAM_SW_STRIDE to stride,
                LibMpv.RENDER_PARAM_SW_POINTER to Pointer(pixels.addr),
            )
            val status = lib.mpv_render_context_render(renderContext, params.memory)
            if (status < 0) {
                Log.w(TAG, "Render failed: ${lib.mpv_error_string(status)}")
                continue
            }
            bitmap.notifyPixelsChanged()
            swapLock.withLock {
                back = front
                front = bitmap
            }
            _frames.value++
        }
    }

    /**
     * The bitmap size to render at. For [VideoZoomMode.FILL], mpv renders into a bitmap with the
     * video's own shape that covers the view and [draw] crops the overflow. For
     * [VideoZoomMode.ORIGINAL] and [VideoZoomMode.MANUAL], mpv renders into the video's own shape
     * with no baked-in letterbox bars and [draw] positions, scales, and clips it onto the canvas
     */
    private fun renderSize(): Pair<Int, Int>? {
        val viewW = targetWidth
        val viewH = targetHeight
        if (viewW <= 0 || viewH <= 0) return null
        refreshVideoDisplaySize()
        val mode = zoomSettings.mode
        val aspect = videoAspect()
        val useUnstretchedVideoShape = (mode == VideoZoomMode.FILL || mode == VideoZoomMode.ORIGINAL || mode == VideoZoomMode.MANUAL) && aspect != null
        val keepAspect = when {
            mode == VideoZoomMode.STRETCH -> false
            useUnstretchedVideoShape -> false
            else -> true
        }
        if (keepAspect != lastKeepAspect) {
            lastKeepAspect = keepAspect
            lib.mpv_set_property_string(mpv, "keepaspect", if (keepAspect) "yes" else "no")
        }
        if (aspect == null || !useUnstretchedVideoShape) return viewW to viewH
        val w: Float
        val h: Float
        if (mode == VideoZoomMode.FILL) {
            if (viewW.toFloat() / viewH > aspect) {
                w = viewW.toFloat()
                h = w / aspect
            } else {
                h = viewH.toFloat()
                w = h * aspect
            }
        } else {
            if (aspect >= viewW.toFloat() / viewH) {
                w = viewW.toFloat()
                h = w / aspect
            } else {
                h = viewH.toFloat()
                w = h * aspect
            }
        }
        val scale = min(1f, min(MAX_RENDER_WIDTH / w, MAX_RENDER_HEIGHT / h))
        return (w * scale).roundToInt().coerceAtLeast(1) to (h * scale).roundToInt().coerceAtLeast(1)
    }

    private fun refreshVideoDisplaySize() {
        val dw = floatProperty("video-params/dw") ?: floatProperty("video-params/w")
        val dh = floatProperty("video-params/dh") ?: floatProperty("video-params/h")
        if (dw != null && dh != null && dw > 0f && dh > 0f) {
            videoDisplayWidth = dw
            videoDisplayHeight = dh
        }
    }

    private fun floatProperty(name: String): Float? {
        val ptr = lib.mpv_get_property_string(mpv, name) ?: return null
        return try {
            ptr.getString(0).toFloatOrNull()?.takeIf { it > 0f && it.isFinite() }
        } finally {
            lib.mpv_free(ptr)
        }
    }

    private fun videoAspect(): Float? = floatProperty("video-params/aspect")

    private fun newBitmap(width: Int, height: Int): Bitmap {
        // rows aligned to 64 bytes let mpv use its fast SIMD paths
        val rowBytes = (width * 4 + 63) / 64 * 64
        return Bitmap().apply {
            allocPixels(ImageInfo(width, height, ColorType.RGB_888X, ColorAlphaType.OPAQUE), rowBytes)
        }
    }

    /** Draws the latest frame into [dst] on [canvas]. Called on the UI thread. */
    fun draw(canvas: Canvas, dst: Rect) {
        val settings = zoomSettings
        swapLock.withLock {
            val frame = front ?: return
            val fw = frame.width.toFloat()
            val fh = frame.height.toFloat()
            var src = Rect.makeWH(fw, fh)
            var targetDst = dst
            var clipToViewport = false
            when (settings.mode) {
                VideoZoomMode.FILL -> if (dst.width > 0f && dst.height > 0f) {
                    val dstAspect = dst.width / dst.height
                    src = if (fw / fh > dstAspect) {
                        val cw = fh * dstAspect
                        Rect.makeXYWH((fw - cw) / 2f, 0f, cw, fh)
                    } else {
                        val ch = fw / dstAspect
                        Rect.makeXYWH(0f, (fh - ch) / 2f, fw, ch)
                    }
                }
                VideoZoomMode.ORIGINAL, VideoZoomMode.MANUAL -> {
                    val rect = computeVideoTargetRect(
                        settings = settings,
                        viewportWidth = dst.width,
                        viewportHeight = dst.height,
                        videoDisplayWidth = videoDisplayWidth,
                        videoDisplayHeight = videoDisplayHeight
                    )
                    if (rect != null) {
                        targetDst = Rect.makeXYWH(rect.left, rect.top, rect.width, rect.height)
                        clipToViewport = true
                    }
                }
                VideoZoomMode.FIT, VideoZoomMode.STRETCH -> Unit
            }
            if (clipToViewport) {
                canvas.save()
                canvas.clipRect(dst)
            }
            try {
                Image.makeFromBitmap(frame).use { image ->
                    canvas.drawImageRect(
                        image,
                        src,
                        targetDst,
                        FilterMipmap(FilterMode.LINEAR, MipmapMode.NONE),
                        paint,
                        true
                    )
                }
            } finally {
                if (clipToViewport) {
                    canvas.restore()
                }
            }
        }
    }

    /**
     * original, fit, crop-to-fill, manual zoom, or stretch
     *
     * zoom never uses mpv's panscan: the software renderer crops the source frame at whatever
     * offset panscan gives, and an odd offset on a 4:2:0 frame trips an assertion in
     * mp_image_crop that aborts the whole app
     */
    fun setZoomSettings(settings: VideoZoomSettings) {
        if (zoomSettings == settings) return
        zoomSettings = settings
        lastKeepAspect = null
        lib.mpv_set_property_string(mpv, "panscan", "0")
        requestRender()
    }

    /** must run before the mpv handle is destroyed */
    fun release() {
        running = false
        requestRender()
        renderThread.join(2_000)
        lib.mpv_render_context_set_update_callback(renderContext, null, null)
        lib.mpv_render_context_free(renderContext)
        swapLock.withLock {
            front?.close()
            back?.close()
            front = null
            back = null
        }
    }

    private companion object {
        const val TAG = "MpvVideoOutput"
        const val MAX_RENDER_WIDTH = 1920
        const val MAX_RENDER_HEIGHT = 1080
        val paint = Paint()
    }
}
