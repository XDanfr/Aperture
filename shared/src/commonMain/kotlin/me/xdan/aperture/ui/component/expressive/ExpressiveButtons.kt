package me.xdan.aperture.ui.component.expressive

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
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

/**
 * opaque M3 Expressive tonal container for selected toggles/cards
 * Avoids Aperture's semi-transparent `primaryContainer` alpha wash on non-classic dark themes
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
            pressed -> 10.dp
            active -> 14.dp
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
            .then(if (usesMouse && enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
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

    val corner by animateDpAsState(
        targetValue = when {
            pressed -> 10.dp
            focused || hovered || selected -> 14.dp
            else -> size / 2
        },
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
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
