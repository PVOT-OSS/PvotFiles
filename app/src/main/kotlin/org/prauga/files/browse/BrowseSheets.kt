// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.browse

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotDialog
import com.prauga.pvot.designsystem.components.PvotDialogAction
import java.io.File
import org.prauga.files.R
import org.prauga.files.common.FileActionsSheet
import org.prauga.files.common.FileLauncher
import org.prauga.files.common.NameDialog
import org.prauga.files.core.model.FileEntry
import org.prauga.files.info.InfoSheet
import org.prauga.files.tags.TagPickerSheet

@Composable
internal fun BrowseSheets(
    state: BrowseUiState,
    launcher: FileLauncher,
    snackbar: SnackbarHostState,
    actionsPath: String?,
    optionsVisible: Boolean,
    newFolderVisible: Boolean,
    selectionVisible: Boolean,
    onEvent: (BrowseEvent) -> Unit,
    onDismissActions: () -> Unit,
    onDismissOptions: () -> Unit,
    onDismissNewFolder: () -> Unit,
    onDismissSelection: () -> Unit,
) {
    val entries = (state.content as? UiState.Success)?.data.orEmpty()
    var renamePath by rememberSaveable { mutableStateOf<String?>(null) }
    var tagsPath by rememberSaveable { mutableStateOf<String?>(null) }
    var infoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var tagSelection by rememberSaveable { mutableStateOf(false) }
    val actionsEntry = entries.firstOrNull { it.path == actionsPath }
    ViewOptionsSheet(
        visible = optionsVisible,
        options = state.options,
        onDismiss = onDismissOptions,
        onEvent = onEvent,
    )
    FileActionsSheet(
        actionsEntry,
        launcher,
        onDismiss = onDismissActions,
        onRename = { renamePath = it.path },
        onDelete = { onEvent(BrowseEvent.Delete(it.path)) },
        onCopy = { onEvent(BrowseEvent.Copy(it.path)) },
        onMove = { onEvent(BrowseEvent.Move(it.path)) },
        onTags = { tagsPath = it.path },
        onInfo = { infoPath = it.path },
        onCompress = { onEvent(BrowseEvent.Compress(listOf(it.path))) },
        onExtract = { onEvent(BrowseEvent.Extract(it.path)) },
        onMoveToSafe = { onEvent(BrowseEvent.MoveToSafe(listOf(it.path))) },
        isFavourite = actionsEntry?.path in state.favourites,
        onToggleFavourite = { onEvent(BrowseEvent.ToggleFavouriteOf(it.path)) },
    )
    InfoSheet(path = infoPath, onDismiss = { infoPath = null })
    TagPickerSheet(
        paths = if (tagSelection) state.selection.toList() else listOfNotNull(tagsPath),
        title = if (tagSelection) null else tagsPath?.let { File(it).name },
        snackbar = snackbar,
        onDismiss = {
            tagsPath = null
            tagSelection = false
        },
    )
    SelectionSheet(
        visible = selectionVisible,
        singleSelection = state.selection.singleOrNull(),
        count = state.selection.size,
        onDismiss = onDismissSelection,
        onEvent = onEvent,
        onTags = { tagSelection = true },
        onInfo = { infoPath = it },
    )
    RenameDialogs(
        entry = entries.firstOrNull { it.path == renamePath },
        onEvent = onEvent,
        onDone = { renamePath = null },
    )
    NewFolderDialog(newFolderVisible, onDismissNewFolder, onEvent)
}

@Composable
private fun SelectionSheet(
    visible: Boolean,
    singleSelection: String?,
    count: Int,
    onDismiss: () -> Unit,
    onEvent: (BrowseEvent) -> Unit,
    onTags: () -> Unit,
    onInfo: (String) -> Unit,
) {
    SelectionActionsSheet(
        visible = visible,
        count = count,
        onDismiss = onDismiss,
        onCopy = { onEvent(BrowseEvent.CopySelection) },
        onMove = { onEvent(BrowseEvent.MoveSelection) },
        onTags = onTags,
        onCompress = { onEvent(BrowseEvent.CompressSelection) },
        onMoveToSafe = { onEvent(BrowseEvent.MoveSelectionToSafe) },
        onInfo =
            singleSelection?.let { only ->
                {
                    onEvent(BrowseEvent.ClearSelection)
                    onInfo(only)
                }
            },
    )
}

@Composable
private fun RenameDialogs(entry: FileEntry?, onEvent: (BrowseEvent) -> Unit, onDone: () -> Unit) {
    var pendingRename by rememberSaveable { mutableStateOf<List<String>?>(null) }
    NameDialog(
        visible = entry != null,
        title = stringResource(R.string.rename_title),
        confirmLabel = stringResource(R.string.action_rename),
        initialName = entry?.name.orEmpty(),
        onConfirm = { name ->
            entry?.let {
                if (it is FileEntry.File && extensionOf(it.name) != extensionOf(name)) {
                    pendingRename = listOf(it.path, name)
                } else {
                    onEvent(BrowseEvent.Rename(it.path, name))
                }
            }
            onDone()
        },
        onDismiss = onDone,
    )
    val pending = pendingRename
    PvotDialog(
        visible = pending != null,
        onDismissRequest = { pendingRename = null },
        title = stringResource(R.string.rename_extension_title),
        message =
            stringResource(
                R.string.rename_extension_message,
                pending?.let { extensionOf(File(it[0]).name) }.orEmpty().ifEmpty { "—" },
                pending?.let { extensionOf(it[1]) }.orEmpty().ifEmpty { "—" },
            ),
    ) {
        PvotDialogAction(
            label = stringResource(R.string.action_rename),
            onClick = {
                pending?.let { onEvent(BrowseEvent.Rename(it[0], it[1])) }
                pendingRename = null
            },
        )
    }
}

@Composable
private fun NewFolderDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onEvent: (BrowseEvent) -> Unit,
) {
    NameDialog(
        visible = visible,
        title = stringResource(R.string.new_folder),
        confirmLabel = stringResource(R.string.create),
        initialName = "",
        onConfirm = {
            onDismiss()
            onEvent(BrowseEvent.CreateFolder(it))
        },
        onDismiss = onDismiss,
    )
}

private fun extensionOf(name: String): String = name.substringAfterLast('.', "").lowercase()
