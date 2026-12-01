package me.xdan.aperture.ui.component.expressive

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import me.xdan.aperture.ui.theme.ApertureTheme
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A TV-centric slider component with Material 3 Expressive aesthetics
 *
 * Uses [WavyProgressIndicatorDefaults] geometry and `drawWithCache` so the wavy active track
 * animates smoothly without per-frame Path reallocations
 */
@Composable
fun ExpressiveSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    isFocused: Boolean = false
) {
    val rawProgress = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "sliderProgress"
    )

    val animatedScale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1.0f,
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "sliderScale"
    )

    val animatedAmplitude by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = ApertureTheme.motion.brandFastEffects(),
        label = "wavyAmplitude"
    )

    val trackColor = ApertureTheme.colorScheme.surfaceContainerHighest
    val activeTrackColor = if (enabled) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val thumbBorderColor = ApertureTheme.colorScheme.onPrimary

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .onKeyEvent { event ->
                if (!isFocused || !enabled) return@onKeyEvent false
                if (event.type == KeyEventType.KeyDown) {
                    val stepSize = if (steps > 0) {
                        (valueRange.endInclusive - valueRange.start) / (steps + 1)
                    } else {
                        (valueRange.endInclusive - valueRange.start) / 20f
                    }
                    when (event.key) {
                        Key.DirectionLeft -> {
                            onValueChange((value - stepSize).coerceIn(valueRange))
                            true
                        }
                        Key.DirectionRight -> {
                            onValueChange((value + stepSize).coerceIn(valueRange))
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusable(enabled)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val thumbSize = 24.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val activePath = Path()
                    val strokePx = 6.dp.toPx()
                    val wavelengthPx = WavyProgressIndicatorDefaults.LinearDeterminateWavelength.toPx()
                    val maxAmpPx = 3.2.dp.toPx()
                    val gapPx = WavyProgressIndicatorDefaults.LinearIndicatorTrackGapSize.toPx()
                    onDrawBehind {
                        val centerY = size.height / 2f
                        val activeEnd = (size.width * animatedProgress).coerceIn(0f, size.width)
                        val trackStart = (activeEnd + gapPx).coerceAtMost(size.width)
                        if (trackStart < size.width) {
                            drawLine(
                                color = trackColor,
                                start = Offset(trackStart, centerY),
                                end = Offset(size.width, centerY),
                                strokeWidth = strokePx,
                                cap = StrokeCap.Round,
                            )
                        }
                        if (activeEnd > 0f) {
                            activePath.reset()
                            val amp = maxAmpPx * animatedAmplitude
                            if (amp < 0.05f) {
                                activePath.moveTo(0f, centerY)
                                activePath.lineTo(activeEnd, centerY)
                            } else {
                                val step = 4f
                                var x = 0f
                                activePath.moveTo(0f, centerY)
                                while (x < activeEnd) {
                                    val y = centerY + amp * sin((x / wavelengthPx) * 2.0 * PI).toFloat()
                                    activePath.lineTo(x, y)
                                    x += step
                                }
                                activePath.lineTo(
                                    activeEnd,
                                    centerY + amp * sin((activeEnd / wavelengthPx) * 2.0 * PI).toFloat(),
                                )
                            }
                            drawPath(
                                path = activePath,
                                color = activeTrackColor,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }
                    }
                }
        )

        Box(
            modifier = Modifier
                .offset {
                    val xPos = (animatedProgress * (widthPx - thumbSize.toPx())).coerceAtLeast(0f)
                    IntOffset(xPos.roundToInt(), 0)
                }
                .size(thumbSize)
                .clip(CircleShape)
                .background(activeTrackColor)
                .then(
                    if (isFocused) {
                        Modifier.border(2.dp, thumbBorderColor, CircleShape)
                    } else {
                        Modifier
                    }
                )
        )
    }
}
