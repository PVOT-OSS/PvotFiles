// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.browse

import org.prauga.files.core.model.FileEntry
import org.prauga.files.core.model.SortOrder
import org.prauga.files.core.model.ViewLayout

sealed interface BrowseEvent {
    sealed interface NavigationEvent : BrowseEvent

    sealed interface OptionEvent : BrowseEvent

    sealed interface SelectionEvent : BrowseEvent

    sealed interface ClipboardEvent : BrowseEvent

    sealed interface FavouriteEvent : BrowseEvent

    data class Open(val directory: FileEntry.Directory) : NavigationEvent

    data object Up : NavigationEvent

    data object Retry : NavigationEvent

    data class SetSortOrder(val order: SortOrder) : OptionEvent

    data class SetLayout(val layout: ViewLayout) : OptionEvent

    data class SetShowHidden(val show: Boolean) : OptionEvent

    data class CreateFolder(val name: String) : BrowseEvent

    data class Rename(val path: String, val newName: String) : BrowseEvent

    data class Delete(val path: String) : BrowseEvent

    data class Restore(val trashIds: List<String>) : BrowseEvent

    data class ToggleSelection(val path: String) : SelectionEvent

    data object SelectAll : SelectionEvent

    data object ClearSelection : SelectionEvent

    data object CopySelection : SelectionEvent

    data object MoveSelection : SelectionEvent

    data object DeleteSelection : SelectionEvent

    data class Compress(val paths: List<String>) : BrowseEvent

    data object CompressSelection : SelectionEvent

    data class Extract(val path: String) : BrowseEvent

    data class ToggleFavouriteOf(val path: String) : FavouriteEvent

    data class MoveToSafe(val paths: List<String>) : BrowseEvent

    data object MoveSelectionToSafe : SelectionEvent

    data class Copy(val path: String) : ClipboardEvent

    data class Move(val path: String) : ClipboardEvent

    data object Paste : ClipboardEvent

    data object ClearClipboard : ClipboardEvent

    data class GoTo(val path: String) : NavigationEvent

    data object ToggleFavourite : FavouriteEvent
}
