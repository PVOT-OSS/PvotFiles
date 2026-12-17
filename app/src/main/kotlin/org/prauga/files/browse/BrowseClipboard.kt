// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.browse

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.prauga.files.core.model.TransferKind
import org.prauga.files.transfer.TransferQueue

internal class BrowseClipboard(
    private val savedStateHandle: SavedStateHandle,
    private val transfers: TransferQueue,
    scope: CoroutineScope,
) {
    private val paths = savedStateHandle.getStateFlow<List<String>>(KEY_CLIP_PATHS, emptyList())
    private val kind = savedStateHandle.getStateFlow<String?>(KEY_CLIP_KIND, null)
    val state: StateFlow<Clipboard?> =
        combine(paths, kind) { paths, kind ->
                TransferKind.entries
                    .firstOrNull { it.name == kind }
                    ?.takeIf { paths.isNotEmpty() }
                    ?.let { Clipboard(paths, it) }
            }
            .stateIn(scope, SharingStarted.Eagerly, null)

    fun onEvent(event: BrowseEvent.ClipboardEvent, destination: String?) {
        when (event) {
            is BrowseEvent.Copy -> set(listOf(event.path), TransferKind.Copy)
            is BrowseEvent.Move -> set(listOf(event.path), TransferKind.Move)
            BrowseEvent.Paste -> paste(destination)
            BrowseEvent.ClearClipboard -> set(emptyList(), null)
        }
    }

    fun set(paths: List<String>, kind: TransferKind?) {
        savedStateHandle[KEY_CLIP_PATHS] = paths
        savedStateHandle[KEY_CLIP_KIND] = kind?.name
    }

    private fun paste(destination: String?) {
        val folder = destination ?: return
        val pending = state.value ?: return
        transfers.start(pending.paths, folder, pending.kind)
        set(emptyList(), null)
    }

    private companion object {
        const val KEY_CLIP_PATHS = "clipboard_paths"
        const val KEY_CLIP_KIND = "clipboard_kind"
    }
}
