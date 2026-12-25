// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.model

/** The archive formats Files can list and extract, told apart by the file name. */
enum class ArchiveFormat(private val suffixes: List<String>) {
    Zip(listOf(".zip")),
    Tar(listOf(".tar")),
    TarGz(listOf(".tar.gz", ".tgz"));

    /** [name] without this format's suffix: the folder an extraction goes into. */
    fun baseName(name: String): String {
        val suffix = suffixes.first { name.endsWith(it, ignoreCase = true) }
        return name.dropLast(suffix.length).ifEmpty { name }
    }

    companion object {
        fun of(name: String): ArchiveFormat? = entries.firstOrNull { format ->
            format.suffixes.any { name.endsWith(it, ignoreCase = true) }
        }
    }
}
