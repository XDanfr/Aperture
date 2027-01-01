package me.xdan.aperture.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureTheme

@Composable
private fun rememberSkeletonAlpha(): Float {
    val pulse = rememberInfiniteTransition(label = "apertureSkeletonPulse")
    val alpha by pulse.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "apertureSkeletonAlpha",
    )
    return alpha
}

/**
 * Shared Spotlight hero loading skeleton with a centered M3 Expressive [ContainedLoadingIndicator].
 * Used by both [HomeDiscoverySkeleton] and [FeaturedSpotlightCarousel] so launch transitions
 * never swap between divergent hero layouts or jump the indicator position
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SpotlightHeroSkeleton(
    isCard: Boolean,
    modifier: Modifier = Modifier,
    fillContainer: Boolean = false,
    showIndicator: Boolean = true,
) {
    val shimmerAlpha = rememberSkeletonAlpha()
    val baseColor = if (isCard) {
        ApertureTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.background
    }
    val barColor = ApertureTheme.colorScheme.onSurface.copy(alpha = shimmerAlpha)
    val horizontalPad = if (usesMouse) 24.dp else 48.dp

    val containerModifier = if (fillContainer) {
        modifier
            .fillMaxSize()
            .background(baseColor)
    } else {
        modifier
            .fillMaxWidth()
            .then(
                if (isCard) {
                    Modifier.padding(
                        start = horizontalPad,
                        end = horizontalPad,
                        top = if (usesMouse) 10.dp else 20.dp,
                    )
                } else Modifier
            )
            .height(if (isCard) 340.dp else 400.dp)
            .clip(RoundedCornerShape(if (isCard) (if (usesMouse) 24.dp else 16.dp) else 0.dp))
            .background(baseColor)
    }

    Box(modifier = containerModifier) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = if (isCard) 32.dp else if (usesMouse) 36.dp else 48.dp,
                    bottom = if (isCard) 28.dp else 32.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.width(140.dp).height(12.dp).clip(CircleShape).background(barColor))
            Box(Modifier.width(280.dp).height(44.dp).clip(RoundedCornerShape(14.dp)).background(barColor))
            Box(Modifier.width(320.dp).height(14.dp).clip(CircleShape).background(barColor.copy(alpha = shimmerAlpha * 0.75f)))
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .width(148.dp)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(ApertureTheme.colorScheme.primary.copy(alpha = shimmerAlpha + 0.08f))
            )
        }

        if (showIndicator) {
            ContainedLoadingIndicator(
                containerColor = ApertureTheme.colorScheme.primaryContainer,
                indicatorColor = ApertureTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(56.dp),
            )
        }
    }
}

/**
 * unified Home / Discovery Hub loading skeleton: mirrors the Spotlight hero + shelf rows
 * with a single centered M3 Expressive [ContainedLoadingIndicator] inside the hero box,
 * eliminating the double spinner -> skeleton jump on launch
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeDiscoverySkeleton(
    isCard: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val shimmerAlpha = rememberSkeletonAlpha()
    val barColor = ApertureTheme.colorScheme.onSurface.copy(alpha = shimmerAlpha)
    val horizontalPad = if (usesMouse) 24.dp else 48.dp

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        SpotlightHeroSkeleton(
            isCard = isCard,
            fillContainer = false,
            showIndicator = true,
        )

        // placeholder shelf row
        Column(
            modifier = Modifier.padding(horizontal = horizontalPad),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(barColor))
                Box(Modifier.width(180.dp).height(20.dp).clip(CircleShape).background(barColor))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                repeat(if (usesMouse) 7 else 6) {
                    Box(
                        Modifier
                            .width(150.dp)
                            .height(225.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(barColor)
                    )
                }
            }
        }
    }
}

/**
 * Poster grid skeleton with a centered M3 Expressive [ContainedLoadingIndicator] for
 * library, collection, and A–Z subpages :p
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PosterGridSkeleton(
    columns: Int = if (usesMouse) 6 else 5,
    rows: Int = 2,
    modifier: Modifier = Modifier,
) {
    val shimmerAlpha = rememberSkeletonAlpha()
    val cardColor = ApertureTheme.colorScheme.onSurface.copy(alpha = shimmerAlpha)

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            repeat(rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    repeat(columns) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(cardColor)
                        )
                    }
                }
            }
        }

        ContainedLoadingIndicator(
            containerColor = ApertureTheme.colorScheme.primaryContainer,
            indicatorColor = ApertureTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
                .align(Alignment.Center)
                .size(56.dp),
        )
    }
}
