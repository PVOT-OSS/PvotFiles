// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.common

import android.content.Context
import android.content.ContextWrapper
import org.prauga.files.core.model.FileEntry

/** An activity started by another app to get a file: opening a file hands it back instead. */
interface FilePicker {
    /** False when the asking app can't take that kind of file. */
    fun pick(file: FileEntry.File): Boolean
}

internal tailrec fun Context.filePicker(): FilePicker? =
    when (this) {
        is FilePicker -> this
        is ContextWrapper -> baseContext.filePicker()
        else -> null
    }
