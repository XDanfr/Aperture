package me.xdan.aperture.ui.screen.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import me.xdan.aperture.ui.component.expressive.ExpressiveSlider
import me.xdan.aperture.ui.component.expressive.ExpressiveWatermarkShape
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.component.expressive.ExpressiveFilledButton
import me.xdan.aperture.ui.component.expressive.ExpressiveOutlinedButton
import me.xdan.aperture.ui.theme.ApertureTheme

/**
 * Compact bottom-docked popup for adjusting [ManualZoomSettings] (Amount, Width, Height) with
 * live video preview visible above it :p
 */
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ManualZoomPopup(
    settings: ManualZoomSettings,
    onSettingsChange: (ManualZoomSettings) -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val amountRequester = remember { FocusRequester() }
    val widthRequester = remember { FocusRequester() }
    val heightRequester = remember { FocusRequester() }
    val resetRequester = remember { FocusRequester() }
    val cancelRequester = remember { FocusRequester() }
    val saveRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        withFrameNanos { }
        runCatching { amountRequester.requestFocus() }
    }

    val sheetShape = RoundedCornerShape(30.dp)
    Surface(
        modifier = modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 20.dp),
        shape = sheetShape,
        colors = SurfaceDefaults.colors(
            containerColor = ApertureTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f)
        ),
        border = Border(
            border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.34f)),
            shape = sheetShape
        )
    ) {
        Box(Modifier.fillMaxWidth()) {
            ExpressiveWatermarkShape(
                shape = MaterialShapes.SoftBurst.toShape(),
                tint = ApertureTheme.colorScheme.primary.copy(alpha = 0.05f),
                size = 160.dp,
                rotationDegrees = 16f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer { translationX = 40f; translationY = -40f }
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = ApertureTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Manual Zoom",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = ApertureBrandFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Text(
                        "Scale: ${formatZoomPercent(settings.scaleX)} × ${formatZoomPercent(settings.scaleY)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = ApertureTheme.colorScheme.onSurfaceVariant
                    )
                }

                ManualZoomSliderRow(
                    label = "Amount",
                    value = settings.amount,
                    onValueChange = { onSettingsChange(settings.copy(amount = ManualZoomSettings.snap(it))) },
                    focusRequester = amountRequester,
                    upRequester = amountRequester,
                    downRequester = widthRequester
                )
                ManualZoomSliderRow(
                    label = "Width",
                    value = settings.width,
                    onValueChange = { onSettingsChange(settings.copy(width = ManualZoomSettings.snap(it))) },
                    focusRequester = widthRequester,
                    upRequester = amountRequester,
                    downRequester = heightRequester
                )
                ManualZoomSliderRow(
                    label = "Height",
                    value = settings.height,
                    onValueChange = { onSettingsChange(settings.copy(height = ManualZoomSettings.snap(it))) },
                    focusRequester = heightRequester,
                    upRequester = widthRequester,
                    downRequester = saveRequester
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExpressiveOutlinedButton(
                        onClick = onReset,
                        modifier = Modifier
                            .focusRequester(resetRequester)
                            .focusProperties {
                                up = heightRequester
                                right = cancelRequester
                                left = resetRequester
                            }
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ExpressiveOutlinedButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .focusRequester(cancelRequester)
                                .focusProperties {
                                    up = heightRequester
                                    left = resetRequester
                                    right = saveRequester
                                }
                        ) {
                            Text("Cancel")
                        }
                        ExpressiveFilledButton(
                            onClick = onSave,
                            modifier = Modifier
                                .focusRequester(saveRequester)
                                .focusProperties {
                                    up = heightRequester
                                    left = cancelRequester
                                    right = saveRequester
                                }
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualZoomSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    focusRequester: FocusRequester,
    upRequester: FocusRequester,
    downRequester: FocusRequester
) {
    var isFocused by remember { mutableStateOf(false) }
    val range = ManualZoomSettings.MIN_VALUE..ManualZoomSettings.MAX_VALUE
    val steps = ((range.endInclusive - range.start) / ManualZoomSettings.STEP).toInt() - 1

    val pointerModifier = if (usesMouse) {
        Modifier
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(range) {
                detectTapGestures { offset ->
                    if (size.width <= 0) return@detectTapGestures
                    val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                    onValueChange(range.start + fraction * (range.endInclusive - range.start))
                }
            }
            .pointerInput(range) {
                detectHorizontalDragGestures { change, _ ->
                    if (size.width <= 0) return@detectHorizontalDragGestures
                    change.consume()
                    val fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    onValueChange(range.start + fraction * (range.endInclusive - range.start))
                }
            }
    } else Modifier

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = ApertureBrandFontFamily,
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (isFocused) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.onSurface,
            modifier = Modifier.width(88.dp)
        )
        if (usesMouse) {
            ManualZoomStepButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Decrease $label",
                onClick = { onValueChange(value - ManualZoomSettings.STEP) }
            )
        }
        ExpressiveSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            isFocused = isFocused,
            modifier = Modifier
                .weight(1f)
                .then(pointerModifier)
                .focusRequester(focusRequester)
                .focusProperties {
                    up = upRequester
                    down = downRequester
                }
                .onFocusChanged { isFocused = it.isFocused }
        )
        if (usesMouse) {
            ManualZoomStepButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Increase $label",
                onClick = { onValueChange(value + ManualZoomSettings.STEP) }
            )
        }
        Text(
            text = formatZoomPercent(value),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (isFocused) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.width(60.dp)
        )
    }
}

@Composable
private fun ManualZoomStepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = CircleShape,
        color = ApertureTheme.colorScheme.surfaceContainerHighest,
        contentColor = ApertureTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.25f)),
        modifier = Modifier.size(34.dp).pointerHoverIcon(PointerIcon.Hand)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(18.dp))
        }
    }
}
