// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID
import org.prauga.files.core.model.FileOperationResult
import org.prauga.files.core.model.TrashedItem

internal class TrashFolder(private val root: File) {
    private val files = File(root, "files")
    private val info = File(root, "info")

    fun contains(path: String): Boolean = File(path).canonicalPath.startsWith(root.canonicalPath)

    fun moveIn(path: String, nowMillis: Long): String? {
        val source = File(path)
        if (!source.exists() || contains(path) || !prepared()) return null
        val id = UUID.randomUUID().toString()
        val record = infoFile(id)
        record.writeText("$PATH=${URLEncoder.encode(source.path, UTF_8)}\n$DELETED=$nowMillis\n")
        val moved = source.renameTo(File(files, id))
        if (!moved) record.delete()
        return id.takeIf { moved }
    }

    fun list(): List<TrashedItem> =
        info
            .listFiles { file -> file.name.endsWith(INFO_SUFFIX) }
            .orEmpty()
            .mapNotNull { read(it.name.removeSuffix(INFO_SUFFIX)) }
            .sortedByDescending { it.deletedAtMillis }

    fun restore(id: String): FileOperationResult {
        val item = read(id) ?: return FileOperationResult.Failed
        val target = File(item.originalPath)
        val parent = target.parentFile
        return when {
            target.exists() -> FileOperationResult.AlreadyExists
            parent == null || !parent.isFolder() || !File(files, id).renameTo(target) ->
                FileOperationResult.Failed
            else -> {
                infoFile(id).delete()
                FileOperationResult.Done
            }
        }
    }

    fun deleteForever(id: String): FileOperationResult {
        val item = File(files, id)
        val deleted =
            read(id) != null &&
                (!item.exists() || item.deleteRecursively()) &&
                infoFile(id).delete()
        return if (deleted) FileOperationResult.Done else FileOperationResult.Failed
    }

    fun deleteExpired(nowMillis: Long, keepMillis: Long): List<TrashedItem> =
        list()
            .filter { nowMillis - it.deletedAtMillis > keepMillis }
            .filter { deleteForever(it.id) == FileOperationResult.Done }

    private fun read(id: String): TrashedItem? {
        val record = infoFile(id).takeIf { isSafeId(id) && it.isFile } ?: return null
        val fields =
            record
                .readLines()
                .mapNotNull { line -> line.split('=', limit = 2).takeIf { it.size == 2 } }
                .associate { it[0] to it[1] }
        val path = fields[PATH]?.let { URLDecoder.decode(it, UTF_8) }
        val deleted = fields[DELETED]?.toLongOrNull()
        val item = File(files, id)
        return if (path == null || deleted == null || !item.exists()) {
            null
        } else {
            TrashedItem(id, File(path).name, path, deleted, item.isDirectory, item.size())
        }
    }

    private fun prepared(): Boolean {
        val noMedia = File(root, ".nomedia")
        return files.isFolder() && info.isFolder() && (noMedia.exists() || noMedia.createNewFile())
    }

    private fun infoFile(id: String) = File(info, id + INFO_SUFFIX)

    private fun isSafeId(id: String) =
        id.isNotEmpty() && id.all { it.isLetterOrDigit() || it == '-' }

    private companion object {
        const val INFO_SUFFIX = ".trashinfo"
        const val UTF_8 = "UTF-8"
        const val PATH = "Path"
        const val DELETED = "DeletionMillis"
    }
}

private fun File.isFolder(): Boolean = isDirectory || mkdirs()

private fun File.size(): Long = if (isDirectory) FolderSize.of(this).bytes else length()
