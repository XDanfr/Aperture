package me.xdan.aperture.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import me.xdan.aperture.ui.platform.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.*
import kotlinx.coroutines.delay
import me.xdan.aperture.ui.screen.actions.MediaActionState
import androidx.compose.foundation.shape.RoundedCornerShape
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureTheme
import me.xdan.aperture.ui.theme.seasonalSnowCap

/** one entry in a title's long-press menu */
data class ContextMenuAction(val label: String, val icon: ImageVector, val onClick: () -> Unit)

@Composable
fun MediaContextMenu(
    state: MediaActionState,
    fromContinueWatching: Boolean,
    opensToRight: Boolean,
    onDismiss: () -> Unit,
    onInfo: () -> Unit,
    onPlayFromBeginning: () -> Unit,
    onRemoveContinue: () -> Unit,
    onToggleList: () -> Unit,
    onToggleWatched: () -> Unit,
    onHide: () -> Unit,
    onRefreshAssets: () -> Unit
) {
    val media = state.media ?: return
    TitleContextMenu(
        title = media.title,
        key = media.id,
        opensToRight = opensToRight,
        onDismiss = onDismiss,
        actions = buildList {
            if (fromContinueWatching) add(ContextMenuAction("Remove from Continue Watching", Icons.Rounded.RemoveCircle, onRemoveContinue))
            else add(ContextMenuAction("Info", Icons.Rounded.Info, onInfo))
            if (state.progress != null) add(ContextMenuAction("Play from beginning", Icons.Rounded.Replay, onPlayFromBeginning))
            add(
                ContextMenuAction(
                    if (media.isFavorite) "Remove from My List" else "Add to My List",
                    if (media.isFavorite) Icons.Rounded.PlaylistRemove else Icons.AutoMirrored.Rounded.PlaylistAdd,
                    onToggleList
                )
            )
            add(
                ContextMenuAction(
                    if (state.progress?.isCompleted == true) "Mark as unwatched" else "Mark as watched",
                    if (state.progress?.isCompleted == true) Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.CheckCircle,
                    onToggleWatched
                )
            )
            add(ContextMenuAction("Refresh assets", Icons.Rounded.ImageSearch, onRefreshAssets))
            if (fromContinueWatching) add(ContextMenuAction("Info", Icons.Rounded.Info, onInfo))
            add(ContextMenuAction("Hide", Icons.Rounded.VisibilityOff, onHide))
        }
    )
}

/**
 * the long-press menu beside a card, for local and Jellyfin titles alike. Ignores the Select that
 * opened it until it's released, so holding doesn't also press the first entry
 */
@Composable
fun TitleContextMenu(
    title: String,
    key: Any,
    opensToRight: Boolean,
    onDismiss: () -> Unit,
    actions: List<ContextMenuAction>
) {
    val firstRequester = remember { FocusRequester() }
    var waitingForOpeningKeyRelease by remember(key) { mutableStateOf(true) }
    LaunchedEffect(key) { delay(100); runCatching { firstRequester.requestFocus() } }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { event ->
                    if (!waitingForOpeningKeyRelease) return@onPreviewKeyEvent false
                    val isSelect = event.key == Key.DirectionCenter || event.key == Key.Enter
                    if (!isSelect) return@onPreviewKeyEvent false
                    if (event.type == KeyEventType.KeyUp) waitingForOpeningKeyRelease = false
                    true
                }
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = if (usesMouse) 0.42f else 0.58f)),
            contentAlignment = if (usesMouse) Alignment.Center else if (opensToRight) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Surface(
                modifier = Modifier
                    .width(if (usesMouse) 300.dp else 390.dp)
                    .padding(
                        start = if (usesMouse || opensToRight) 0.dp else 42.dp,
                        end = if (usesMouse || !opensToRight) 0.dp else 42.dp
                    )
                    .seasonalSnowCap(cornerInset = 22.dp, maxHeight = 4.6.dp, seedBias = 53, catchChance = 0.58f),
                shape = if (usesMouse) {
                    RoundedCornerShape(22.dp)
                } else if (opensToRight) {
                    RoundedCornerShape(28.dp, 4.dp, 28.dp, 28.dp)
                } else {
                    RoundedCornerShape(4.dp, 28.dp, 28.dp, 28.dp)
                },
                colors = SurfaceDefaults.colors(containerColor = ApertureTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(
                    Modifier.padding(if (usesMouse) 14.dp else 22.dp),
                    verticalArrangement = Arrangement.spacedBy(if (usesMouse) 4.dp else 8.dp)
                ) {
                    Text(
                        title,
                        style = if (usesMouse) ApertureTheme.typography.titleMediumEmphasized else MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        modifier = if (usesMouse) Modifier.padding(horizontal = 8.dp, vertical = 4.dp) else Modifier,
                    )
                    Spacer(Modifier.height(if (usesMouse) 2.dp else 4.dp))
                    actions.forEachIndexed { index, action ->
                        ContextAction(action.label, action.icon, action.onClick, if (index == 0) Modifier.focusRequester(firstRequester) else Modifier)
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextAction(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.width(12.dp))
        Text(text, modifier = Modifier.fillMaxWidth())
    }
}
