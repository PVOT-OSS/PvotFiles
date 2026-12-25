// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.editor

sealed interface TextEditorLoad {
    data object Loading : TextEditorLoad

    data class Ready(val editor: TextEditorUiState) : TextEditorLoad

    data object TooLarge : TextEditorLoad

    data object NotText : TextEditorLoad

    data object Failed : TextEditorLoad
}
