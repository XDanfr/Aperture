package me.xdan.aperture.ui.screen.ambient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@Composable
internal expect fun rememberAmbientGlassBlurEnabled(): Boolean

@Stable
internal class AmbientGlassBackdropState(
    val layer: GraphicsLayer?,
    val enabled: Boolean
) {
    var origin by mutableStateOf(Offset.Zero)
}

internal val LocalAmbientGlassBackdrop = staticCompositionLocalOf<AmbientGlassBackdropState?> { null }

@Composable
internal fun rememberAmbientGlassBackdrop(): AmbientGlassBackdropState {
    val enabled = rememberAmbientGlassBlurEnabled()
    val layer = if (enabled) rememberGraphicsLayer() else null
    return remember(layer, enabled) { AmbientGlassBackdropState(layer = layer, enabled = enabled) }
}

/** record artwork only when backdrop blur is enabled on this device */
@Composable
internal fun AmbientGlassBackdrop(
    state: AmbientGlassBackdropState,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val layer = state.layer
    if (!state.enabled || layer == null) {
        Box(modifier = modifier, content = content)
        return
    }
    Box(
        modifier = modifier
            .onGloballyPositioned { state.origin = it.positionInRoot() }
            .drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            },
        content = content
    )
}

/** frost only the small card region; falls back to translucent fill when blur is disabled */
@Composable
internal fun AmbientGlassSurface(
    accent: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val backdrop = LocalAmbientGlassBackdrop.current
    val backdropLayer = backdrop?.layer
    val canTryBlur = backdrop != null && backdrop.enabled && backdropLayer != null
    val radius = with(LocalDensity.current) { 32.dp.toPx() }
    val blur = remember(canTryBlur, radius) {
        if (canTryBlur) BlurEffect(radius, radius, TileMode.Clamp) else null
    }
    val canBlur = canTryBlur && blur != null && blur.isSupported()
    var origin by remember { mutableStateOf(Offset.Zero) }
    val base = Color(0xFF111014)
    val tint = lerp(base, accent, 0.06f).copy(alpha = if (canBlur) 0.68f else 0.88f)
    Box(modifier = modifier.clip(shape)) {
        if (canBlur && backdropLayer != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .onGloballyPositioned { origin = it.positionInRoot() }
                    .graphicsLayer { renderEffect = blur }
                    .drawBehind {
                        val offset = backdrop.origin - origin
                        translate(offset.x, offset.y) { drawLayer(backdropLayer) }
                    }
            )
        }
        Box(Modifier.matchParentSize().background(tint))
        content()
    }
}
