// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.prauga.files.core.model.FileCategory
import org.prauga.files.core.model.ModifiedWithin
import org.prauga.files.core.model.SearchFilters
import org.prauga.files.core.model.SizeRange

class FolderSearchTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun findsFoldersByNameIgnoringHiddenOnes() {
        val root = folder.root
        File(root, "Trip/trip-photos").mkdirs()
        File(root, "trip-notes").mkdir()
        File(root, ".trips").mkdir()
        File(root, "Trip/readme.txt").writeText("x")

        val found =
            FolderSearch(listOf(root.path))
                .matching("trip", SearchFilters(), nowSeconds = 1_000, limit = 20)

        assertEquals(
            listOf("Trip", "Trip/trip-photos", "trip-notes"),
            found.map { relative(root, it.path) }.sorted(),
        )
    }

    @Test
    fun folderScopeAndDateFilterLimitResults() {
        val root = folder.root
        val old = File(root, "Archive/trip-old").apply { mkdirs() }
        old.setLastModified(0L)
        File(root, "Archive/trip-new").mkdirs()
        File(root, "Other/trip-elsewhere").mkdirs()

        val found =
            FolderSearch(listOf(root.path))
                .matching(
                    "trip",
                    SearchFilters(
                        folder = File(root, "Archive").path,
                        modified = ModifiedWithin.Week,
                    ),
                    nowSeconds = 10 * 86_400L,
                    limit = 20,
                )

        assertEquals(listOf("Archive/trip-new"), found.map { relative(root, it.path) })
    }

    @Test
    fun categoryAndSizeFiltersLeaveFolderMatchingToFiles() {
        val root = folder.root
        File(root, "Trip").mkdirs()
        val search = FolderSearch(listOf(root.path))

        assertTrue(
            search
                .matching("trip", SearchFilters(category = FileCategory.Photos), 1_000, 20)
                .isEmpty()
        )
        assertTrue(
            search.matching("trip", SearchFilters(size = SizeRange.Small), 1_000, 20).isEmpty()
        )
    }

    private fun relative(root: File, path: String): String =
        File(path).relativeTo(root).invariantSeparatorsPath
}
