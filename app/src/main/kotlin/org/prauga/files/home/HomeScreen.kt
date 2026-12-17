// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.home

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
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
import com.prauga.pvot.coreui.PvotErrorContent
import com.prauga.pvot.coreui.PvotLoadingContent
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotScreen
import com.prauga.pvot.designsystem.components.PvotScreenDefaults
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotPreferenceRow
import com.prauga.pvot.designsystem.components.list.PvotRowChevron
import com.prauga.pvot.designsystem.components.list.PvotRowIconStyle
import com.prauga.pvot.designsystem.components.progress.PvotProportionBarColors
import com.prauga.pvot.designsystem.components.progress.PvotProportionBarDefaults
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.PvotTopBarAction
import com.prauga.pvot.designsystem.navigation.rememberPvotTopBarCompact
import java.io.File
import org.prauga.files.R
import org.prauga.files.common.FileEntryRow
import org.prauga.files.common.FileKindIcon
import org.prauga.files.common.TagDot
import org.prauga.files.common.rememberFileLauncher
import org.prauga.files.core.model.FileCategory
import org.prauga.files.core.model.FileEntry
import org.prauga.files.core.model.SavedLocation
import org.prauga.files.core.model.StorageUsage
import org.prauga.files.core.model.Tag
import org.prauga.files.core.model.Volume
import org.prauga.files.info.EntryActionsSheets
import org.prauga.files.selection.BatchOverlay
import org.prauga.files.selection.BatchSelection
import org.prauga.files.selection.BatchTopBar
import org.prauga.files.selection.rememberBatchSelection

@Composable
fun HomeScreen(
    onOpenDevice: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSafe: () -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLocation: (SavedLocation) -> Unit,
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val favourites by viewModel.favouriteFolders.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val volumes by viewModel.removableVolumes.collectAsStateWithLifecycle()
    val locations by viewModel.savedLocations.collectAsStateWithLifecycle()
    val pickFolder =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) viewModel.onEvent(HomeEvent.AddLocation(uri.toString()))
        }
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(HomeEvent.Refresh)
        onPauseOrDispose {}
    }
    HomeContent(
        state,
        recent = recent,
        favourites = favourites,
        tags = tags,
        volumes = volumes,
        locations = locations,
        downloadsPath = viewModel.downloadsPath,
        onEvent = viewModel::onEvent,
        onOpenDevice = onOpenDevice,
        onOpenFolder = onOpenFolder,
        onOpenCategory = onOpenCategory,
        onOpenTrash = onOpenTrash,
        onOpenSafe = onOpenSafe,
        onOpenTag = onOpenTag,
        onOpenSettings = onOpenSettings,
        onOpenLocation = onOpenLocation,
        onAddLocation = { pickFolder.launch(null) },
        bottomBar = bottomBar,
        modifier = modifier,
    )
}

@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
private fun HomeContent(
    state: UiState<StorageUsage>,
    recent: List<FileEntry.File>,
    favourites: List<Favourite>,
    tags: List<Tag>,
    volumes: List<Volume>,
    locations: List<SavedLocation>,
    downloadsPath: String?,
    onEvent: (HomeEvent) -> Unit,
    onOpenDevice: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSafe: () -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLocation: (SavedLocation) -> Unit,
    onAddLocation: () -> Unit,
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val barColors = PvotProportionBarDefaults.tonalColors()
    val listState = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    val launcher = rememberFileLauncher(snackbar)
    val batch = rememberBatchSelection(recent, launcher, snackbar) { onEvent(HomeEvent.Refresh) }
    BackHandler(enabled = batch.active) { batch.clear() }
    var actionsPath by rememberSaveable { mutableStateOf<String?>(null) }
    val compact = rememberPvotTopBarCompact(listState)
    PvotScreenScaffold(
        modifier = modifier,
        topBar = { HomeTopBar(batch, compact, onOpenSettings) },
        bottomBar = bottomBar,
        snackbarHost = { PvotSnackbarHost(snackbar) },
        overlay = {
            EntryActionsSheets(
                recent.firstOrNull { it.path == actionsPath },
                launcher,
                onDismiss = { actionsPath = null },
            )
            BatchOverlay(batch)
        },
    ) { padding ->
        PvotScreen(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PvotScreenDefaults.contentPadding(top = padding.calculateTopPadding()),
        ) {
            storageSection(state, barColors, onOpenCategory) { onEvent(HomeEvent.Refresh) }
            if (favourites.isNotEmpty()) favouritesSection(favourites, onOpenFolder, launcher::open)
            item {
                LocationsGroup(
                    downloadsPath = downloadsPath,
                    volumes = volumes,
                    locations = locations,
                    onOpenDevice = onOpenDevice,
                    onOpenFolder = onOpenFolder,
                    onOpenLocation = onOpenLocation,
                    onAddLocation = onAddLocation,
                    onOpenTrash = onOpenTrash,
                    onOpenSafe = onOpenSafe,
                )
            }
            if (tags.isNotEmpty()) tagsSection(tags, onOpenTag)
            if (recent.isNotEmpty()) {
                recentSection(recent, batch, launcher::open) { actionsPath = it.path }
            }
        }
    }
}

@Composable
private fun HomeTopBar(batch: BatchSelection, compact: Boolean, onOpenSettings: () -> Unit) {
    if (batch.active) {
        BatchTopBar(batch, compact)
    } else {
        PvotTopBar(title = stringResource(R.string.home_title), compact = compact) {
            PvotTopBarAction(
                icon = painterResource(R.drawable.ic_settings),
                contentDescription = stringResource(R.string.settings_title),
                onClick = onOpenSettings,
            )
        }
    }
}

private fun LazyListScope.storageSection(
    state: UiState<StorageUsage>,
    barColors: PvotProportionBarColors,
    onOpenCategory: (FileCategory) -> Unit,
    onRetry: () -> Unit,
) {
    when (state) {
        UiState.Loading -> item { PvotLoadingContent() }
        is UiState.Error ->
            item {
                PvotErrorContent(
                    title = stringResource(R.string.home_error_title),
                    message = stringResource(R.string.home_error_message),
                    onRetry = onRetry,
                )
            }
        is UiState.Success -> {
            item { StorageCard(state.data, barColors, Modifier.fillMaxWidth()) }
            item {
                PvotListGroup(Modifier.fillMaxWidth()) {
                    state.data.categories.forEachIndexed { index, usage ->
                        item {
                            CategoryRow(
                                usage = usage,
                                totalBytes = state.data.totalBytes,
                                color =
                                    barColors.segmentColors[index % barColors.segmentColors.size],
                                trackColor = barColors.trackColor,
                                onClick = { onOpenCategory(usage.category) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.favouritesSection(
    favourites: List<Favourite>,
    onOpenFolder: (String) -> Unit,
    onOpenFile: (FileEntry.File) -> Unit,
) {
    item {
        PvotListGroup(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.home_favourites),
        ) {
            favourites.forEach { favourite ->
                item {
                    PvotPreferenceRow(
                        title = File(favourite.path).name,
                        onClick = {
                            if (favourite.isDirectory) {
                                onOpenFolder(favourite.path)
                            } else {
                                val file = File(favourite.path)
                                onOpenFile(FileEntry.File(file.path, file.name, 0L, sizeBytes = 0L))
                            }
                        },
                        icon = {
                            if (favourite.isDirectory) {
                                Icon(
                                    painterResource(R.drawable.ic_folder),
                                    contentDescription = null,
                                )
                            } else {
                                FileKindIcon(favourite.path)
                            }
                        },
                        iconStyle = PvotRowIconStyle.Plain,
                        chevron = PvotRowChevron.Arrow,
                    )
                }
            }
        }
    }
}

@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
private fun LocationsGroup(
    downloadsPath: String?,
    volumes: List<Volume>,
    locations: List<SavedLocation>,
    onOpenDevice: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenLocation: (SavedLocation) -> Unit,
    onAddLocation: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSafe: () -> Unit,
) {
    PvotListGroup(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.home_locations),
    ) {
        item {
            PlaceRow(stringResource(R.string.browse_root_title), R.drawable.ic_folder, onOpenDevice)
        }
        if (downloadsPath != null) {
            item {
                PlaceRow(stringResource(R.string.home_downloads), R.drawable.ic_download) {
                    onOpenFolder(downloadsPath)
                }
            }
        }
        volumes.forEach { volume ->
            item { PlaceRow(volume.label, R.drawable.ic_sd_card) { onOpenFolder(volume.path) } }
        }
        locations.forEach { location ->
            item { PlaceRow(location.label, R.drawable.ic_cloud) { onOpenLocation(location) } }
        }
        item {
            PvotPreferenceRow(
                title = stringResource(R.string.location_add),
                onClick = onAddLocation,
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                iconStyle = PvotRowIconStyle.Plain,
                showChevron = false,
            )
        }
        item { PlaceRow(stringResource(R.string.trash_title), R.drawable.ic_delete, onOpenTrash) }
        item { PlaceRow(stringResource(R.string.safe_title), R.drawable.ic_lock, onOpenSafe) }
    }
}

@Composable
private fun PlaceRow(title: String, @DrawableRes icon: Int, onClick: () -> Unit) {
    PvotPreferenceRow(
        title = title,
        onClick = onClick,
        icon = { Icon(painterResource(icon), contentDescription = null) },
        iconStyle = PvotRowIconStyle.Plain,
        chevron = PvotRowChevron.Arrow,
    )
}

private fun LazyListScope.tagsSection(tags: List<Tag>, onOpenTag: (String) -> Unit) {
    item {
        PvotListGroup(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.home_tags),
        ) {
            tags.forEach { tag ->
                item {
                    PvotPreferenceRow(
                        title = tag.name,
                        onClick = { onOpenTag(tag.name) },
                        icon = { TagDot(tag.color) },
                        iconStyle = PvotRowIconStyle.Plain,
                        chevron = PvotRowChevron.Arrow,
                    )
                }
            }
        }
    }
}

private fun LazyListScope.recentSection(
    recent: List<FileEntry.File>,
    batch: BatchSelection,
    onOpen: (FileEntry.File) -> Unit,
    onMore: (FileEntry) -> Unit,
) {
    item {
        PvotListGroup(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.home_recent),
        ) {
            recent.forEach { file ->
                item {
                    FileEntryRow(
                        file,
                        onClick = { if (batch.active) batch.toggle(file.path) else onOpen(file) },
                        onLongClick = { batch.toggle(it.path) },
                        modifier = Modifier.fillMaxWidth(),
                        selected = file.path in batch.selected,
                        onMore = if (batch.active) null else onMore,
                    )
                }
            }
        }
    }
}
