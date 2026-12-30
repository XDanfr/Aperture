package me.xdan.aperture.ui.component.expressive

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.composed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme

/** shared corner morph so our expressive buttons feel like one family :) */
@Composable
private fun expressiveMorphCorner(
    rest: Dp,
    active: Boolean,
    pressed: Boolean,
    label: String,
): Dp {
    val corner by animateDpAsState(
        targetValue = when {
            pressed -> 10.dp
            active -> 14.dp
            else -> rest
        },
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = label,
    )
    return corner
}

/**
 * opaque m3 expressive tonal container for selected toggles and cards
 * avoids semi-transparent primaryContainer washes on dark themes
 */
@Composable
internal fun expressiveSelectedContainer(): Color =
    if (ApertureTheme.isMaterialTv) {
        ApertureTheme.colorScheme.primaryContainer
    } else {
        lerp(ApertureTheme.colorScheme.surfaceContainerLow, ApertureTheme.colorScheme.primary, 0.30f)
    }

@Composable
internal fun expressiveSelectedContent(): Color =
    if (ApertureTheme.isMaterialTv) {
        ApertureTheme.colorScheme.onPrimaryContainer
    } else {
        lerp(ApertureTheme.colorScheme.primary, Color.White, 0.40f)
    }

@Composable
internal fun expressiveFocusedPrimary(): Color =
    lerp(
        ApertureTheme.colorScheme.primary,
        Color.White,
        if (ApertureTheme.isMaterialTv) 0.10f else 0.14f,
    )

/**
 * M3 Expressive borderless action button using solid [ApertureTheme.colorScheme] fills,
 * pure tonal state shifts, and smooth pill-to-squircle shape morphing
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ExpressiveFilledButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tonal: Boolean = false,
    height: Dp = 44.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val active = focused || hovered

    val corner = expressiveMorphCorner(
        rest = height / 2,
        active = active,
        pressed = pressed,
        label = "expressiveFilledCorner",
    )
    val shape = RoundedCornerShape(corner)

    val containerColor = if (tonal) {
        ApertureTheme.colorScheme.surfaceContainerHighest
    } else {
        ApertureTheme.colorScheme.primary
    }
    val contentColor = if (tonal) {
        ApertureTheme.colorScheme.onSurface
    } else {
        ApertureTheme.colorScheme.onPrimary
    }
    val focusedContainer = if (tonal) {
        ApertureTheme.colorScheme.primary
    } else {
        expressiveFocusedPrimary()
    }
    val focusedContent = ApertureTheme.colorScheme.onPrimary

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = contentColor,
            focusedContainerColor = focusedContainer,
            focusedContentColor = focusedContent,
            pressedContainerColor = lerp(ApertureTheme.colorScheme.primary, Color.Black, 0.08f),
            pressedContentColor = ApertureTheme.colorScheme.onPrimary,
            disabledContainerColor = ApertureTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
            disabledContentColor = ApertureTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        ),
        scale = ClickableSurfaceDefaults.scale(
            focusedScale = if (usesMouse) 1.0f else 1.05f,
            pressedScale = 0.95f,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
            pressedBorder = Border.None,
        ),
        modifier = modifier
            .height(height)
            .then(if (usesMouse && enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * M3 Expressive secondary button with subtle borderless tonal fill (or optional outline) and
 * matching pill-to-squircle spring morphing
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ExpressiveOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 44.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val active = focused || hovered

    val corner = expressiveMorphCorner(
        rest = height / 2,
        active = active,
        pressed = pressed,
        label = "expressiveOutlinedCorner",
    )
    val shape = RoundedCornerShape(corner)

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = ApertureTheme.colorScheme.surfaceContainerHigh,
            contentColor = ApertureTheme.colorScheme.onSurface,
            focusedContainerColor = expressiveSelectedContainer(),
            focusedContentColor = expressiveSelectedContent(),
            pressedContainerColor = ApertureTheme.colorScheme.primary,
            pressedContentColor = ApertureTheme.colorScheme.onPrimary,
            disabledContainerColor = ApertureTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.4f),
            disabledContentColor = ApertureTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
        ),
        scale = ClickableSurfaceDefaults.scale(
            focusedScale = if (usesMouse) 1.0f else 1.05f,
            pressedScale = 0.95f,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.55f),
                ),
                shape = shape,
            ),
            focusedBorder = Border.None,
            pressedBorder = Border.None,
        ),
        modifier = modifier
            .height(height)
            .then(if (usesMouse && enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * M3 Expressive connected primary split button group (e.g., **Continue** + **Restart**)
 * Both segments share the exact same [height], solid primary fill, hover/focus tonal shift,
 * and smooth corner morphing across the crisp `2.dp` inner seam
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ExpressiveConnectedActionGroup(
    onPrimaryClick: () -> Unit,
    primaryContent: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    primaryModifier: Modifier = Modifier,
    primaryEnabled: Boolean = true,
    secondaryIcon: ImageVector? = null,
    secondaryContentDescription: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    secondaryModifier: Modifier = Modifier,
    height: Dp = 44.dp,
    secondaryWidth: Dp = 46.dp,
    innerCorner: Dp = 6.dp,
    primaryPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
) {
    if (secondaryIcon == null || onSecondaryClick == null) {
        ExpressiveFilledButton(
            onClick = onPrimaryClick,
            enabled = primaryEnabled,
            height = height,
            contentPadding = primaryPadding,
            modifier = modifier.then(primaryModifier),
            content = primaryContent,
        )
        return
    }

    val outerCap = height / 2
    val primaryInteraction = remember { MutableInteractionSource() }
    val primaryFocused by primaryInteraction.collectIsFocusedAsState()
    val primaryHovered by primaryInteraction.collectIsHoveredAsState()
    val primaryPressed by primaryInteraction.collectIsPressedAsState()
    val primaryActive = primaryFocused || primaryHovered

    val primaryOuter by animateDpAsState(
        targetValue = when {
            primaryPressed -> 10.dp
            primaryActive -> 14.dp
            else -> outerCap
        },
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "splitPrimaryOuter",
    )
    val primaryInner by animateDpAsState(
        targetValue = when {
            primaryPressed -> 10.dp
            primaryActive -> 14.dp
            else -> innerCorner
        },
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "splitPrimaryInner",
    )
    val primaryShape = RoundedCornerShape(
        topStart = primaryOuter,
        bottomStart = primaryOuter,
        topEnd = primaryInner,
        bottomEnd = primaryInner,
    )

    val secondaryInteraction = remember { MutableInteractionSource() }
    val secondaryFocused by secondaryInteraction.collectIsFocusedAsState()
    val secondaryHovered by secondaryInteraction.collectIsHoveredAsState()
    val secondaryPressed by secondaryInteraction.collectIsPressedAsState()
    val secondaryActive = secondaryFocused || secondaryHovered

    val secondaryInner by animateDpAsState(
        targetValue = when {
            secondaryPressed -> 10.dp
            secondaryActive -> 14.dp
            else -> innerCorner
        },
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "splitSecondaryInner",
    )
    val secondaryOuter by animateDpAsState(
        targetValue = when {
            secondaryPressed -> 10.dp
            secondaryActive -> 14.dp
            else -> outerCap
        },
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "splitSecondaryOuter",
    )
    val secondaryShape = RoundedCornerShape(
        topStart = secondaryInner,
        bottomStart = secondaryInner,
        topEnd = secondaryOuter,
        bottomEnd = secondaryOuter,
    )

    val focusedContainer = expressiveFocusedPrimary()
    val pressedContainer = lerp(ApertureTheme.colorScheme.primary, Color.Black, 0.08f)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onPrimaryClick,
            enabled = primaryEnabled,
            interactionSource = primaryInteraction,
            shape = ClickableSurfaceDefaults.shape(primaryShape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = ApertureTheme.colorScheme.primary,
                contentColor = ApertureTheme.colorScheme.onPrimary,
                focusedContainerColor = focusedContainer,
                focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                pressedContainerColor = pressedContainer,
                pressedContentColor = ApertureTheme.colorScheme.onPrimary,
                disabledContainerColor = ApertureTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                disabledContentColor = ApertureTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            ),
            scale = ClickableSurfaceDefaults.scale(
                focusedScale = if (usesMouse) 1.0f else 1.02f,
                pressedScale = 0.96f,
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border.None,
                focusedBorder = Border.None,
                pressedBorder = Border.None,
            ),
            modifier = primaryModifier
                .height(height)
                .then(if (usesMouse && primaryEnabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(primaryPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                content = primaryContent,
            )
        }

        Surface(
            onClick = onSecondaryClick,
            enabled = primaryEnabled,
            interactionSource = secondaryInteraction,
            shape = ClickableSurfaceDefaults.shape(secondaryShape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = ApertureTheme.colorScheme.primary,
                contentColor = ApertureTheme.colorScheme.onPrimary,
                focusedContainerColor = focusedContainer,
                focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                pressedContainerColor = pressedContainer,
                pressedContentColor = ApertureTheme.colorScheme.onPrimary,
                disabledContainerColor = ApertureTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                disabledContentColor = ApertureTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            ),
            scale = ClickableSurfaceDefaults.scale(
                focusedScale = if (usesMouse) 1.0f else 1.02f,
                pressedScale = 0.96f,
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border.None,
                focusedBorder = Border.None,
                pressedBorder = Border.None,
            ),
            modifier = secondaryModifier
                .height(height)
                .width(secondaryWidth)
                .then(if (usesMouse && primaryEnabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = secondaryIcon,
                    contentDescription = secondaryContentDescription,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** Descriptor for an item inside [ExpressiveConnectedIconGroup] */
data class ExpressiveIconAction(
    val icon: ImageVector,
    val contentDescription: String?,
    val onClick: () -> Unit,
    val selected: Boolean = false,
    val enabled: Boolean = true,
)

/**
 * M3 Expressive connected toolbar of tonal icon buttons (e.g., My List | Watched | Artwork | Info).
 * Shares the same height, `2.dp` seam, borderless opaque fills, and spring corner morphing
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ExpressiveConnectedIconGroup(
    actions: List<ExpressiveIconAction>,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    itemWidth: Dp = 46.dp,
    iconSize: Dp = 20.dp,
    innerCorner: Dp = 6.dp,
) {
    val outerCap = height / 2
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEachIndexed { index, action ->
            val interaction = remember { MutableInteractionSource() }
            val focused by interaction.collectIsFocusedAsState()
            val hovered by interaction.collectIsHoveredAsState()
            val pressed by interaction.collectIsPressedAsState()
            val active = focused || hovered || action.selected

            val isFirst = index == 0
            val isLast = index == actions.lastIndex

            val startTarget = when {
                pressed -> 10.dp
                active -> 14.dp
                isFirst -> outerCap
                else -> innerCorner
            }
            val endTarget = when {
                pressed -> 10.dp
                active -> 14.dp
                isLast -> outerCap
                else -> innerCorner
            }
            val startCorner by animateDpAsState(startTarget, ApertureTheme.motion.brandFastSpatial(), label = "iconGrpStart")
            val endCorner by animateDpAsState(endTarget, ApertureTheme.motion.brandFastSpatial(), label = "iconGrpEnd")
            val shape = RoundedCornerShape(
                topStart = startCorner,
                bottomStart = startCorner,
                topEnd = endCorner,
                bottomEnd = endCorner,
            )

            val restContainer = if (action.selected) {
                expressiveSelectedContainer()
            } else {
                ApertureTheme.colorScheme.surfaceContainerHighest
            }
            val restContent = if (action.selected) {
                expressiveSelectedContent()
            } else {
                ApertureTheme.colorScheme.onSurface
            }
            val focusedContainer = if (action.selected) {
                expressiveFocusedPrimary()
            } else {
                ApertureTheme.colorScheme.primary
            }

            Surface(
                onClick = action.onClick,
                enabled = action.enabled,
                interactionSource = interaction,
                shape = ClickableSurfaceDefaults.shape(shape),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = restContainer,
                    contentColor = restContent,
                    focusedContainerColor = focusedContainer,
                    focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                    pressedContainerColor = lerp(ApertureTheme.colorScheme.primary, Color.Black, 0.08f),
                    pressedContentColor = ApertureTheme.colorScheme.onPrimary,
                ),
                scale = ClickableSurfaceDefaults.scale(
                    focusedScale = if (usesMouse) 1.0f else 1.04f,
                    pressedScale = 0.94f,
                ),
                border = ClickableSurfaceDefaults.border(
                    border = Border.None,
                    focusedBorder = Border.None,
                    pressedBorder = Border.None,
                ),
                modifier = Modifier
                    .height(height)
                    .width(itemWidth)
                    .then(if (usesMouse && action.enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = action.contentDescription,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
        }
    }
}

/**
 * M3 Expressive borderless tonal icon button that morphs from circular at rest to a squircle when
 * selected, focused, or hovered, with guaranteed centered icon layout on both TV and desktop
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ExpressiveTonalIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()

    val corner = expressiveMorphCorner(
        rest = size / 2,
        active = focused || hovered || selected,
        pressed = pressed,
        label = "expressiveIconCorner",
    )
    val shape = RoundedCornerShape(corner)

    val restContainer = if (selected) {
        expressiveSelectedContainer()
    } else {
        ApertureTheme.colorScheme.surfaceContainerHighest
    }
    val restContent = if (selected) {
        expressiveSelectedContent()
    } else {
        ApertureTheme.colorScheme.onSurface
    }
    val focusedContainer = if (selected) {
        expressiveFocusedPrimary()
    } else {
        ApertureTheme.colorScheme.primary
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = restContainer,
            contentColor = restContent,
            focusedContainerColor = focusedContainer,
            focusedContentColor = ApertureTheme.colorScheme.onPrimary,
            pressedContainerColor = lerp(ApertureTheme.colorScheme.primary, Color.Black, 0.08f),
            pressedContentColor = ApertureTheme.colorScheme.onPrimary,
        ),
        scale = ClickableSurfaceDefaults.scale(
            focusedScale = if (usesMouse) 1.0f else 1.08f,
            pressedScale = 0.93f,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
            pressedBorder = Border.None,
        ),
        modifier = modifier
            .size(size)
            .then(if (usesMouse && enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * M3 Expressive borderless bento episode row with spring-synchronized focus/hover micro-interactions:
 * fading + left-to-right swiping tonal color block, leading accent indicator pill, corner radius
 * softening inside the stack, subtle scale pop, and zoomed thumbnail framing
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ExpressiveEpisodeListItem(
    index: Int,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    outerCorner: Dp = 24.dp,
    innerCorner: Dp = 6.dp,
    focusedInnerCorner: Dp = 16.dp,
    content: @Composable BoxScope.(focusProgress: Float, thumbnailScale: Float) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val active = focused || hovered

    val focusProgress by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "epFocusProgress",
    )
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "epPressProgress",
    )

    val isFirst = index == 0
    val isLast = index == count - 1
    val topTarget = if (isFirst) outerCorner else if (active) focusedInnerCorner else innerCorner
    val bottomTarget = if (isLast) outerCorner else if (active) focusedInnerCorner else innerCorner
    val topCorner by animateDpAsState(topTarget, ApertureTheme.motion.brandFastSpatial(), label = "epTopCorner")
    val bottomCorner by animateDpAsState(bottomTarget, ApertureTheme.motion.brandFastSpatial(), label = "epBottomCorner")
    val shape = RoundedCornerShape(
        topStart = topCorner,
        topEnd = topCorner,
        bottomEnd = bottomCorner,
        bottomStart = bottomCorner,
    )

    val selectedFill = lerp(ApertureTheme.colorScheme.surfaceContainerLow, ApertureTheme.colorScheme.primary, 0.26f)
    val baseFill by animateColorAsState(
        targetValue = if (selected) selectedFill else ApertureTheme.colorScheme.surfaceContainerHigh,
        animationSpec = ApertureTheme.motion.brandFastEffects(),
        label = "epBaseFill",
    )
    val highlightFill = lerp(
        ApertureTheme.colorScheme.surfaceContainerHigh,
        ApertureTheme.colorScheme.primary,
        if (usesMouse) 0.22f else 0.36f,
    )
    val pressedFill = lerp(
        ApertureTheme.colorScheme.surfaceContainerHigh,
        ApertureTheme.colorScheme.primary,
        0.44f,
    )

    val cardScale = 1f + (if (usesMouse) 0.005f else 0.014f) * focusProgress - 0.022f * pressProgress
    val thumbScale = 1f + 0.05f * focusProgress

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = baseFill,
            contentColor = ApertureTheme.colorScheme.onSurface,
            focusedContainerColor = baseFill,
            focusedContentColor = ApertureTheme.colorScheme.onSurface,
            pressedContainerColor = baseFill,
            pressedContentColor = ApertureTheme.colorScheme.onSurface,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f, pressedScale = 1.0f),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
            pressedBorder = Border.None,
        ),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .then(if (usesMouse) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape),
        ) {
            // animated swiping/fading highlight color block behind content
            if (focusProgress > 0.005f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            alpha = focusProgress.coerceIn(0f, 1f)
                            scaleX = 0.94f + 0.06f * focusProgress
                            translationX = -(1f - focusProgress) * 28f
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(highlightFill)
                )
            }
            if (pressProgress > 0.005f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = pressProgress.coerceIn(0f, 1f) * 0.6f }
                        .background(pressedFill)
                )
            }
            // crisp leading indicator pill that grows vertically on focus/hover
            if (focusProgress > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp)
                        .width(4.dp)
                        .height(34.dp)
                        .graphicsLayer {
                            alpha = focusProgress.coerceIn(0f, 1f)
                            scaleY = focusProgress.coerceIn(0f, 1f)
                        }
                        .clip(CircleShape)
                        .background(ApertureTheme.colorScheme.primary)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = focusProgress * 6f
                    },
            ) {
                content(focusProgress, thumbScale)
            }
        }
    }
}

/**
 * M3 Expressive borderless filter pill that morphs shape and solid tonal fill on state changes
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ExpressiveSelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()

    val corner by animateDpAsState(
        targetValue = when {
            pressed -> 10.dp
            selected -> 22.dp
            focused || hovered -> 16.dp
            else -> 12.dp
        },
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "expressiveChipCorner",
    )
    val bg by animateColorAsState(
        targetValue = when {
            selected -> ApertureTheme.colorScheme.primary
            focused || hovered -> ApertureTheme.colorScheme.surfaceContainerHighest
            else -> ApertureTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = ApertureTheme.motion.brandFastEffects(),
        label = "expressiveChipBg",
    )
    val fg by animateColorAsState(
        targetValue = when {
            selected -> ApertureTheme.colorScheme.onPrimary
            else -> ApertureTheme.colorScheme.onSurface
        },
        animationSpec = ApertureTheme.motion.brandFastEffects(),
        label = "expressiveChipFg",
    )
    val shape = RoundedCornerShape(corner)

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = bg,
            contentColor = fg,
            focusedContainerColor = if (selected) expressiveFocusedPrimary() else expressiveSelectedContainer(),
            focusedContentColor = if (selected) ApertureTheme.colorScheme.onPrimary else expressiveSelectedContent(),
            pressedContainerColor = ApertureTheme.colorScheme.primary,
            pressedContentColor = ApertureTheme.colorScheme.onPrimary,
        ),
        scale = ClickableSurfaceDefaults.scale(
            focusedScale = if (usesMouse) 1.0f else 1.04f,
            pressedScale = 0.96f,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
            pressedBorder = Border.None,
        ),
        modifier = modifier.then(if (usesMouse) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = ApertureBrandFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}

/**
 * staggered M3 Expressive pop-up + directional swipe + fade entrance used when switching seasons
 * inside a desktop inline episode [androidx.compose.foundation.lazy.LazyColumn]
 * Skips animation when [switchCount] is `0` so initial modal opens stay instant
 */
fun Modifier.expressiveSeasonEntrance(
    seasonKey: Any,
    switchCount: Int,
    index: Int,
    direction: Int,
): Modifier = composed {
    if (switchCount <= 0) return@composed this
    val spatial = remember(seasonKey) { Animatable(0f) }
    val alpha = remember(seasonKey) { Animatable(0f) }
    val spatialSpec = ApertureTheme.motion.brandFastSpatial<Float>()
    val effectsSpec = ApertureTheme.motion.brandFastEffects<Float>()
    val staggerMs = index.coerceAtMost(7) * 28L
    val dir = if (direction >= 0) 1f else -1f

    LaunchedEffect(seasonKey, switchCount) {
        spatial.snapTo(0f)
        alpha.snapTo(0f)
        if (staggerMs > 0L) delay(staggerMs)
        launch { alpha.animateTo(1f, effectsSpec) }
        spatial.animateTo(1f, spatialSpec)
    }

    this.graphicsLayer {
        val t = spatial.value
        val s = 0.94f + 0.06f * t
        this.alpha = alpha.value.coerceIn(0f, 1f)
        scaleX = s
        scaleY = s
        translationY = (1f - t) * 22f
        translationX = (1f - t) * dir * 24f
    }
}
