// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.io.File
import org.prauga.files.core.model.FileEntry
import org.prauga.files.core.model.SearchFilters
import org.prauga.files.core.model.SizeRange

/** Finds folders by name under the mounted volumes, respecting the folder and date filters. */
internal class FolderSearch(private val roots: List<String>) {
    fun matching(
        query: String,
        filters: SearchFilters,
        nowSeconds: Long,
        limit: Int,
    ): List<FileEntry.Directory> {
        val needle = query.trim()
        if (needle.isEmpty() || filters.category != null || filters.size != SizeRange.Any) {
            return emptyList()
        }
        val earliestMillis =
            filters.modified.days?.let { days ->
                (nowSeconds - days * SECONDS_PER_DAY) * MILLIS_PER_SECOND
            }
        val starts = filters.folder?.let(::listOf) ?: roots
        val found = mutableListOf<FileEntry.Directory>()
        for (start in starts) {
            val root = File(start)
            if (root.isDirectory) {
                collect(root, needle, earliestMillis, limit, found)
                if (found.size >= limit) break
            }
        }
        return found
    }

    private fun collect(
        folder: File,
        needle: String,
        earliestMillis: Long?,
        limit: Int,
        found: MutableList<FileEntry.Directory>,
    ) {
        if (found.size >= limit) return
        val children = folder.listFiles() ?: return
        for (child in children) {
            if (found.size < limit && child.isDirectory && !child.name.startsWith(".")) {
                if (
                    child.name.contains(needle, ignoreCase = true) &&
                        (earliestMillis == null || child.lastModified() >= earliestMillis)
                ) {
                    found +=
                        FileEntry.Directory(
                            path = child.path,
                            name = child.name,
                            lastModifiedMillis = child.lastModified(),
                            childCount = child.listFiles()?.size ?: 0,
                        )
                }
                collect(child, needle, earliestMillis, limit, found)
            }
        }
    }

    private companion object {
        const val SECONDS_PER_DAY = 86_400L
        const val MILLIS_PER_SECOND = 1_000L
    }
}
