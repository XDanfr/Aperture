@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package me.xdan.aperture.ui.screen.player

import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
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
                UnboundedZoomFrameLayout(context).apply {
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

/**
 * lets child PlayerView grow past viewport dimensions and center with negative offsets
 * so Manual and Original zoom modes can scale beyond fitting to screen
 */
private class UnboundedZoomFrameLayout(context: android.content.Context) : FrameLayout(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val parentW = MeasureSpec.getSize(widthMeasureSpec)
        val parentH = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(parentW, parentH)
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == View.GONE) continue
            val lp = child.layoutParams
            if (lp != null && lp.width > 0 && lp.height > 0) {
                child.measure(
                    MeasureSpec.makeMeasureSpec(lp.width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(lp.height, MeasureSpec.EXACTLY)
                )
            } else {
                measureChildWithMargins(child, widthMeasureSpec, 0, heightMeasureSpec, 0)
            }
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val parentW = right - left
        val parentH = bottom - top
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == View.GONE) continue
            val childW = child.measuredWidth
            val childH = child.measuredHeight
            val childLeft = (parentW - childW) / 2
            val childTop = (parentH - childH) / 2
            child.layout(childLeft, childTop, childLeft + childW, childTop + childH)
        }
    }
}

@Composable
actual fun PlayerSubtitles(cues: PlayerCues, style: PlayerSubtitleStyle, modifier: Modifier) {
    val bitmapCues = remember(cues) { cues.cues.filter { it.bitmap != null } }
    val subtitleText = remember(cues) {
        cues.cues.filter { it.bitmap == null && !it.text.isNullOrBlank() }
            .joinToString("\n") { it.text.toString().trim() }
    }
    if (bitmapCues.isEmpty() && subtitleText.isEmpty()) return

    val textColour = when (style.colour) {
        "yellow" -> Color.Yellow
        "cyan" -> Color.Cyan
        else -> Color.White
    }
    val bgAlpha = style.backgroundOpacity.coerceIn(0f, 0.9f)
    val backgroundColour = Color(12, 12, 14, alpha = (bgAlpha * 255).toInt())

    BoxWithConstraints(modifier) {
        if (bitmapCues.isNotEmpty()) {
            AndroidView(
                factory = { ctx ->
                    SubtitleView(ctx).apply {
                        setViewType(SubtitleView.VIEW_TYPE_CANVAS)
                        setApplyEmbeddedStyles(false)
                        setApplyEmbeddedFontSizes(false)
                    }
                },
                update = { view ->
                    view.setCues(bitmapCues)
                    view.setFractionalTextSize(0.0533f * style.textScale)
                },
                modifier = Modifier.matchParentSize()
            )
        }
        if (subtitleText.isNotEmpty()) {
            val density = LocalDensity.current
            val fontSize = with(density) { (maxHeight.toPx() * 0.0533f * style.textScale).toSp() }
            BasicText(
                text = subtitleText,
                style = TextStyle(
                    color = textColour,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.25f,
                    fontFamily = ApertureBrandFontFamily,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    shadow = Shadow(Color.Black, offset = Offset(2f, 2f), blurRadius = 4f)
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = maxHeight * 0.08f)
                    .then(
                        if (bgAlpha > 0f) {
                            Modifier
                                .background(backgroundColour, RoundedCornerShape(6.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        } else {
                            Modifier
                        }
                    )
            )
        }
    }
}
