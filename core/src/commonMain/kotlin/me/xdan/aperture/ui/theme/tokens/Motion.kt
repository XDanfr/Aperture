package me.xdan.aperture.ui.theme.tokens

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Immutable

/**
 * User-selectable Material 3 Expressive motion personality
 *
 * [EXPRESSIVE] uses lively M3 Expressive springs with gentle spatial overshoot
 * [CALM] uses M3 Standard critically damped springs without bounce
 */
enum class MotionFeel(val id: String, val label: String, val description: String) {
    EXPRESSIVE(
        id = "expressive",
        label = "Expressive",
        description = "Lively Material 3 springs with responsive focus bounce"
    ),
    CALM(
        id = "calm",
        label = "Calm",
        description = "Steady, critically damped transitions without overshoot"
    );

    companion object {
        fun fromId(id: String?): MotionFeel =
            entries.firstOrNull { it.id == id } ?: EXPRESSIVE
    }
}

/**
 * semantic motion tokens for Aperture :)
 *
 * motion in Aperture uses expressive easing and springs for spatial/focus
 * interactions, while playback and utility transitions stay precise
 * Respects both [feel] (Expressive vs Calm) and system [reducedMotion]
 */
@Immutable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class ApertureMotion(
    val feel: MotionFeel = MotionFeel.EXPRESSIVE,
    val reducedMotion: Boolean = false,
    private val focusStiffness: Float = if (feel == MotionFeel.EXPRESSIVE) 400f else 520f,
    private val focusDamping: Float = if (feel == MotionFeel.EXPRESSIVE) 0.75f else Spring.DampingRatioNoBouncy,
    private val heroStiffness: Float = if (feel == MotionFeel.EXPRESSIVE) Spring.StiffnessLow else Spring.StiffnessMediumLow,
    private val heroDamping: Float = Spring.DampingRatioNoBouncy,
    private val enterStiffness: Float = if (feel == MotionFeel.EXPRESSIVE) Spring.StiffnessMedium else Spring.StiffnessMediumLow,
    private val enterDamping: Float = Spring.DampingRatioNoBouncy,
    private val playbackOverlayDuration: Int = 300,
    private val playbackProgressDuration: Int = 150,
    private val exitDuration: Int = 200,
    private val focusGlowEnterDuration: Int = 220,
    private val focusGlowExitDuration: Int = 160,
    val expressiveLoadingCycleDuration: Int = 5000,
    val expressiveLoadingRotationDuration: Int = 2500,
    val expressiveLoadingMorphRotation: Float = 180f
) {
    private val brandScheme: MotionScheme = when (feel) {
        MotionFeel.EXPRESSIVE -> MotionScheme.expressive()
        MotionFeel.CALM -> MotionScheme.standard()
    }

    /** The active Material 3 [MotionScheme] matching [feel] */
    val materialMotionScheme: MotionScheme get() = brandScheme

    /** official M3 spatial tokens: rotation, geometry and size (or snap when reduced motion) */
    fun <T> brandSpatial(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else brandScheme.defaultSpatialSpec()

    fun <T> brandFastSpatial(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else brandScheme.fastSpatialSpec()

    fun <T> brandSlowSpatial(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else brandScheme.slowSpatialSpec()

    /** official effects tokens settle opacity and color without spatial bounce */
    fun <T> brandEffects(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else brandScheme.defaultEffectsSpec()

    fun <T> brandFastEffects(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else brandScheme.fastEffectsSpec()

    /**
     * M3E critically damped effects spring for theme & surface color cross-fades
     * (`dampingRatio = 1f, stiffness = 1600f`), or instant [snap] under reduced motion
     */
    fun <T> colorEffects(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(dampingRatio = 1f, stiffness = 1600f)

    /** emphasized M3 easing: quick movement followed by a confident settle */
    val emphasized: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** accelerating easing for elements leaving an interaction state */
    val emphasizedAccelerate: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    /** fluid spring for scaling components on focus */
    fun <T> focus(): AnimationSpec<T> =
        if (reducedMotion) snap() else spring(dampingRatio = focusDamping, stiffness = focusStiffness)

    /** responsive spring for large hero content transitions */
    fun <T> hero(): AnimationSpec<T> =
        if (reducedMotion) snap() else spring(dampingRatio = heroDamping, stiffness = heroStiffness)

    /** standard tween for playback overlay visibility */
    fun <T> playbackOverlay(): AnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = playbackOverlayDuration)

    /** precise tween for seek bars and progress indicators */
    fun <T> playbackProgress(): AnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = playbackProgressDuration)

    /** expressive enter transition for new screens or dialogs */
    fun <T> enter(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(dampingRatio = enterDamping, stiffness = enterStiffness)

    /** smooth exit transition for dismissing content */
    fun <T> exit(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = exitDuration, easing = emphasizedAccelerate)

    /** quick, emphasized focus-glow entrance */
    fun <T> focusGlowEnter(): AnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = focusGlowEnterDuration, easing = emphasized)

    /** slightly quicker focus-glow exit, with deliberate acceleration away */
    fun <T> focusGlowExit(): AnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = focusGlowExitDuration, easing = emphasizedAccelerate)
}
