// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.editor

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.PvotLoadingContent
import com.prauga.pvot.designsystem.components.PvotDialog
import com.prauga.pvot.designsystem.components.PvotDialogAction
import com.prauga.pvot.designsystem.components.PvotDialogActionStyle
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.PvotTopBarAction
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.files.R

@Composable
fun TextEditorScreen(
    onClose: (changed: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TextEditorViewModel = hiltViewModel(),
) {
    val load by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var cannotSave by remember { mutableStateOf(false) }
    val close by rememberUpdatedState(onClose)
    val saved = stringResource(R.string.editor_saved)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                TextEditorEffect.Saved -> snackbar.showSnackbar(saved)
                TextEditorEffect.CannotSave -> cannotSave = true
                is TextEditorEffect.Close -> close(effect.changed)
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onEvent(TextEditorEvent.Pause) }
    BackHandler { viewModel.onEvent(TextEditorEvent.Leave) }

    when (val current = load) {
        TextEditorLoad.Loading ->
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                PvotLoadingContent()
            }
        TextEditorLoad.TooLarge -> Unreadable(R.string.editor_too_large, onClose)
        TextEditorLoad.NotText -> Unreadable(R.string.editor_not_text, onClose)
        TextEditorLoad.Failed -> Unreadable(R.string.editor_failed, onClose)
        is TextEditorLoad.Ready ->
            EditorContent(current.editor, viewModel::onEvent, snackbar, modifier)
    }
    if (cannotSave) {
        CannotSaveDialog(
            onDiscard = {
                cannotSave = false
                viewModel.onEvent(TextEditorEvent.Discard)
            },
            onDismiss = { cannotSave = false },
        )
    }
}

@Composable
private fun EditorContent(
    editor: TextEditorUiState,
    onEvent: (TextEditorEvent) -> Unit,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    PvotScreenScaffold(
        modifier = modifier,
        topBar = {
            PvotTopBar(
                title = editor.name,
                onBack = { onEvent(TextEditorEvent.Leave) },
                compact = true,
            ) {
                PvotTopBarAction(
                    icon = painterResource(R.drawable.ic_undo),
                    contentDescription = stringResource(R.string.editor_undo),
                    enabled = editor.canUndo,
                    onClick = { onEvent(TextEditorEvent.Undo) },
                )
                PvotTopBarAction(
                    icon = painterResource(R.drawable.ic_redo),
                    contentDescription = stringResource(R.string.editor_redo),
                    enabled = editor.canRedo,
                    onClick = { onEvent(TextEditorEvent.Redo) },
                )
                PvotTopBarAction(
                    icon = painterResource(R.drawable.ic_save),
                    contentDescription = stringResource(R.string.editor_save),
                    enabled = editor.dirty && !editor.saving,
                    onClick = { onEvent(TextEditorEvent.Save) },
                )
            }
        },
        snackbarHost = { PvotSnackbarHost(snackbar) },
    ) { padding ->
        EditorField(editor, onEvent, padding.calculateTopPadding())
    }
}

@Composable
private fun EditorField(editor: TextEditorUiState, onEvent: (TextEditorEvent) -> Unit, top: Dp) {
    val style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (editor.text.isEmpty()) focus.requestFocus() }
    BasicTextField(
        value = editor.text,
        onValueChange = { onEvent(TextEditorEvent.Edit(it)) },
        modifier =
            Modifier.fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(top = top)
                .padding(PvotSpacing.L)
                .focusRequester(focus),
        textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
            ),
        decorationBox = { field ->
            Box {
                if (editor.text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.editor_placeholder),
                        style = style,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                field()
            }
        },
    )
}

@Composable
private fun Unreadable(@StringRes message: Int, onClose: (Boolean) -> Unit) {
    Box(Modifier.fillMaxSize().padding(PvotSpacing.L), contentAlignment = Alignment.Center) {
        PvotEmptyContent(
            message = stringResource(message),
            actionLabel = stringResource(R.string.editor_close),
            onAction = { onClose(false) },
        )
    }
}

@Composable
private fun CannotSaveDialog(onDiscard: () -> Unit, onDismiss: () -> Unit) {
    PvotDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.editor_cannot_save_title),
        message = stringResource(R.string.editor_cannot_save_message),
    ) {
        PvotDialogAction(
            label = stringResource(R.string.editor_keep_editing),
            style = PvotDialogActionStyle.Primary,
            onClick = onDismiss,
        )
        PvotDialogAction(
            label = stringResource(R.string.editor_discard),
            style = PvotDialogActionStyle.Destructive,
            onClick = onDiscard,
        )
    }
}
