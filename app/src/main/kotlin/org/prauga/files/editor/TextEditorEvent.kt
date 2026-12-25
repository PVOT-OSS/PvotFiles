// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.editor

sealed interface TextEditorEvent {
    data class Edit(val text: String) : TextEditorEvent

    data object Undo : TextEditorEvent

    data object Redo : TextEditorEvent

    data object Save : TextEditorEvent

    data object Pause : TextEditorEvent

    data object Leave : TextEditorEvent

    data object Discard : TextEditorEvent
}
