package me.xdan.aperture.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.*
import kotlinx.coroutines.delay
import me.xdan.aperture.ui.component.expressive.ExpressiveShapeMedallion
import me.xdan.aperture.ui.component.expressive.ExpressiveWatermarkShape
import me.xdan.aperture.ui.component.expressive.apertureExpressiveShape
import me.xdan.aperture.ui.component.expressive.bentoGroupShape
import me.xdan.aperture.ui.platform.Dialog
import me.xdan.aperture.ui.platform.onBackgroundClick
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.screen.actions.MediaActionState
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme
import me.xdan.aperture.ui.theme.seasonalSnowCap

/** one entry in a title's long-press / right-click menu */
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
            else add(ContextMenuAction("Details & Info", Icons.Rounded.Info, onInfo))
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
            add(ContextMenuAction("Refresh artwork", Icons.Rounded.ImageSearch, onRefreshAssets))
            if (fromContinueWatching) add(ContextMenuAction("Details & Info", Icons.Rounded.Info, onInfo))
            add(ContextMenuAction("Hide from library", Icons.Rounded.VisibilityOff, onHide))
        }
    )
}

/**
 * the M3 Expressive long-press / right-click menu for local and Jellyfin titles alike
 * uses grouped bento rows with sculpted medallions; ignores the Select that opened it until
 * released on TV, and supports click-outside dismiss on Desktop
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
    var waitingForOpeningKeyRelease by remember(key) { mutableStateOf(!usesMouse) }
    LaunchedEffect(key) {
        if (!usesMouse) {
            delay(100)
            runCatching { firstRequester.requestFocus() }
        }
    }

    val panelShape = if (usesMouse) {
        RoundedCornerShape(28.dp)
    } else if (opensToRight) {
        RoundedCornerShape(28.dp, 8.dp, 28.dp, 28.dp)
    } else {
        RoundedCornerShape(8.dp, 28.dp, 28.dp, 28.dp)
    }

    val visibleState = remember(key) { MutableTransitionState(false).apply { targetState = true } }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .onBackgroundClick(onClick = onDismiss)
                .onPreviewKeyEvent { event ->
                    if (!waitingForOpeningKeyRelease) return@onPreviewKeyEvent false
                    val isSelect = event.key == Key.DirectionCenter || event.key == Key.Enter
                    if (!isSelect) return@onPreviewKeyEvent false
                    if (event.type == KeyEventType.KeyUp) waitingForOpeningKeyRelease = false
                    true
                }
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = if (usesMouse) 0.48f else 0.62f)),
            contentAlignment = if (usesMouse) Alignment.Center else if (opensToRight) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(ApertureTheme.motion.brandFastEffects()) +
                    scaleIn(ApertureTheme.motion.brandFastSpatial(), initialScale = 0.92f),
            ) {
            Surface(
                modifier = Modifier
                    .width(if (usesMouse) 360.dp else 410.dp)
                    .padding(
                        start = if (usesMouse || opensToRight) 0.dp else 42.dp,
                        end = if (usesMouse || !opensToRight) 0.dp else 42.dp
                    )
                    .seasonalSnowCap(cornerInset = 24.dp, maxHeight = 4.6.dp, seedBias = 53, catchChance = 0.58f),
                shape = panelShape,
                colors = SurfaceDefaults.colors(containerColor = ApertureTheme.colorScheme.surfaceContainerLow),
                border = Border(
                    border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.30f)),
                    shape = panelShape,
                )
            ) {
                Box(Modifier.fillMaxWidth()) {
                    ExpressiveWatermarkShape(
                        shape = MaterialShapes.Cookie6Sided.toShape(),
                        tint = ApertureTheme.colorScheme.primary.copy(alpha = 0.07f),
                        size = 140.dp,
                        rotationDegrees = 18f,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .graphicsLayer { translationX = 36f; translationY = -36f }
                    )
                    Column(
                        Modifier.padding(if (usesMouse) 18.dp else 22.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = ApertureBrandFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ApertureTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                        actions.forEachIndexed { index, action ->
                            val rowShape = bentoGroupShape(index, actions.size, outer = 20.dp, inner = 6.dp)
                            ContextActionRow(
                                text = action.label,
                                icon = action.icon,
                                shape = rowShape,
                                onClick = action.onClick,
                                modifier = if (index == 0) Modifier.focusRequester(firstRequester) else Modifier,
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ContextActionRow(
    text: String,
    icon: ImageVector,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = if (usesMouse) 1.01f else 1.02f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = ApertureTheme.colorScheme.surfaceContainerHigh,
            contentColor = ApertureTheme.colorScheme.onSurface,
            focusedContainerColor = ApertureTheme.colorScheme.primary,
            focusedContentColor = ApertureTheme.colorScheme.onPrimary,
            pressedContainerColor = ApertureTheme.colorScheme.primary,
            pressedContentColor = ApertureTheme.colorScheme.onPrimary,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (usesMouse) 11.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ExpressiveShapeMedallion(
                shape = apertureExpressiveShape(text),
                containerColor = ApertureTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                size = 32.dp,
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = ApertureBrandFontFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
