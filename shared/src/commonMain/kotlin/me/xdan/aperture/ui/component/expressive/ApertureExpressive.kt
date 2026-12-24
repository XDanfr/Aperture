package me.xdan.aperture.ui.component.expressive

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import kotlinx.coroutines.launch
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureTheme

/** Shape that smoothly morphs between two normalized [RoundedPolygon]s by [progress] in 0..1 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = morph.toPath(progress.coerceIn(0f, 1f), Path())
        path.transform(Matrix().apply { scale(size.width, size.height) })
        return Outline.Generic(path)
    }
}

@Composable
fun rememberMorph(from: RoundedPolygon, to: RoundedPolygon): Morph =
    remember(from, to) { Morph(from.normalized(), to.normalized()) }

/**
 * deterministic curated Material 3 Expressive polygon seeded by any stable string
 * (destination key, shelf title, setting category)
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun apertureExpressivePolygon(seed: String): RoundedPolygon {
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
fun apertureExpressiveShape(seed: String): Shape = apertureExpressivePolygon(seed).toShape()

/** expressive bloom silhouette for primary navigation destinations */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun navDestinationShape(key: String): Shape = when (key.lowercase()) {
    "home" -> MaterialShapes.Sunny.toShape()
    "movies" -> MaterialShapes.Cookie7Sided.toShape()
    "shows", "tv" -> MaterialShapes.SoftBurst.toShape()
    "mylist", "my list" -> MaterialShapes.Clover4Leaf.toShape()
    "search" -> MaterialShapes.Gem.toShape()
    "settings" -> MaterialShapes.Cookie6Sided.toShape()
    "jellyfin" -> MaterialShapes.Flower.toShape()
    else -> apertureExpressivePolygon(key).toShape()
}

/** Sculpted M3 Expressive medallion using any [MaterialShapes] polygon with optional subtle sway */
@Composable
fun ExpressiveShapeMedallion(
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
    spinSlowly: Boolean = false,
    ambientSway: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val rotation = if (spinSlowly || ambientSway) {
        val transition = rememberInfiniteTransition(label = "apertureMedallion")
        val value by if (spinSlowly) {
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(26_000, easing = LinearEasing)),
                label = "medallionSpin",
            )
        } else {
            transition.animateFloat(
                initialValue = -6f,
                targetValue = 6f,
                animationSpec = infiniteRepeatable(
                    tween(10_500, easing = FastOutSlowInEasing),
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
    size: Dp = 148.dp,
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
 * physics into a full pill when selected, with borderless animated tonal contrast on both
 * desktop mouse and TV D-pad focus
 */
@OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)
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
    minHeight: Dp = 40.dp,
    scrollable: Boolean = false,
) {
    val rowModifier = if (scrollable) {
        modifier.horizontalScroll(rememberScrollState())
    } else {
        modifier
    }
    Row(
        modifier = rowModifier,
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
            val topStart by animateDpAsState(corners.topStart, ApertureTheme.motion.brandFastSpatial(), label = "segTS")
            val topEnd by animateDpAsState(corners.topEnd, ApertureTheme.motion.brandFastSpatial(), label = "segTE")
            val bottomEnd by animateDpAsState(corners.bottomEnd, ApertureTheme.motion.brandFastSpatial(), label = "segBE")
            val bottomStart by animateDpAsState(corners.bottomStart, ApertureTheme.motion.brandFastSpatial(), label = "segBS")
            val interaction = remember { MutableInteractionSource() }
            val hovered by interaction.collectIsHoveredAsState()
            val focused by interaction.collectIsFocusedAsState()
            val active = hovered || focused
            val bg by animateColorAsState(
                when {
                    isSelected && active -> expressiveFocusedPrimary()
                    isSelected -> ApertureTheme.colorScheme.primary
                    focused -> expressiveSelectedContainer()
                    hovered -> ApertureTheme.colorScheme.surfaceContainerHighest
                    else -> ApertureTheme.colorScheme.surfaceContainerHigh
                },
                ApertureTheme.motion.brandFastEffects(),
                label = "segBg",
            )
            val fg by animateColorAsState(
                when {
                    isSelected -> ApertureTheme.colorScheme.onPrimary
                    focused -> expressiveSelectedContent()
                    else -> ApertureTheme.colorScheme.onSurfaceVariant
                },
                ApertureTheme.motion.brandFastEffects(),
                label = "segFg",
            )
            val shape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)
            androidx.tv.material3.Surface(
                onClick = { if (!isSelected) onSelect(option) },
                shape = androidx.tv.material3.ClickableSurfaceDefaults.shape(shape),
                colors = androidx.tv.material3.ClickableSurfaceDefaults.colors(
                    containerColor = bg,
                    contentColor = fg,
                    focusedContainerColor = if (isSelected) expressiveFocusedPrimary() else expressiveSelectedContainer(),
                    focusedContentColor = if (isSelected) ApertureTheme.colorScheme.onPrimary else expressiveSelectedContent(),
                    pressedContainerColor = ApertureTheme.colorScheme.primary,
                    pressedContentColor = ApertureTheme.colorScheme.onPrimary,
                ),
                scale = androidx.tv.material3.ClickableSurfaceDefaults.scale(
                    focusedScale = 1.0f,
                    pressedScale = 0.96f,
                ),
                border = androidx.tv.material3.ClickableSurfaceDefaults.border(
                    border = androidx.tv.material3.Border.None,
                    focusedBorder = androidx.tv.material3.Border.None,
                    pressedBorder = androidx.tv.material3.Border.None,
                ),
                interactionSource = interaction,
                modifier = Modifier
                    .then(if (usesMouse) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
                    .semantics {
                        selected = isSelected
                        role = Role.RadioButton
                    },
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = minHeight)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val vec = icon?.invoke(option)
                    if (vec != null) {
                        androidx.tv.material3.Icon(vec, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    androidx.tv.material3.Text(
                        text = label(option),
                        style = ApertureTheme.typography.mediaTitle.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * tactile M3 Expressive empty-state card with sculpted medallion, clipped watermark,
 * emphasized title, and optional primary action slot
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    seed: String = title,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(32.dp)
    val watermarkShape = apertureExpressiveShape(seed)
    Box(
        modifier = modifier
            .widthIn(max = 460.dp)
            .clip(shape)
            .background(ApertureTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.25f), shape)
    ) {
        ExpressiveWatermarkShape(
            shape = watermarkShape,
            tint = ApertureTheme.colorScheme.primary.copy(alpha = 0.08f),
            size = 180.dp,
            rotationDegrees = 18f,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 0.dp)
                .graphicsLayer { translationX = 44f; translationY = -44f }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ExpressiveShapeMedallion(
                shape = watermarkShape,
                containerColor = ApertureTheme.colorScheme.primaryContainer,
                contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                size = 64.dp,
                ambientSway = true,
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = ApertureTheme.typography.sectionTitle.copy(fontWeight = FontWeight.Bold),
                color = ApertureTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = ApertureTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (action != null) {
                Spacer(Modifier.height(6.dp))
                action()
            }
        }
    }
}

/**
 * horizontal shelf wrapper that preserves natural sideways trackpad scrolling while offering
 * subtle hover-only left/right pill scroll buttons for mouse users on desktop
 */
@Composable
fun DesktopAwareShelfRow(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(ApertureTheme.spacing.large),
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: LazyListScope.() -> Unit,
) {
    if (!usesMouse) {
        LazyRow(
            state = state,
            modifier = modifier,
            contentPadding = contentPadding,
            horizontalArrangement = horizontalArrangement,
            verticalAlignment = verticalAlignment,
            content = content,
        )
        return
    }

    val hoverSource = remember { MutableInteractionSource() }
    val rowHovered by hoverSource.collectIsHoveredAsState()
    val scope = rememberCoroutineScope()
    val canScrollBack by remember(state) { derivedStateOf { state.canScrollBackward } }
    val canScrollForward by remember(state) { derivedStateOf { state.canScrollForward } }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .hoverable(hoverSource)
    ) {
        LazyRow(
            state = state,
            modifier = Modifier.fillMaxSize().graphicsLayer { clip = false },
            contentPadding = contentPadding,
            horizontalArrangement = horizontalArrangement,
            verticalAlignment = verticalAlignment,
            content = content,
        )

        AnimatedVisibility(
            visible = rowHovered && canScrollBack,
            enter = fadeIn(ApertureTheme.motion.brandFastEffects()),
            exit = fadeOut(ApertureTheme.motion.brandFastEffects()),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp),
        ) {
            ShelfScrollChevron(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = "Scroll left",
                onClick = {
                    scope.launch {
                        val target = (state.firstVisibleItemIndex - 3).coerceAtLeast(0)
                        state.animateScrollToItem(target)
                    }
                },
            )
        }

        AnimatedVisibility(
            visible = rowHovered && canScrollForward,
            enter = fadeIn(ApertureTheme.motion.brandFastEffects()),
            exit = fadeOut(ApertureTheme.motion.brandFastEffects()),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp),
        ) {
            ShelfScrollChevron(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = "Scroll right",
                onClick = {
                    scope.launch {
                        val last = (state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                        val target = (state.firstVisibleItemIndex + 3).coerceAtMost(last)
                        state.animateScrollToItem(target)
                    }
                },
            )
        }
    }
}

@Composable
private fun ShelfScrollChevron(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = ApertureTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
        contentColor = ApertureTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.35f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .size(40.dp)
            .pointerHoverIcon(PointerIcon.Hand),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(22.dp))
        }
    }
}

/**
 * lightweight desktop container-transform origin tracker. Cards and settings tiles record their
 * window [Rect] on click; the opening details sheet or dialog consumes that [Rect] and morphs
 * smoothly from the clicked card's bounds using M3 Expressive spatial spring physics
 */
object MorphOriginTracker {
    private const val FRESH_WINDOW_MS = 1_200L
    private var lastBounds: Rect? = null
    private var recordedAtMs: Long = 0L

    fun record(coordinates: LayoutCoordinates?) {
        if (!usesMouse) return
        val attached = coordinates?.takeIf { it.isAttached } ?: return
        lastBounds = attached.boundsInWindow()
        recordedAtMs = System.currentTimeMillis()
    }

    fun consume(): Rect? {
        if (!usesMouse) return null
        val bounds = lastBounds ?: return null
        val fresh = (System.currentTimeMillis() - recordedAtMs) <= FRESH_WINDOW_MS
        lastBounds = null
        return if (fresh) bounds else null
    }
}

/**
 * M3 Expressive container-transform morph modifier for desktop overlays and dialogs
 * Animates position, scale, and opacity from [origin] (the clicked card's window bounds) into
 * this composable's laid-out bounds via [ApertureTheme.motion.brandSpatial], and collapses back
 * toward [origin] when [visible] turns false. No-op on TV or when [origin] is null.
 */
fun Modifier.morphFromOrigin(
    origin: Rect?,
    visible: Boolean = true,
): Modifier = composed {
    if (!usesMouse || origin == null) return@composed this
    val progress = remember(origin) { Animatable(0f) }
    var targetBounds by remember { mutableStateOf<Rect?>(null) }
    val enterSpec = ApertureTheme.motion.brandSpatial<Float>()
    val exitSpec = ApertureTheme.motion.brandFastSpatial<Float>()

    LaunchedEffect(origin, visible) {
        if (visible) {
            progress.animateTo(1f, enterSpec)
        } else {
            progress.animateTo(0f, exitSpec)
        }
    }

    this
        .onGloballyPositioned { coords ->
            if (coords.isAttached) {
                val b = coords.boundsInWindow()
                if (b.width > 0f && b.height > 0f) targetBounds = b
            }
        }
        .graphicsLayer {
            val t = progress.value.coerceIn(0f, 1f)
            val target = targetBounds
            if (target != null && target.width > 0f && target.height > 0f) {
                val dx = (origin.center.x - target.center.x) * (1f - t)
                val dy = (origin.center.y - target.center.y) * (1f - t)
                val startSx = (origin.width / target.width).coerceIn(0.32f, 1f)
                val startSy = (origin.height / target.height).coerceIn(0.28f, 1f)
                translationX = dx
                translationY = dy
                scaleX = startSx + (1f - startSx) * t
                scaleY = startSy + (1f - startSy) * t
                alpha = (0.35f + 0.65f * t).coerceIn(0f, 1f)
            } else {
                val s = 0.90f + 0.10f * t
                scaleX = s
                scaleY = s
                alpha = t
            }
        }
}
