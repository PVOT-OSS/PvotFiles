// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.browse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.PvotErrorContent
import com.prauga.pvot.coreui.PvotLoadingContent
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotScreen
import com.prauga.pvot.designsystem.components.PvotScreenDefaults
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import com.prauga.pvot.designsystem.navigation.rememberPvotTopBarCompact
import com.prauga.pvot.designsystem.theme.PvotSpacing
import kotlinx.coroutines.flow.Flow
import org.prauga.files.R
import org.prauga.files.common.CenteredContent
import org.prauga.files.common.FileEntryRow
import org.prauga.files.common.FileEntryTile
import org.prauga.files.common.rememberFileLauncher
import org.prauga.files.common.rememberGridTopBarCompact
import org.prauga.files.core.model.FileEntry
import org.prauga.files.core.model.ViewLayout

@Composable
fun BrowseScreen(
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    openPath: String? = null,
    onConsumeOpenPath: () -> Unit = {},
    onSearchIn: (String) -> Unit = {},
    viewModel: BrowseViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler(enabled = state.canGoUp) { viewModel.onEvent(BrowseEvent.Up) }
    BackHandler(enabled = state.selection.isNotEmpty()) {
        viewModel.onEvent(BrowseEvent.ClearSelection)
    }
    LaunchedEffect(openPath) {
        if (openPath != null) {
            viewModel.onEvent(BrowseEvent.GoTo(openPath))
            onConsumeOpenPath()
        }
    }
    BrowseContent(state, viewModel.effects, viewModel::onEvent, bottomBar, onSearchIn, modifier)
}

@Composable
private fun BrowseContent(
    state: BrowseUiState,
    effects: Flow<BrowseEffect>,
    onEvent: (BrowseEvent) -> Unit,
    bottomBar: @Composable () -> Unit,
    onSearchIn: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var optionsVisible by rememberSaveable { mutableStateOf(false) }
    val listState = rememberSaveable(state.path, saver = LazyListState.Saver) { LazyListState() }
    val gridState = rememberSaveable(state.path, saver = LazyGridState.Saver) { LazyGridState() }
    val compact = rememberCompact(state.options.layout, listState, gridState)
    val snackbar = remember { SnackbarHostState() }
    val launcher = rememberFileLauncher(snackbar)
    var newFolderVisible by rememberSaveable { mutableStateOf(false) }
    val paste = rememberPasteAction(onEvent)
    BrowseEffects(effects, snackbar, onEvent)
    var actionsPath by rememberSaveable { mutableStateOf<String?>(null) }
    var selectionSheet by rememberSaveable { mutableStateOf(false) }
    PvotScreenScaffold(
        modifier = modifier,
        topBar = {
            BrowseTopBar(
                state = state,
                compact = compact,
                onEvent = onEvent,
                onSearchIn = onSearchIn,
                onShare = launcher::shareAll,
                onSelectionMore = { selectionSheet = true },
                onNewFolder = { newFolderVisible = true },
                onOptions = { optionsVisible = true },
            )
        },
        bottomBar = bottomBar,
        snackbarHost = { PvotSnackbarHost(snackbar) },
        floatingAction = { ClipboardBar(state, onPaste = paste, onEvent = onEvent) },
        overlay = {
            BrowseSheets(
                state = state,
                launcher = launcher,
                snackbar = snackbar,
                actionsPath = actionsPath,
                optionsVisible = optionsVisible,
                newFolderVisible = newFolderVisible,
                selectionVisible = selectionSheet,
                onEvent = onEvent,
                onDismissActions = { actionsPath = null },
                onDismissOptions = { optionsVisible = false },
                onDismissNewFolder = { newFolderVisible = false },
                onDismissSelection = { selectionSheet = false },
            )
        },
    ) { padding ->
        BrowseBody(
            state = state,
            padding = padding,
            listState = listState,
            gridState = gridState,
            onEvent = onEvent,
            onOpenFile = launcher::open,
            onMore = { actionsPath = it.path },
        )
    }
}

@Composable
private fun rememberCompact(
    layout: ViewLayout,
    listState: LazyListState,
    gridState: LazyGridState,
): Boolean {
    val listCompact = rememberPvotTopBarCompact(listState)
    val gridCompact = rememberGridTopBarCompact(gridState)
    return when (layout) {
        ViewLayout.List -> listCompact
        ViewLayout.Grid -> gridCompact
    }
}

@Composable
private fun ClipboardBar(
    state: BrowseUiState,
    onPaste: () -> Unit,
    onEvent: (BrowseEvent) -> Unit,
) {
    state.clipboard?.let { clipboard ->
        PasteBar(
            clipboard = clipboard,
            canPaste = state.path != null,
            onPaste = onPaste,
            onCancel = { onEvent(BrowseEvent.ClearClipboard) },
        )
    }
}

@Composable
private fun BrowseBody(
    state: BrowseUiState,
    padding: PaddingValues,
    listState: LazyListState,
    gridState: LazyGridState,
    onEvent: (BrowseEvent) -> Unit,
    onOpenFile: (FileEntry.File) -> Unit,
    onMore: (FileEntry) -> Unit,
) {
    val selecting = state.selection.isNotEmpty()
    val onLongClick: (FileEntry) -> Unit = { onEvent(BrowseEvent.ToggleSelection(it.path)) }
    val onClick: (FileEntry) -> Unit = { entry ->
        when {
            selecting -> onEvent(BrowseEvent.ToggleSelection(entry.path))
            entry is FileEntry.Directory -> onEvent(BrowseEvent.Open(entry))
            entry is FileEntry.File -> onOpenFile(entry)
        }
    }
    when (val content = state.content) {
        UiState.Loading -> CenteredContent(padding) { PvotLoadingContent() }
        is UiState.Error ->
            CenteredContent(padding) {
                PvotErrorContent(
                    title = stringResource(R.string.browse_error_title),
                    message = stringResource(R.string.browse_error_message),
                    onRetry = { onEvent(BrowseEvent.Retry) },
                )
            }
        is UiState.Success ->
            if (content.data.isEmpty()) {
                CenteredContent(padding) { PvotEmptyContent(stringResource(R.string.browse_empty)) }
            } else {
                when (state.options.layout) {
                    ViewLayout.List ->
                        EntryList(
                            content.data,
                            listState,
                            padding,
                            state.selection,
                            onClick,
                            onLongClick,
                            onMore,
                        )
                    ViewLayout.Grid ->
                        EntryGrid(
                            content.data,
                            gridState,
                            padding,
                            state.selection,
                            onClick,
                            onLongClick,
                        )
                }
            }
    }
}

@Suppress("UnstableCollections") // Strong skipping compares these collections by instance.
@Composable
private fun EntryList(
    entries: List<FileEntry>,
    state: LazyListState,
    padding: PaddingValues,
    selection: Set<String>,
    onClick: (FileEntry) -> Unit,
    onLongClick: (FileEntry) -> Unit,
    onMore: (FileEntry) -> Unit,
) {
    PvotScreen(
        modifier = Modifier.fillMaxSize(),
        state = state,
        contentPadding = PvotScreenDefaults.contentPadding(top = padding.calculateTopPadding()),
    ) {
        items(entries, key = { it.path }) { entry ->
            FileEntryRow(
                entry,
                onClick,
                onLongClick,
                Modifier.fillMaxWidth(),
                selected = entry.path in selection,
                onMore = if (selection.isEmpty()) onMore else null,
            )
        }
    }
}

@Suppress("UnstableCollections") // Strong skipping compares these collections by instance.
@Composable
private fun EntryGrid(
    entries: List<FileEntry>,
    state: LazyGridState,
    padding: PaddingValues,
    selection: Set<String>,
    onClick: (FileEntry) -> Unit,
    onLongClick: (FileEntry) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(GridCellMinWidth),
        modifier = Modifier.fillMaxSize(),
        state = state,
        contentPadding = PvotScreenDefaults.contentPadding(top = padding.calculateTopPadding()),
        verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
        horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S),
    ) {
        items(entries, key = { it.path }) { entry ->
            FileEntryTile(entry, onClick, onLongClick, selected = entry.path in selection)
        }
    }
}

private val GridCellMinWidth = 104.dp
