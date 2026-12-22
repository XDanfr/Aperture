package me.xdan.aperture.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme

/**
 * clean top-left subpage navigation header used when a screen is opened inside the
 * evenly-wrapped no-sidebar subpage container (e.g. from Library, Categories, or Collections).
 * displays a focusable/clickable Back pill with the parent section label alongside the page title.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SubpageTopBar(
    parentLabel: String,
    title: String,
    onBack: () -> Unit,
    countLabel: String? = null,
    backFocusRequester: FocusRequester? = null,
    onBackFocused: ((FocusRequester) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            onClick = onBack,
            shape = ClickableSurfaceDefaults.shape(CircleShape),
            scale = ClickableSurfaceDefaults.scale(focusedScale = if (usesMouse) 1.02f else 1.05f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = ApertureTheme.colorScheme.surfaceContainerHigh,
                contentColor = ApertureTheme.colorScheme.onSurface,
                focusedContainerColor = ApertureTheme.colorScheme.primaryContainer,
                focusedContentColor = ApertureTheme.colorScheme.onPrimaryContainer,
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.35f)),
                    shape = CircleShape,
                ),
                focusedBorder = Border(
                    border = BorderStroke(2.dp, ApertureTheme.colorScheme.primary),
                    shape = CircleShape,
                ),
            ),
            modifier = Modifier
                .then(if (backFocusRequester != null) Modifier.focusRequester(backFocusRequester) else Modifier)
                .onFocusChanged {
                    if (it.isFocused && backFocusRequester != null) {
                        onBackFocused?.invoke(backFocusRequester)
                    }
                }
                .then(if (usesMouse) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to $parentLabel",
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = parentLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = ApertureBrandFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = ApertureBrandFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )

        if (!countLabel.isNullOrBlank()) {
            M3Surface(
                shape = CircleShape,
                color = ApertureTheme.colorScheme.surfaceContainerHigh,
                contentColor = ApertureTheme.colorScheme.onSurfaceVariant,
            ) {
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
    }
}
