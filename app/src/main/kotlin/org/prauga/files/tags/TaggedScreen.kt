// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.tags

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.PvotLoadingContent
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotDialog
import com.prauga.pvot.designsystem.components.PvotDialogAction
import com.prauga.pvot.designsystem.components.PvotDialogActionStyle
import com.prauga.pvot.designsystem.components.PvotScreen
import com.prauga.pvot.designsystem.components.PvotScreenDefaults
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.PvotTopBarAction
import com.prauga.pvot.designsystem.navigation.rememberPvotTopBarCompact
import org.prauga.files.R
import org.prauga.files.common.CenteredContent
import org.prauga.files.common.FileEntryRow
import org.prauga.files.common.rememberFileLauncher
import org.prauga.files.core.model.FileEntry
import org.prauga.files.info.EntryActionsSheets
import org.prauga.files.selection.BatchOverlay
import org.prauga.files.selection.BatchSelection
import org.prauga.files.selection.BatchTopBar
import org.prauga.files.selection.rememberBatchSelection

@Composable
fun TaggedScreen(
    tagName: String,
    onBack: () -> Unit,
    onOpenFolder: (String) -> Unit,
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TaggedViewModel =
        hiltViewModel<TaggedViewModel, TaggedViewModel.Factory>(key = "tag:$tagName") {
            it.create(tagName)
        },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler(onBack = onBack)
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(TaggedEvent.Refresh)
        onPauseOrDispose {}
    }
    val snackbar = remember { SnackbarHostState() }
    val launcher = rememberFileLauncher(snackbar)
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var actionsPath by rememberSaveable { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val batch =
        rememberBatchSelection((state as? UiState.Success)?.data.orEmpty(), launcher, snackbar) {
            viewModel.onEvent(TaggedEvent.Refresh)
        }
    BackHandler(enabled = batch.active) { batch.clear() }
    PvotScreenScaffold(
        modifier = modifier,
        topBar = {
            TaggedTopBar(tagName, batch, listState, onBack, onDelete = { confirmDelete = true })
        },
        bottomBar = bottomBar,
        snackbarHost = { PvotSnackbarHost(snackbar) },
        overlay = {
            EntryActionsSheets(
                (state as? UiState.Success)?.data?.firstOrNull { it.path == actionsPath },
                launcher,
                onDismiss = { actionsPath = null },
            )
            BatchOverlay(batch)
            DeleteTagDialog(
                visible = confirmDelete,
                tagName = tagName,
                onDismiss = { confirmDelete = false },
                onConfirm = {
                    confirmDelete = false
                    viewModel.onEvent(TaggedEvent.DeleteTag)
                    onBack()
                },
            )
        },
    ) { padding ->
        TaggedContent(
            state = state,
            padding = padding,
            listState = listState,
            batch = batch,
            onOpenFolder = onOpenFolder,
            onOpenFile = launcher::open,
            onMore = { actionsPath = it.path },
        )
    }
}

@Composable
private fun TaggedTopBar(
    tagName: String,
    batch: BatchSelection,
    listState: LazyListState,
    onBack: () -> Unit,
    onDelete: () -> Unit,
) {
    if (batch.active) {
        BatchTopBar(batch, rememberPvotTopBarCompact(listState))
    } else {
        PvotTopBar(
            title = tagName,
            onBack = onBack,
            compact = rememberPvotTopBarCompact(listState),
        ) {
            PvotTopBarAction(
                icon = painterResource(R.drawable.ic_delete),
                contentDescription = stringResource(R.string.tag_delete),
                onClick = onDelete,
            )
        }
    }
}

@Composable
private fun DeleteTagDialog(
    visible: Boolean,
    tagName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    PvotDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.tag_delete_title, tagName),
        message = stringResource(R.string.tag_delete_message),
        destructive = true,
    ) {
        PvotDialogAction(
            label = stringResource(R.string.tag_delete),
            onClick = onConfirm,
            style = PvotDialogActionStyle.Destructive,
        )
        PvotDialogAction(label = stringResource(R.string.cancel), onClick = onDismiss)
    }
}

@Composable
private fun TaggedContent(
    state: UiState<List<FileEntry>>,
    padding: PaddingValues,
    listState: LazyListState,
    batch: BatchSelection,
    onOpenFolder: (String) -> Unit,
    onOpenFile: (FileEntry.File) -> Unit,
    onMore: (FileEntry) -> Unit,
) {
    when (state) {
        UiState.Loading,
        is UiState.Error -> CenteredContent(padding) { PvotLoadingContent() }
        is UiState.Success ->
            if (state.data.isEmpty()) {
                CenteredContent(padding) { PvotEmptyContent(stringResource(R.string.tag_empty)) }
            } else {
                PvotScreen(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding =
                        PvotScreenDefaults.contentPadding(top = padding.calculateTopPadding()),
                ) {
                    items(state.data, key = FileEntry::path) { entry ->
                        FileEntryRow(
                            entry,
                            onClick = {
                                when {
                                    batch.active -> batch.toggle(it.path)
                                    it is FileEntry.Directory -> onOpenFolder(it.path)
                                    it is FileEntry.File -> onOpenFile(it)
                                }
                            },
                            onLongClick = { batch.toggle(it.path) },
                            modifier = Modifier.fillMaxWidth(),
                            selected = entry.path in batch.selected,
                            onMore = if (batch.active) null else onMore,
                        )
                    }
                }
            }
    }
}
