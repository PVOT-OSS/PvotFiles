// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.editor

sealed interface TextEditorEffect {
    data object Saved : TextEditorEffect

    data object CannotSave : TextEditorEffect

    data class Close(val changed: Boolean) : TextEditorEffect
}
