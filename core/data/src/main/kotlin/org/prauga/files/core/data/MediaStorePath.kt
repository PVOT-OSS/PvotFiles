// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.io.File

internal object MediaStorePath {

    fun resolve(root: String, relativePath: String, displayName: String): String? {
        val folders = relativePath.split('/').filter { it.isNotEmpty() }
        return if (isSafeName(displayName) && folders.all(::isSafeName)) {
            folders
                .fold(File(root)) { parent, folder -> File(parent, folder) }
                .let { File(it, displayName).path }
        } else {
            null
        }
    }

    private fun isSafeName(name: String): Boolean =
        name.isNotEmpty() && name != "." && name != ".." && '/' !in name && '\u0000' !in name
}
