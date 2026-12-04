/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package androidx.tv.material3

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.launch

private class PointerHoverState {
    var hoverInteraction: HoverInteraction.Enter? = null
    var isFocused: Boolean = false
}

/**
 * Desktop pointer interaction for TV Material surfaces.
 *
 * Hover emits [HoverInteraction] so surfaces, buttons, and cards show visual hover feedback
 * **without** calling [FocusRequester.requestFocus] — which would trigger Compose's
 * BringIntoView / TV pivot scrolling and jump the viewport under a resting or moving mouse.
 * When hovering a different control while a non-text element still holds stale focus (e.g. from
 * an earlier click), stale focus is cleared so two buttons never look highlighted at once.
 */
@OptIn(ExperimentalComposeUiApi::class)
internal actual fun Modifier.pointerInteraction(
    enabled: Boolean,
    interactionSource: MutableInteractionSource,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
): Modifier = composed {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentEnabled by rememberUpdatedState(enabled)
    val scope = rememberCoroutineScope()
    val state = remember { PointerHoverState() }

    fun emitHoverEnter() {
        // Clear stale focus on another non-text control so hovering button B never leaves
        // previously-clicked button A highlighted too.
        if (!state.isFocused && !PointerFocus.isTextInputFocused) {
            runCatching { focusManager.clearFocus(force = false) }
        }
        if (state.hoverInteraction != null) return
        val enter = HoverInteraction.Enter()
        state.hoverInteraction = enter
        scope.launch { interactionSource.emit(enter) }
    }

    fun emitHoverExit() {
        val enter = state.hoverInteraction ?: return
        state.hoverInteraction = null
        scope.launch { interactionSource.emit(HoverInteraction.Exit(enter)) }
    }

    DisposableEffect(interactionSource) {
        onDispose {
            state.hoverInteraction?.let { enter ->
                state.hoverInteraction = null
                interactionSource.tryEmit(HoverInteraction.Exit(enter))
            }
        }
    }

    fun focusFromClick() {
        PointerFocus.onFocusTaken()
        runCatching { focusRequester.requestFocus() }
    }

    this.focusRequester(focusRequester)
        .onFocusChanged { state.isFocused = it.isFocused }
        .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
        .onPointerEvent(PointerEventType.Enter) {
            emitHoverEnter()
        }
        .onPointerEvent(PointerEventType.Exit) {
            emitHoverExit()
        }
        .pointerInput(interactionSource) {
            detectTapGestures(
                onPress = { offset ->
                    if (!currentEnabled) return@detectTapGestures
                    val press = PressInteraction.Press(offset)
                    interactionSource.emit(press)
                    val released = tryAwaitRelease()
                    interactionSource.emit(
                        if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press)
                    )
                },
                onTap = {
                    focusFromClick()
                    if (currentEnabled) currentOnClick?.invoke()
                },
                onLongPress = {
                    focusFromClick()
                    if (currentEnabled) currentOnLongClick?.invoke()
                },
            )
        }
}

internal actual fun Modifier.absorbPointerClicks(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            if (event.type == PointerEventType.Press || event.type == PointerEventType.Release) {
                event.changes.forEach { it.consume() }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
actual fun Modifier.pointerFocusRegion(): Modifier = composed {
    val inside = remember { booleanArrayOf(false) }
    DisposableEffect(Unit) {
        onDispose { if (inside[0]) PointerFocus.regionsUnderPointer-- }
    }
    this.onPointerEvent(PointerEventType.Enter) {
        if (!inside[0]) { inside[0] = true; PointerFocus.regionsUnderPointer++ }
    }.onPointerEvent(PointerEventType.Exit) {
        if (inside[0]) { inside[0] = false; PointerFocus.regionsUnderPointer-- }
    }
}

actual fun Modifier.textInputFocusTracking(): Modifier = composed {
    val focused = remember { booleanArrayOf(false) }
    DisposableEffect(Unit) {
        onDispose { if (focused[0]) PointerFocus.onTextInputFocusChanged(false) }
    }
    this.onFocusChanged {
        if (it.isFocused != focused[0]) {
            focused[0] = it.isFocused
            PointerFocus.onTextInputFocusChanged(it.isFocused)
        }
    }
}
