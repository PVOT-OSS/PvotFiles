// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import org.prauga.files.core.model.TransferKind
import org.prauga.files.core.model.TransferProgress
import org.prauga.files.core.model.TransferResult

internal class TransferEngine(private val mediaIndex: MediaIndex) {

    fun run(
        sources: List<String>,
        destination: String,
        kind: TransferKind,
        onProgress: (TransferProgress) -> Unit,
        isCancelled: () -> Boolean,
    ): TransferResult {
        val target = File(destination)
        val items = sources.map(::File)
        return when {
            !target.isDirectory || items.any { !it.exists() } -> TransferResult.Failed
            items.any { target.isInside(it) } -> TransferResult.IntoItself
            else -> transfer(items, target, kind, Progress(onProgress), isCancelled)
        }
    }

    private fun transfer(
        items: List<File>,
        target: File,
        kind: TransferKind,
        progress: Progress,
        isCancelled: () -> Boolean,
    ): TransferResult {
        val work = items.filterNot { kind == TransferKind.Move && it.parentFile == target }
        progress.total = work.sumOf { it.totalBytes() }
        val changed = mutableListOf<String>()
        val completed = work.all { item ->
            val copy = File(target, uniqueName(target, item.name, item.isDirectory))
            val moved =
                if (kind == TransferKind.Move && item.renameTo(copy)) {
                    progress.add(item.totalBytes(), item.name)
                    true
                } else {
                    copyTree(item, copy, progress, isCancelled) &&
                        (kind == TransferKind.Copy || item.deleteRecursively())
                }
            if (moved) {
                changed += copy.path
                if (kind == TransferKind.Move) changed += item.path
            }
            moved
        }
        mediaIndex.update(changed)
        return when {
            completed -> TransferResult.Done(work.size)
            isCancelled() -> TransferResult.Cancelled
            else -> TransferResult.Failed
        }
    }

    private fun copyTree(
        source: File,
        target: File,
        progress: Progress,
        isCancelled: () -> Boolean,
    ): Boolean =
        if (source.isDirectory) {
            target.mkdir() &&
                source.listFiles()?.all {
                    copyTree(it, File(target, it.name), progress, isCancelled)
                } == true
        } else {
            copyFile(source, target, progress, isCancelled)
        }

    private fun copyFile(
        source: File,
        target: File,
        progress: Progress,
        isCancelled: () -> Boolean,
    ): Boolean =
        try {
            source.inputStream().use { input ->
                target.outputStream().use { output ->
                    copyStream(input, output, isCancelled) { read ->
                        progress.add(read.toLong(), source.name)
                    }
                }
            }
            target.setLastModified(source.lastModified())
            true
        } catch (_: IOException) {
            target.delete()
            false
        }

    private fun copyStream(
        input: InputStream,
        output: OutputStream,
        isCancelled: () -> Boolean,
        onWrite: (Int) -> Unit,
    ) {
        val buffer = ByteArray(BUFFER_BYTES)
        while (!isCancelled()) {
            val read = input.read(buffer)
            if (read < 0) return
            output.write(buffer, 0, read)
            onWrite(read)
        }
        throw IOException("cancelled")
    }

    private class Progress(private val onProgress: (TransferProgress) -> Unit) {
        var total = 0L
        private var done = 0L

        fun add(bytes: Long, name: String) {
            done += bytes
            onProgress(TransferProgress(done, total, name))
        }
    }

    companion object {
        private const val BUFFER_BYTES = 64 * 1024

        fun uniqueName(folder: File, name: String, isDirectory: Boolean): String {
            if (!File(folder, name).exists()) return name
            val dot = if (isDirectory) -1 else name.lastIndexOf('.').takeIf { it > 0 } ?: -1
            val base = if (dot < 0) name else name.substring(0, dot)
            val extension = if (dot < 0) "" else name.substring(dot)
            return generateSequence(1) { it + 1 }
                .map { "$base ($it)$extension" }
                .first { !File(folder, it).exists() }
        }

        private fun File.isInside(other: File): Boolean {
            val self = canonicalPath
            val parent = other.canonicalPath
            return self == parent || self.startsWith(parent + File.separator)
        }

        private fun File.totalBytes(): Long =
            if (isDirectory) listFiles().orEmpty().sumOf { it.totalBytes() } else length()
    }
}
