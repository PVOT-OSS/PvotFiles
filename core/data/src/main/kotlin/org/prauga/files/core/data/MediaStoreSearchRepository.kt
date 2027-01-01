// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.prauga.files.core.model.FileEntry
import org.prauga.files.core.model.SearchFilters
import org.prauga.files.core.model.volumeOf

internal class MediaStoreSearchRepository
@Inject
constructor(
    private val files: MediaStoreFileQuery,
    private val clock: Clock,
    private val storage: StorageRepository,
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
) : SearchRepository {

    override suspend fun search(query: String, filters: SearchFilters): List<FileEntry>? =
        withContext(dispatcher) {
            val volumes = storage.volumes()
            if (volumes.isEmpty()) return@withContext null
            val scope =
                filters.folder?.let { folder ->
                    val volume = volumes.volumeOf(folder) ?: return@withContext emptyList()
                    SearchSelection.scopeOf(folder, volume.path, volume.mediaStoreName)
                }
            val nowSeconds = clock.instant().epochSecond
            val selection = SearchSelection.of(query, filters, nowSeconds, scope)
            val found =
                files.newestFirst(selection.selection, selection.arguments, LIMIT) ?: emptyList()
            val folders =
                FolderSearch(volumes.map { it.path }).matching(query, filters, nowSeconds, LIMIT)
            (found + folders).sortedByDescending { it.lastModifiedMillis }.take(LIMIT)
        }

    private companion object {
        const val LIMIT = 200
    }
}
