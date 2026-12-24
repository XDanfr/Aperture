package me.xdan.aperture.ui.component.expressive

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

/**
 * M3 Expressive primary action button that uses [ApertureTheme.colorScheme] tokens and morphs
 * smoothly from a pill at rest to a rounded squircle on hover/focus/press without overscaling
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ExpressiveFilledButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tonal: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val active = focused || hovered

    val corner by animateDpAsState(
        targetValue = when {
            pressed -> 12.dp
            active -> 16.dp
            else -> 26.dp
        },
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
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
        ApertureTheme.colorScheme.primaryContainer
    } else {
        ApertureTheme.colorScheme.primary
    }
    val focusedContent = if (tonal) {
        ApertureTheme.colorScheme.onPrimaryContainer
    } else {
        ApertureTheme.colorScheme.onPrimary
    }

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
            pressedContainerColor = focusedContainer.copy(alpha = 0.88f),
            pressedContentColor = focusedContent,
            disabledContainerColor = ApertureTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
            disabledContentColor = ApertureTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        ),
        scale = ClickableSurfaceDefaults.scale(
            focusedScale = if (usesMouse) 1.0f else 1.03f,
            pressedScale = 0.97f,
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (tonal) {
                Border(
                    border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.30f)),
                    shape = shape,
                )
            } else Border.None,
            focusedBorder = Border(
                border = BorderStroke(
                    width = 2.dp,
                    color = if (tonal) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                ),
                shape = shape,
            ),
        ),
        modifier = modifier
            .heightIn(min = 44.dp)
            .then(if (usesMouse && enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * M3 Expressive tonal icon button that morphs from circular at rest to a soft squircle when
 * focused, hovered, or toggled [selected], using Aperture's dynamic theme colors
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

    val corner by animateDpAsState(
        targetValue = when {
            pressed -> 11.dp
            focused || hovered || selected -> 14.dp
            else -> size / 2
        },
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "expressiveIconCorner",
    )
    val shape = RoundedCornerShape(corner)

    val restContainer = if (selected) {
        ApertureTheme.colorScheme.primaryContainer
    } else {
        ApertureTheme.colorScheme.surfaceContainerHigh
    }
    val restContent = if (selected) {
        ApertureTheme.colorScheme.onPrimaryContainer
    } else {
        ApertureTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = restContainer,
            contentColor = restContent,
            focusedContainerColor = ApertureTheme.colorScheme.primaryContainer,
            focusedContentColor = ApertureTheme.colorScheme.onPrimaryContainer,
            pressedContainerColor = ApertureTheme.colorScheme.primary,
            pressedContentColor = ApertureTheme.colorScheme.onPrimary,
        ),
        scale = ClickableSurfaceDefaults.scale(
            focusedScale = if (usesMouse) 1.0f else 1.06f,
            pressedScale = 0.94f,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) {
                        ApertureTheme.colorScheme.primary.copy(alpha = 0.55f)
                    } else {
                        ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.28f)
                    },
                ),
                shape = shape,
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, ApertureTheme.colorScheme.primary),
                shape = shape,
            ),
        ),
        modifier = modifier
            .size(size)
            .then(if (usesMouse && enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * M3 Expressive filter/season pill that morphs shape and color between unselected and selected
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
            focusedContainerColor = if (selected) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.primaryContainer,
            focusedContentColor = if (selected) ApertureTheme.colorScheme.onPrimary else ApertureTheme.colorScheme.onPrimaryContainer,
            pressedContainerColor = ApertureTheme.colorScheme.primary,
            pressedContentColor = ApertureTheme.colorScheme.onPrimary,
        ),
        scale = ClickableSurfaceDefaults.scale(
            focusedScale = if (usesMouse) 1.0f else 1.04f,
            pressedScale = 0.96f,
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (selected) {
                Border.None
            } else {
                Border(
                    border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.25f)),
                    shape = shape,
                )
            },
            focusedBorder = Border(
                border = BorderStroke(2.dp, ApertureTheme.colorScheme.primary),
                shape = shape,
            ),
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
