package me.xdan.aperture.ui.screen.player

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * video zoom and scaling modes offered in the player Quick Menu
 */
enum class VideoZoomMode(
    val label: String,
    val description: String,
    val media3Mode: Int
) {
    ORIGINAL("Original", "Show at native video resolution", VideoResizeModes.FIT),
    FIT("Fit", "Show the complete picture", VideoResizeModes.FIT),
    FILL("Fill", "Fill the screen and crop the edges", VideoResizeModes.ZOOM),
    MANUAL("Manual", "Custom zoom, width, and height", VideoResizeModes.FIT),
    STRETCH("Stretch", "Fill the screen without preserving shape", VideoResizeModes.FILL)
}

/**
 * User-configured multipliers for [VideoZoomMode.MANUAL]
 *
 * [amount] zooms uniformly on both axes; [width] and [height] adjust each axis independently
 */
data class ManualZoomSettings(
    val amount: Float = 1f,
    val width: Float = 1f,
    val height: Float = 1f
) {
    val scaleX: Float get() = (amount * width).coerceIn(MIN_AXIS_SCALE, MAX_AXIS_SCALE)
    val scaleY: Float get() = (amount * height).coerceIn(MIN_AXIS_SCALE, MAX_AXIS_SCALE)

    fun normalized(): ManualZoomSettings = ManualZoomSettings(
        amount = snap(amount),
        width = snap(width),
        height = snap(height)
    )

    fun isDefault(): Boolean =
        abs(amount - 1f) < 0.001f && abs(width - 1f) < 0.001f && abs(height - 1f) < 0.001f

    fun summary(): String =
        "${formatZoomPercent(amount)} · W ${formatZoomPercent(width)} · H ${formatZoomPercent(height)}"

    companion object {
        const val MIN_VALUE = 0.5f
        const val MAX_VALUE = 3.0f
        const val STEP = 0.05f
        const val MIN_AXIS_SCALE = 0.25f
        const val MAX_AXIS_SCALE = 4.0f

        fun snap(value: Float): Float {
            val clamped = value.coerceIn(MIN_VALUE, MAX_VALUE)
            return ((clamped / STEP).roundToInt() * STEP).coerceIn(MIN_VALUE, MAX_VALUE)
        }
    }
}

data class VideoZoomSettings(
    val mode: VideoZoomMode = VideoZoomMode.FIT,
    val manual: ManualZoomSettings = ManualZoomSettings()
)

data class VideoRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

fun formatZoomPercent(value: Float): String = "${(value * 100f).roundToInt()}%"

/**
 * Computes the centered target rectangle (in viewport pixels) for [VideoZoomMode.ORIGINAL] and
 * [VideoZoomMode.MANUAL] modes
 *
 * returns null when the mode should use the platform's native fit/fill/stretch sizing or when
 * viewport or video dimensions are not yet known
 */
fun computeVideoTargetRect(
    settings: VideoZoomSettings,
    viewportWidth: Float,
    viewportHeight: Float,
    videoDisplayWidth: Float,
    videoDisplayHeight: Float
): VideoRect? {
    if (viewportWidth <= 0f || viewportHeight <= 0f) return null
    if (videoDisplayWidth <= 0f || videoDisplayHeight <= 0f) return null

    val targetWidth: Float
    val targetHeight: Float
    when (settings.mode) {
        VideoZoomMode.ORIGINAL -> {
            targetWidth = videoDisplayWidth
            targetHeight = videoDisplayHeight
        }
        VideoZoomMode.MANUAL -> {
            val videoAspect = videoDisplayWidth / videoDisplayHeight
            val viewAspect = viewportWidth / viewportHeight
            val fitWidth: Float
            val fitHeight: Float
            if (videoAspect > viewAspect) {
                fitWidth = viewportWidth
                fitHeight = viewportWidth / videoAspect
            } else {
                fitHeight = viewportHeight
                fitWidth = viewportHeight * videoAspect
            }
            targetWidth = fitWidth * settings.manual.scaleX
            targetHeight = fitHeight * settings.manual.scaleY
        }
        VideoZoomMode.FIT, VideoZoomMode.FILL, VideoZoomMode.STRETCH -> return null
    }

    val w = targetWidth.coerceAtLeast(1f)
    val h = targetHeight.coerceAtLeast(1f)
    return VideoRect(
        left = (viewportWidth - w) / 2f,
        top = (viewportHeight - h) / 2f,
        width = w,
        height = h
    )
}
