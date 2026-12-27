package io.github.samolego.canta.ui.dialog.preset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.preset.CantaPresetData
import io.github.samolego.canta.data.preset.PresetAppAction
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.create_preset
import io.github.samolego.canta.generated.resources.create_preset_description
import io.github.samolego.canta.generated.resources.edit_preset
import io.github.samolego.canta.generated.resources.edit_preset_description
import io.github.samolego.canta.generated.resources.optional_description
import io.github.samolego.canta.generated.resources.preset_create_snapshot_empty
import io.github.samolego.canta.generated.resources.preset_create_snapshot_summary
import io.github.samolego.canta.generated.resources.preset_description_placeholder
import io.github.samolego.canta.generated.resources.preset_mode_disable
import io.github.samolego.canta.generated.resources.preset_mode_hide
import io.github.samolego.canta.generated.resources.preset_mode_suspend
import io.github.samolego.canta.generated.resources.preset_mode_uninstall
import io.github.samolego.canta.generated.resources.preset_name
import io.github.samolego.canta.generated.resources.preset_name_missing_error
import io.github.samolego.canta.generated.resources.preset_name_placeholder
import io.github.samolego.canta.generated.resources.preset_save_error
import io.github.samolego.canta.generated.resources.save
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.ClearFocusOnImeDismissEffect
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.PresetsViewModel
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

@Composable
private fun PresetDialog(
    title: String,
    description: String,
    initialName: String,
    initialDescription: String,
    snapshotNote: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String) -> Unit
) {
    val nameState = rememberTextFieldState(initialText = initialName)
    val descState = rememberTextFieldState(initialText = initialDescription)
    var nameTouched by rememberSaveable(initialName) { mutableStateOf(false) }
    LaunchedEffect(nameState) {
        snapshotFlow { nameState.text.toString() }
            .drop(1)
            .collect { nameTouched = true }
    }
    val nameText = nameState.text.toString()
    val nameError = nameTouched && nameText.isBlank()
    var nameFocused by remember { mutableStateOf(false) }
    var descFocused by remember { mutableStateOf(false) }
    val descFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val fieldShape = RoundedCornerShape(
        if (LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE) 16.dp else 12.dp,
    )
    ClearFocusOnImeDismissEffect(isFocused = nameFocused || descFocused)

    CantaDialog(
        onDismissRequest = onDismiss,
        title = title,
        scrollable = true,
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.cancel),
                tone = LiquidButtonTone.Neutral,
                onClick = onDismiss,
            )
            LiquidDialogButton(
                text = stringResource(Res.string.save),
                tone = LiquidButtonTone.Primary,
                enabled = nameText.isNotBlank(),
                onClick = { onConfirm(nameText.trim(), descState.text.toString().trim()) },
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (snapshotNote != null) {
                Text(
                    text = snapshotNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            OutlinedTextField(
                state = nameState,
                label = { Text(stringResource(Res.string.preset_name)) },
                placeholder = { Text(stringResource(Res.string.preset_name_placeholder)) },
                isError = nameError,
                supportingText =
                if (nameError) {
                    { Text(stringResource(Res.string.preset_name_missing_error)) }
                } else null,
                shape = fieldShape,
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                onKeyboardAction = { descFocusRequester.requestFocus() },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { nameFocused = it.isFocused },
            )

            OutlinedTextField(
                state = descState,
                label = { Text(stringResource(Res.string.optional_description)) },
                placeholder = { Text(stringResource(Res.string.preset_description_placeholder)) },
                shape = fieldShape,
                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 3),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(descFocusRequester)
                    .onFocusChanged { descFocused = it.isFocused },
            )
        }
    }
}

@Composable
fun PresetCreateDialog(
    platform: CantaPlatform,
    appListViewModel: AppListViewModel,
    presetViewModel: PresetsViewModel,
    closeDialog: () -> Unit,
) {
    val presetSaveErrorText = stringResource(Res.string.preset_save_error)
    // Snapshot every currently uninstalled or restricted app with its exact control mode.
    val currentStates = remember(appListViewModel.apps) {
        appListViewModel.apps
            .mapNotNull { app -> app.currentControlState?.let { app.packageName to it } }
            .toMap()
    }
    val modeUninstall = stringResource(Res.string.preset_mode_uninstall)
    val modeHide = stringResource(Res.string.preset_mode_hide)
    val modeDisable = stringResource(Res.string.preset_mode_disable)
    val modeSuspend = stringResource(Res.string.preset_mode_suspend)
    val snapshotParts = buildList {
        PresetAppAction.entries.forEach { action ->
            val count = currentStates.values.count { it == action }
            if (count > 0) {
                val label = when (action) {
                    PresetAppAction.UNINSTALL -> modeUninstall
                    PresetAppAction.HIDE -> modeHide
                    PresetAppAction.DISABLE -> modeDisable
                    PresetAppAction.SUSPEND -> modeSuspend
                }
                add("$label $count")
            }
        }
    }
    val snapshotNote = if (snapshotParts.isEmpty()) {
        stringResource(Res.string.preset_create_snapshot_empty)
    } else {
        stringResource(Res.string.preset_create_snapshot_summary, snapshotParts.joinToString(" · "))
    }

    PresetDialog(
        title = stringResource(Res.string.create_preset),
        description = stringResource(Res.string.create_preset_description),
        initialName = "",
        initialDescription = "",
        snapshotNote = snapshotNote,
        onDismiss = closeDialog,
        onConfirm = { name, description ->
            presetViewModel.savePreset(
                name = name,
                description = description,
                apps = currentStates.keys,
                appActions = currentStates,
                onSuccess = { closeDialog() },
                onError = { platform.showMessage(presetSaveErrorText) },
            )
        }
    )
}

@Composable
fun PresetEditDialog(
    platform: CantaPlatform,
    preset: CantaPresetData,
    presetViewModel: PresetsViewModel,
    closeDialog: () -> Unit,
) {
    val presetSaveErrorText = stringResource(Res.string.preset_save_error)
    PresetDialog(
        title = stringResource(Res.string.edit_preset),
        description = stringResource(Res.string.edit_preset_description),
        initialName = preset.name,
        initialDescription = preset.description,
        onDismiss = closeDialog,
        onConfirm = { name, description ->
            presetViewModel.updatePreset(
                oldPreset = preset,
                newName = name,
                newDescription = description,
                onSuccess = { closeDialog() },
                onError = { platform.showMessage(presetSaveErrorText) },
            )
        }
    )
}
