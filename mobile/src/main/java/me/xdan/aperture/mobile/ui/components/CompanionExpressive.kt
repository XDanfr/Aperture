package me.xdan.aperture.mobile.ui.components

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import me.xdan.aperture.mobile.data.NavTabIds
import me.xdan.aperture.mobile.ui.CompanionFeedback
import me.xdan.aperture.mobile.ui.theme.CompanionMotion
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily

/**
 * M3 Expressive emphasized type helpers set in Aperture's Outfit variable font
 * baseline and emphasized styles work together: use emphasized for hero titles,
 * primary actions, selected pills, and section headers
 */
object CompanionEmphasizedType {
    val displayEmphasized: TextStyle
        @Composable get() = MaterialTheme.typography.displaySmall.copy(
            fontFamily = ApertureBrandFontFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        )

    val headlineEmphasized: TextStyle
        @Composable get() = MaterialTheme.typography.headlineMedium.copy(
            fontFamily = ApertureBrandFontFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
        )

    val headlineSmallEmphasized: TextStyle
        @Composable get() = MaterialTheme.typography.headlineSmall.copy(
            fontFamily = ApertureBrandFontFamily,
            fontWeight = FontWeight.Bold,
        )

    val titleEmphasized: TextStyle
        @Composable get() = MaterialTheme.typography.titleLarge.copy(
            fontFamily = ApertureBrandFontFamily,
            fontWeight = FontWeight.Bold,
        )

    val titleMediumEmphasized: TextStyle
        @Composable get() = MaterialTheme.typography.titleMedium.copy(
            fontFamily = ApertureBrandFontFamily,
            fontWeight = FontWeight.SemiBold,
        )

    val labelEmphasized: TextStyle
        @Composable get() = MaterialTheme.typography.labelLarge.copy(
            fontFamily = ApertureBrandFontFamily,
            fontWeight = FontWeight.SemiBold,
        )
}

/** whether system animations are enabled (animator duration scale > 0) */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        !Build.FINGERPRINT.equals("robolectric", ignoreCase = true) &&
            runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                ) > 0f
            }.getOrDefault(true)
    }
}

/** deterministic curated Material 3 Expressive polygon for categories, settings rows, and emblems */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun companionExpressivePolygon(seed: String): RoundedPolygon {
    val curated = listOf(
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Sunny,
        MaterialShapes.SoftBurst,
        MaterialShapes.Flower,
        MaterialShapes.Gem,
        MaterialShapes.Arch,
        MaterialShapes.Puffy,
        MaterialShapes.Pentagon,
        MaterialShapes.Clover8Leaf,
        MaterialShapes.Cookie12Sided,
    )
    val hash = Math.floorMod(seed.lowercase().hashCode(), curated.size)
    return curated[hash]
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun categoryExpressiveShape(id: String): Shape = companionExpressivePolygon(id).toShape()

/** Expressive bloom silhouette behind the active tab icon inside [FloatingNavBar] */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun navTabBloomShape(tabId: String): Shape = when (tabId) {
    NavTabIds.HOME -> MaterialShapes.Sunny.toShape()
    NavTabIds.LIBRARY -> MaterialShapes.Cookie7Sided.toShape()
    NavTabIds.DISCOVER -> MaterialShapes.SoftBurst.toShape()
    NavTabIds.MY_LIST -> MaterialShapes.Clover4Leaf.toShape()
    NavTabIds.SETTINGS -> MaterialShapes.Cookie6Sided.toShape()
    else -> companionExpressivePolygon(tabId).toShape()
}

/** Sculpted badge using any M3 Expressive [MaterialShapes] polygon with optional gentle ambient sway. */
@Composable
fun ExpressiveShapeMedallion(
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier,
    spinSlowly: Boolean = false,
    ambientSway: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val animationsOn = rememberAnimationsEnabled()
    val rotation = if (animationsOn && (spinSlowly || ambientSway)) {
        val transition = rememberInfiniteTransition(label = "medallionMotion")
        val value by if (spinSlowly) {
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(26_000, easing = LinearEasing)),
                label = "medallionSpin",
            )
        } else {
            transition.animateFloat(
                initialValue = -7f,
                targetValue = 7f,
                animationSpec = infiniteRepeatable(
                    tween(11_000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "medallionSway",
            )
        }
        value
    } else 0f

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { rotationZ = rotation }
                .clip(shape)
                .background(containerColor),
        )
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box(contentAlignment = Alignment.Center, content = content)
        }
    }
}

/** large subtle rotated silhouette tucked behind card corners without reducing text contrast */
@Composable
fun ExpressiveWatermarkShape(
    shape: Shape,
    tint: Color,
    size: Dp = 112.dp,
    rotationDegrees: Float = 14f,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(size)
            .graphicsLayer { rotationZ = rotationDegrees }
            .clip(shape)
            .background(tint),
    )
}

/**
 * native Compose 1.13 progressive vertical blur fading toward the bottom edge behind floating
 * chrome (bottom nav bar, mini player). Silently no-ops on API < 33 or Robolectric.
 */
@Composable
fun Modifier.companionBottomProgressiveBlur(
    enabled: Boolean = true,
    blurHeight: Dp = 132.dp,
    maxRadius: Dp = 18.dp,
): Modifier {
    val active = enabled &&
        Build.VERSION.SDK_INT >= 33 &&
        !Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    if (!active) return this
    return this.blur {
        val h = size.height
        if (h > blurHeight && h > 0.dp) {
            val startFrac = ((h - blurHeight) / h).coerceIn(0f, 1f)
            val midFrac = ((h - blurHeight * 0.52f) / h).coerceIn(0f, 1f)
            blurRadiusSpec = BlurRadiusSpec.verticalGradient(
                stops = listOf(
                    BlurStop(0f, 0.dp),
                    BlurStop(startFrac, 0.dp),
                    BlurStop(midFrac, maxRadius * 0.35f),
                    BlurStop(1f, maxRadius),
                ),
            )
        }
    }
}

/** native Compose 1.13 progressive vertical blur fading toward the top edge behind floating top chrome. */
@Composable
fun Modifier.companionTopProgressiveBlur(
    enabled: Boolean = true,
    blurHeight: Dp = 64.dp,
    maxRadius: Dp = 12.dp,
): Modifier {
    val active = enabled &&
        Build.VERSION.SDK_INT >= 33 &&
        !Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    if (!active) return this
    return this.blur {
        val h = size.height
        if (h > blurHeight && h > 0.dp) {
            val midFrac = ((blurHeight * 0.48f) / h).coerceIn(0f, 1f)
            val endFrac = (blurHeight / h).coerceIn(0f, 1f)
            blurRadiusSpec = BlurRadiusSpec.verticalGradient(
                stops = listOf(
                    BlurStop(0f, maxRadius),
                    BlurStop(midFrac, maxRadius * 0.35f),
                    BlurStop(endFrac, 0.dp),
                    BlurStop(1f, 0.dp),
                ),
            )
        }
    }
}

/** Soft translucent bottom gradient scrim paired under [FloatingNavBar] (graceful fallback on API 29–32). */
@Composable
fun BottomChromeScrim(modifier: Modifier = Modifier, height: Dp = 128.dp) {
    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.55f to bg.copy(alpha = 0.42f),
                    1f to bg.copy(alpha = 0.80f),
                ),
            ),
    )
}

/** corner radii helper for grouped bento settings rows and episode lists */
fun bentoGroupShape(
    index: Int,
    count: Int,
    outer: Dp = 24.dp,
    inner: Dp = 6.dp,
): RoundedCornerShape {
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomEnd = bottom,
        bottomStart = bottom,
    )
}

private data class ConnectedCorners(
    val topStart: Dp,
    val topEnd: Dp,
    val bottomEnd: Dp,
    val bottomStart: Dp,
)

private fun connectedSegmentCorners(
    index: Int,
    count: Int,
    selected: Boolean,
    outer: Dp,
    inner: Dp,
): ConnectedCorners {
    if (selected || count <= 1) return ConnectedCorners(outer, outer, outer, outer)
    return when (index) {
        0 -> ConnectedCorners(outer, inner, inner, outer)
        count - 1 -> ConnectedCorners(inner, outer, outer, inner)
        else -> ConnectedCorners(inner, inner, inner, inner)
    }
}

/**
 * true Material 3 Expressive Connected Button Group:
 * 2dp inner gaps, outer 28dp / inner 6dp unselected corners that morph with fast spatial spring
 * physics into a full 28dp pill when selected, with animated colour contrast and haptic ticks
 */
@Composable
fun <T> ExpressiveConnectedGroup(
    options: List<T>,
    selectedOption: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    icon: ((T) -> ImageVector?)? = null,
    outerCorner: Dp = 28.dp,
    innerCorner: Dp = 6.dp,
    minHeight: Dp = 44.dp,
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = option == selectedOption
            val corners = connectedSegmentCorners(
                index = index,
                count = options.size,
                selected = isSelected,
                outer = outerCorner,
                inner = innerCorner,
            )
            val topStart by animateDpAsState(corners.topStart, CompanionMotion.brandFastSpatial(), label = "segTS")
            val topEnd by animateDpAsState(corners.topEnd, CompanionMotion.brandFastSpatial(), label = "segTE")
            val bottomEnd by animateDpAsState(corners.bottomEnd, CompanionMotion.brandFastSpatial(), label = "segBE")
            val bottomStart by animateDpAsState(corners.bottomStart, CompanionMotion.brandFastSpatial(), label = "segBS")
            val bg by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                CompanionMotion.brandFastEffects(),
                label = "segBg",
            )
            val fg by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                CompanionMotion.brandFastEffects(),
                label = "segFg",
            )
            val interaction = remember { MutableInteractionSource() }
            Surface(
                onClick = {
                    if (!isSelected) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(option)
                    }
                },
                shape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart),
                color = bg,
                contentColor = fg,
                interactionSource = interaction,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = minHeight)
                    .pressScale(interaction, pressedScale = 0.96f)
                    .semantics {
                        selected = isSelected
                        role = Role.RadioButton
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val vec = icon?.invoke(option)
                    if (vec != null) {
                        Icon(vec, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = label(option),
                        style = if (isSelected) {
                            CompanionEmphasizedType.labelEmphasized
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * floating M3 Expressive pill snackbar matching Tempo's FeedbackHost
 * positioned above the floating nav bar (and mini player when visible)
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CompanionFeedbackHost(
    feedback: CompanionFeedback?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = feedback != null,
        enter = slideInVertically(CompanionMotion.brandFastSpatial()) { it / 2 } + fadeIn(CompanionMotion.brandFastEffects()),
        exit = slideOutVertically(tween(150)) { it / 2 } + fadeOut(tween(120)),
        modifier = modifier,
    ) {
        val current = feedback ?: return@AnimatedVisibility
        val isError = current.isError
        val container = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        }
        val content = if (isError) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }
        val medallionBg = if (isError) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }
        val medallionFg = if (isError) {
            MaterialTheme.colorScheme.onError
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        }
        Surface(
            shape = CircleShape,
            color = container,
            contentColor = content,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ExpressiveShapeMedallion(
                    shape = if (isError) MaterialShapes.SoftBurst.toShape() else MaterialShapes.Cookie6Sided.toShape(),
                    containerColor = medallionBg,
                    contentColor = medallionFg,
                    size = 30.dp,
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = current.message,
                    style = CompanionEmphasizedType.labelEmphasized,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (current.actionLabel != null && current.onAction != null) {
                    Surface(
                        onClick = {
                            current.onAction.invoke()
                            onDismiss()
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(
                            text = current.actionLabel,
                            style = CompanionEmphasizedType.labelEmphasized,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = content.copy(alpha = 0.72f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
