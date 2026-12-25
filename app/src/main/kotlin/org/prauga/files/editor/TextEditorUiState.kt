// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.editor

data class TextEditorUiState(
    val name: String,
    val text: String,
    val dirty: Boolean,
    val saving: Boolean,
    val canUndo: Boolean,
    val canRedo: Boolean,
)
