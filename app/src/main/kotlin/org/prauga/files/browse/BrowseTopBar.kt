// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.browse

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.PvotTopBarAction
import org.prauga.files.R
import org.prauga.files.core.model.FileEntry
import org.prauga.files.selection.SelectionTopBar

@Composable
internal fun BrowseTopBar(
    state: BrowseUiState,
    compact: Boolean,
    onEvent: (BrowseEvent) -> Unit,
    onSearchIn: (String) -> Unit,
    onShare: (List<FileEntry.File>) -> Unit,
    onSelectionMore: () -> Unit,
    onNewFolder: () -> Unit,
    onOptions: () -> Unit,
) {
    if (state.selection.isNotEmpty()) {
        SelectionTopBar(
            count = state.selection.size,
            compact = compact,
            onClear = { onEvent(BrowseEvent.ClearSelection) },
            onSelectAll = { onEvent(BrowseEvent.SelectAll) },
            onShare = {
                onShare(
                    (state.content as? UiState.Success)
                        ?.data
                        .orEmpty()
                        .filterIsInstance<FileEntry.File>()
                        .filter { it.path in state.selection }
                )
            },
            onDelete = { onEvent(BrowseEvent.DeleteSelection) },
            onMore = onSelectionMore,
        )
    } else {
        FolderTopBar(state, compact, onEvent, onSearchIn, onNewFolder, onOptions)
    }
}

@Composable
private fun FolderTopBar(
    state: BrowseUiState,
    compact: Boolean,
    onEvent: (BrowseEvent) -> Unit,
    onSearchIn: (String) -> Unit,
    onNewFolder: () -> Unit,
    onOptions: () -> Unit,
) {
    PvotTopBar(
        title = state.folderName ?: stringResource(R.string.browse_root_title),
        onBack = if (state.canGoUp) ({ onEvent(BrowseEvent.Up) }) else null,
        compact = compact,
    ) {
        if (state.path != null) {
            PvotTopBarAction(
                icon =
                    painterResource(
                        if (state.favourite) R.drawable.ic_star else R.drawable.ic_star_border
                    ),
                contentDescription =
                    stringResource(
                        if (state.favourite) R.string.favourite_remove else R.string.favourite_add
                    ),
                onClick = { onEvent(BrowseEvent.ToggleFavourite) },
            )
            PvotTopBarAction(
                icon = painterResource(R.drawable.ic_search),
                contentDescription = stringResource(R.string.search_this_folder),
                onClick = { state.path?.let(onSearchIn) },
            )
            PvotTopBarAction(
                icon = painterResource(R.drawable.ic_new_folder),
                contentDescription = stringResource(R.string.new_folder),
                onClick = onNewFolder,
            )
        }
        PvotTopBarAction(
            icon = painterResource(R.drawable.ic_sort),
            contentDescription = stringResource(R.string.options_title),
            onClick = onOptions,
        )
    }
}
