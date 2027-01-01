@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package me.xdan.aperture.ui.screen.player

import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import kotlin.math.roundToInt
import me.xdan.aperture.platform.Log

actual typealias PlayerCues = CueGroup

@Composable
actual fun PlayerVideoSurface(
    output: Any?,
    useGLSurface: Boolean,
    zoomSettings: VideoZoomSettings,
    modifier: Modifier
) {
    val nativePlayer = output as? Player
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var videoSize by remember(nativePlayer) { mutableStateOf(nativePlayer?.videoSize ?: VideoSize.UNKNOWN) }

    DisposableEffect(nativePlayer) {
        if (nativePlayer == null) return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(size: VideoSize) {
                videoSize = size
            }
        }
        nativePlayer.addListener(listener)
        videoSize = nativePlayer.videoSize
        onDispose { nativePlayer.removeListener(listener) }
    }

    val targetRect = remember(zoomSettings, containerSize, videoSize) {
        val displayWidth = videoSize.width * videoSize.pixelWidthHeightRatio
        val displayHeight = videoSize.height.toFloat()
        computeVideoTargetRect(
            settings = zoomSettings,
            viewportWidth = containerSize.width.toFloat(),
            viewportHeight = containerSize.height.toFloat(),
            videoDisplayWidth = displayWidth,
            videoDisplayHeight = displayHeight
        )
    }

    key(useGLSurface) {
        AndroidView(
            factory = { context ->
                val themedContext = if (useGLSurface) {
                    ContextThemeWrapper(context, me.xdan.aperture.shared.R.style.PlayerViewGL)
                } else {
                    context
                }
                Log.d("PlayerScreen", "Creating PlayerView, initial nativePlayer: ${nativePlayer != null}, useGLSurface: $useGLSurface")
                val playerView = PlayerView(themedContext).apply {
                    useController = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    subtitleView?.visibility = View.GONE
                    this.player = nativePlayer
                }
                FrameLayout(context).apply {
                    clipChildren = true
                    clipToPadding = true
                    isFocusable = false
                    isFocusableInTouchMode = false
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    addView(
                        playerView,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            Gravity.CENTER
                        )
                    )
                }
            },
            update = { container ->
                val view = container.getChildAt(0) as? PlayerView ?: return@AndroidView
                if (view.player != nativePlayer) {
                    Log.d("PlayerScreen", "Updating PlayerView player: ${nativePlayer != null}")
                    view.player = nativePlayer
                }
                view.useController = false
                view.subtitleView?.visibility = View.GONE

                val desiredResizeMode = if (targetRect != null) VideoResizeModes.FILL else zoomSettings.mode.media3Mode
                if (view.resizeMode != desiredResizeMode) {
                    view.resizeMode = desiredResizeMode
                }

                val desiredWidth = targetRect?.width?.roundToInt()?.coerceAtLeast(1) ?: ViewGroup.LayoutParams.MATCH_PARENT
                val desiredHeight = targetRect?.height?.roundToInt()?.coerceAtLeast(1) ?: ViewGroup.LayoutParams.MATCH_PARENT
                val lp = view.layoutParams as? FrameLayout.LayoutParams
                if (lp == null || lp.width != desiredWidth || lp.height != desiredHeight || lp.gravity != Gravity.CENTER) {
                    view.layoutParams = FrameLayout.LayoutParams(desiredWidth, desiredHeight, Gravity.CENTER)
                }
            },
            onRelease = { container ->
                Log.d("PlayerScreen", "Releasing PlayerView")
                val view = container.getChildAt(0) as? PlayerView
                view?.player = null
            },
            modifier = modifier
                .clipToBounds()
                .onSizeChanged { containerSize = it }
                .focusProperties { canFocus = false }
        )
    }
}

@Composable
actual fun PlayerSubtitles(cues: PlayerCues, style: PlayerSubtitleStyle, modifier: Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val outfitTypeface = remember(context) {
        val loaded = androidx.core.content.res.ResourcesCompat.getFont(context, me.xdan.aperture.core.R.font.outfit_variable)
            ?: android.graphics.Typeface.SANS_SERIF
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            android.graphics.Typeface.create(loaded, 500, false)
        } else {
            loaded
        }
    }
    val textColour = when (style.colour) { "yellow" -> android.graphics.Color.YELLOW; "cyan" -> android.graphics.Color.CYAN; else -> android.graphics.Color.WHITE }
    val backgroundColour = android.graphics.Color.argb((style.backgroundOpacity.coerceIn(0f, 0.9f) * 255).toInt(), 12, 12, 14)
    AndroidView(
        factory = { ctx ->
            SubtitleView(ctx).apply {
                setViewType(SubtitleView.VIEW_TYPE_CANVAS)
                setApplyEmbeddedStyles(false)
                setApplyEmbeddedFontSizes(false)
            }
        },
        update = { view ->
            view.setCues(cues.cues)
            view.setFractionalTextSize(0.0533f * style.textScale)
            view.setStyle(
                CaptionStyleCompat(
                    textColour,
                    backgroundColour,
                    android.graphics.Color.TRANSPARENT,
                    CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                    android.graphics.Color.BLACK,
                    outfitTypeface
                )
            )
        },
        modifier = modifier
    )
}
