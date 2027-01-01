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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureTheme
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * slider with Material 3 Expressive aesthetics: uses mobile-style Material 3 [Slider] on
 * pointer/desktop builds and the wavy D-pad-first slider on TV with preview-key handling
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
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentFocused by rememberUpdatedState(isFocused)

    val stepSize = if (steps > 0) {
        (valueRange.endInclusive - valueRange.start) / (steps + 1)
    } else {
        (valueRange.endInclusive - valueRange.start) / 20f
    }

    val dpadKeyModifier = Modifier.onPreviewKeyEvent { event ->
        if (!currentFocused || !currentEnabled) return@onPreviewKeyEvent false
        if (event.type == KeyEventType.KeyDown) {
            when (event.key) {
                Key.DirectionLeft -> {
                    currentOnValueChange((currentValue - stepSize).coerceIn(valueRange))
                    true
                }
                Key.DirectionRight -> {
                    currentOnValueChange((currentValue + stepSize).coerceIn(valueRange))
                    true
                }
                else -> false
            }
        } else false
    }

    if (usesMouse) {
        Slider(
            value = value.coerceIn(valueRange),
            onValueChange = onValueChange,
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = ApertureTheme.colorScheme.primary,
                activeTrackColor = ApertureTheme.colorScheme.primary,
                inactiveTrackColor = ApertureTheme.colorScheme.surfaceContainerHighest,
                disabledThumbColor = ApertureTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                disabledActiveTrackColor = ApertureTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            ),
            modifier = modifier
                .fillMaxWidth()
                .pointerHoverIcon(PointerIcon.Hand)
                .then(dpadKeyModifier)
        )
        return
    }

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
            .then(dpadKeyModifier)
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
