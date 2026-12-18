package me.xdan.aperture.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import me.xdan.aperture.ui.theme.ApertureTheme

/** default dwell time per spotlight slide before advancing automatically */
const val SPOTLIGHT_AUTO_ADVANCE_MS = 7_500

/** smooth M3 Expressive ease curve for the corner pill progress fill */
private val SpotlightFillEasing = CubicBezierEasing(0.28f, 0.05f, 0.20f, 1.0f)

/**
 * drives automatic spotlight slide advancement and returns a 0..1 progress value for the active
 * indicator pill. Pauses cleanly whenever [paused] is true (e.g., while a details modal/dialog
 * is open or while browsing is paused) and resumes without losing the current slide
 */
@Composable
fun rememberSpotlightAutoAdvanceProgress(
    itemCount: Int,
    activeIndex: Int,
    paused: Boolean,
    durationMs: Int = SPOTLIGHT_AUTO_ADVANCE_MS,
    onAdvance: () -> Unit,
): Float {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(activeIndex, itemCount) {
        progress.snapTo(0f)
    }

    LaunchedEffect(activeIndex, itemCount, paused, durationMs) {
        if (itemCount <= 1 || paused) return@LaunchedEffect
        val start = progress.value.coerceIn(0f, 1f)
        val remainingMs = ((1f - start) * durationMs).toInt().coerceAtLeast(120)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = remainingMs, easing = SpotlightFillEasing),
        )
        if (!paused && itemCount > 1) {
            onAdvance()
        }
    }

    return progress.value
}

/**
 * Corner spotlight page indicator where the active pill fills expressively with [activeProgress]
 * before advancing to the next slide
 */
@Composable
fun SpotlightProgressDots(
    count: Int,
    activeIndex: Int,
    activeProgress: Float,
    activeColor: Color = ApertureTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.44f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (dotIdx in 0 until count) {
            val active = dotIdx == activeIndex
            val dotWidth = animateDpAsState(
                targetValue = if (active) 30.dp else 7.dp,
                animationSpec = ApertureTheme.motion.brandFastSpatial(),
                label = "spotlightDotW",
            ).value
            if (active) {
                Box(
                    modifier = Modifier
                        .width(dotWidth)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(activeProgress.coerceIn(0.06f, 1f))
                            .clip(CircleShape)
                            .background(activeColor),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .width(dotWidth)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.42f)),
                )
            }
        }
    }
}
