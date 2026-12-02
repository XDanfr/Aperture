package me.xdan.aperture.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Glow
import me.xdan.aperture.ui.theme.ApertureTheme

private const val FocusGlowAlpha = 0.46f
private val FocusGlowElevation = 18.dp

@Composable
fun rememberFocusGlow(isFocused: Boolean): Glow {
    val progress by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (isFocused) {
            ApertureTheme.motion.focusGlowEnter()
        } else {
            ApertureTheme.motion.focusGlowExit()
        },
        label = "focusGlowProgress"
    )

    return Glow(
        elevationColor = ApertureTheme.colorScheme.primary.copy(
            alpha = FocusGlowAlpha * progress
        ),
        elevation = FocusGlowElevation * progress
    )
}

@Composable
internal fun Modifier.focusGlow(
    isFocused: Boolean,
    shape: Shape = ApertureTheme.shapes.poster
): Modifier {
    val progress = animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (isFocused) {
            ApertureTheme.motion.focusGlowEnter()
        } else {
            ApertureTheme.motion.focusGlowExit()
        },
        label = "focusGlowProgress"
    )
    val primaryColor = ApertureTheme.colorScheme.primary
    val elevationPx = with(LocalDensity.current) { FocusGlowElevation.toPx() }

    return graphicsLayer {
        val p = progress.value
        clip = false
        if (p <= 0.01f) {
            shadowElevation = 0f
        } else {
            shadowElevation = elevationPx * p
            this.shape = shape
            val glowColor = primaryColor.copy(alpha = FocusGlowAlpha * p)
            ambientShadowColor = glowColor
            spotShadowColor = glowColor
        }
    }
}
