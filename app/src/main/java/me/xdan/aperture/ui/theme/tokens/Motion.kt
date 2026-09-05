package me.xdan.aperture.ui.theme.tokens

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * semantic motion tokens for Aperture
 *
 * motion in Aperture is physics-based (Springs) for focus interactions
 * and precise (Tweens) for playback controls
 */
data class ApertureMotion(
    /**
     * fluid spring for scaling components on focus
     * low stiffness and medium damping provide a natural "pop"
     */
    val focus: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    ),

    /**
     * responsive spring for large hero content transitions
     */
    val hero: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    ),

    /**
     * standard tween for playback overlay visibility
     */
    val playbackOverlay: AnimationSpec<Float> = tween(durationMillis = 300),

    /**
     * precise tween for seek bars and progress indicators
     */
    val playbackProgress: AnimationSpec<Float> = tween(durationMillis = 150),

    /**
     * expressive enter transition for new screens or dialogs
     */
    val enter: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    ),

    /**
     * smooth exit transition for dismissing content :p
     */
    val exit: AnimationSpec<Float> = tween(durationMillis = 200)
)
