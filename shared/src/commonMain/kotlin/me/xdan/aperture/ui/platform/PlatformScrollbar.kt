package me.xdan.aperture.ui.platform

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** vertical scrollbar rendered on Desktop JVM and omitted on Android TV */
@Composable
expect fun PlatformVerticalScrollbar(
    state: LazyGridState,
    modifier: Modifier = Modifier,
)

@Composable
expect fun PlatformVerticalScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
)

@Composable
expect fun PlatformVerticalScrollbar(
    state: ScrollState,
    modifier: Modifier = Modifier,
)
