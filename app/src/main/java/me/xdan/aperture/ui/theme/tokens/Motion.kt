package me.xdan.aperture.ui.theme.tokens

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * semantic motion tokens for Aperture
 *
 * motion in Aperture is physics-based (Springs) for focus interactions
 * and precise (Tweens) for playback controls :p
 */
class ApertureMotion(
    private val focusStiffness: Float = 400f,
    private val focusDamping: Float = 0.75f,
    private val heroStiffness: Float = Spring.StiffnessLow,
    private val heroDamping: Float = Spring.DampingRatioNoBouncy,
    private val enterStiffness: Float = Spring.StiffnessMedium,
    private val enterDamping: Float = Spring.DampingRatioNoBouncy,
    private val playbackOverlayDuration: Int = 300,
    private val playbackProgressDuration: Int = 150,
    private val exitDuration: Int = 200,
    val expressiveLoadingCycleDuration: Int = 5000,
    val expressiveLoadingRotationDuration: Int = 2500,
    val expressiveLoadingMorphRotation: Float = 180f
) {
    /**
     * fluid spring for scaling components on focus
     */
    fun <T> focus(): AnimationSpec<T> = spring(
        dampingRatio = focusDamping,
        stiffness = focusStiffness
    )

    /**
     * responsive spring for large hero content transitions
     */
    fun <T> hero(): AnimationSpec<T> = spring(
        dampingRatio = heroDamping,
        stiffness = heroStiffness
    )

    /**
     * standard tween for playback overlay visibility
     */
    fun <T> playbackOverlay(): AnimationSpec<T> = tween(durationMillis = playbackOverlayDuration)

    /**
     * precise tween for seek bars and progress indicators
     */
    fun <T> playbackProgress(): AnimationSpec<T> = tween(durationMillis = playbackProgressDuration)

    /**
     * expressive enter transition for new screens or dialogs
     */
    fun <T> enter(): AnimationSpec<T> = spring(
        dampingRatio = enterDamping,
        stiffness = enterStiffness
    )

    /**
     * smooth exit transition for dismissing content
     */
    fun <T> exit(): AnimationSpec<T> = tween(durationMillis = exitDuration)
}
