// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.model

sealed interface TextFileRead {
    data class Read(val text: String) : TextFileRead

    data object TooLarge : TextFileRead

    data object NotText : TextFileRead

    data object Failed : TextFileRead
}
