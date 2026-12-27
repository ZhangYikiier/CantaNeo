package io.github.samolego.canta.ui.component

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Creates a modern [TextFieldState] synced bidirectionally with an external [String]
 * state, keeping cursor placement and horizontal scroll position stable across
 * recompositions and soft-keyboard resizes.
 */
@Composable
fun rememberSyncedTextFieldState(
    value: String,
    onValueChange: (String) -> Unit,
): TextFieldState {
    val state = rememberTextFieldState(initialText = value)
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .distinctUntilChanged()
            .collect { next ->
                if (next != currentValue) {
                    currentOnValueChange(next)
                }
            }
    }
    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.edit {
                replace(0, length, value)
                selection = TextRange(value.length)
            }
        }
    }
    return state
}

/**
 * Clears input focus when the soft keyboard transitions from visible to hidden.
 * IME inset reads are scoped strictly to when [isFocused] is `true`.
 */
@Composable
fun ClearFocusOnImeDismissEffect(isFocused: Boolean) {
    if (!isFocused) return
    val focusManager = LocalFocusManager.current
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    var hadImeVisible by remember { mutableStateOf(isImeVisible) }

    LaunchedEffect(isImeVisible) {
        if (isImeVisible) {
            hadImeVisible = true
        } else if (hadImeVisible) {
            hadImeVisible = false
            focusManager.clearFocus()
        }
    }
}
