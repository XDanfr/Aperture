package me.xdan.aperture.ui.platform

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.defaultScrollbarStyle
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.xdan.aperture.ui.theme.ApertureTheme

@Composable
actual fun PlatformVerticalScrollbar(state: LazyGridState, modifier: Modifier) {
    VerticalScrollbar(
        adapter = rememberScrollbarAdapter(state),
        style = desktopScrollbarStyle(),
        modifier = modifier,
    )
}

@Composable
actual fun PlatformVerticalScrollbar(state: LazyListState, modifier: Modifier) {
    VerticalScrollbar(
        adapter = rememberScrollbarAdapter(state),
        style = desktopScrollbarStyle(),
        modifier = modifier,
    )
}

@Composable
actual fun PlatformVerticalScrollbar(state: ScrollState, modifier: Modifier) {
    VerticalScrollbar(
        adapter = rememberScrollbarAdapter(state),
        style = desktopScrollbarStyle(),
        modifier = modifier,
    )
}

@Composable
private fun desktopScrollbarStyle() = defaultScrollbarStyle().copy(
    minimalHeight = 32.dp,
    thickness = 6.dp,
    shape = CircleShape,
    unhoverColor = ApertureTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f),
    hoverColor = ApertureTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f),
)
