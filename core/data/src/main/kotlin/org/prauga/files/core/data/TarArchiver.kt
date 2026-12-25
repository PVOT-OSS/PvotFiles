// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream
import org.prauga.files.core.model.ArchiveEntry

/**
 * Reads ustar archives, with the GNU long-name and PAX path extensions, plain or gzip-compressed.
 * Links and device entries are skipped.
 */
internal object TarArchiver {
    private const val MAX_ENTRIES = 2_000
    private const val BLOCK = 512
    private const val MAGIC = "ustar"
    private const val DIRECTORY = '5'
    private val EntryTypes = setOf('0', '\u0000', '7', DIRECTORY)
    private const val NAME_END = 100
    private const val SIZE_START = 124
    private const val SIZE_END = 136
    private const val TYPE = 156
    private const val MAGIC_START = 257
    private const val PREFIX_START = 345
    private const val PREFIX_END = 500
    private const val OCTAL = 8
    private const val BASE256_FLAG = 0x80
    private const val BYTE_MASK = 0xFF
    private const val BITS_PER_BYTE = 8

    fun entries(archive: File, gzip: Boolean, limit: Int = MAX_ENTRIES): List<ArchiveEntry> {
        val entries = mutableListOf<ArchiveEntry>()
        open(archive, gzip).use { input ->
            read(input) { header, data ->
                entries += ArchiveEntry(header.path, header.size, header.isDirectory)
                data.skipFully(header.size)
                entries.size < limit
            }
        }
        return entries
    }

    fun extract(archive: File, gzip: Boolean, destination: File): List<File> {
        val root = destination.canonicalFile
        val created = mutableListOf<File>()
        open(archive, gzip).use { input ->
            read(input) { header, data ->
                val out = File(root, header.path).canonicalFile
                if (out != root && !out.path.startsWith(root.path + File.separator)) {
                    throw IOException("Entry outside the destination: ${header.path}")
                }
                if (header.isDirectory) {
                    out.mkdirs()
                } else {
                    out.parentFile?.mkdirs()
                    out.outputStream().buffered().use { data.copyExactly(header.size, it) }
                    created += out
                }
                true
            }
        }
        return created
    }

    private class Header(val path: String, val size: Long, val isDirectory: Boolean)

    private fun open(archive: File, gzip: Boolean): InputStream {
        val file = archive.inputStream().buffered()
        return if (gzip) GZIPInputStream(file).buffered() else file
    }

    /** Calls [onEntry] for each file and folder until it returns false or the archive ends. */
    private fun read(input: InputStream, onEntry: (Header, InputStream) -> Boolean) {
        val block = ByteArray(BLOCK)
        var longName: String? = null
        while (input.readBlock(block) && block.any { it.toInt() != 0 }) {
            if (
                block.copyOfRange(MAGIC_START, MAGIC_START + MAGIC.length).decodeToString() != MAGIC
            ) {
                throw IOException("Not a tar archive")
            }
            val size = size(block)
            when (val type = block[TYPE].toInt().toChar()) {
                'L' -> longName = input.readText(size).trimEnd('\u0000')
                'x' -> longName = paxPath(input.readText(size)) ?: longName
                in EntryTypes -> {
                    if (!readEntry(input, block, type, size, longName, onEntry)) return
                    longName = null
                    continue
                }
                else -> {
                    longName = null
                    input.skipFully(size)
                }
            }
            input.skipFully(padding(size))
        }
    }

    private fun readEntry(
        input: InputStream,
        block: ByteArray,
        type: Char,
        size: Long,
        longName: String?,
        onEntry: (Header, InputStream) -> Boolean,
    ): Boolean {
        val path = (longName ?: name(block)).removePrefix("./").trimStart('/')
        val isDirectory = type == DIRECTORY || path.endsWith('/')
        val dataSize = if (isDirectory) 0 else size
        val header = Header(path.trimEnd('/'), dataSize, isDirectory)
        val more =
            if (header.path.isEmpty()) {
                input.skipFully(dataSize)
                true
            } else {
                onEntry(header, input)
            }
        input.skipFully(padding(dataSize))
        return more
    }

    private fun name(block: ByteArray): String {
        val name = block.field(0, NAME_END)
        val prefix = block.field(PREFIX_START, PREFIX_END)
        return if (prefix.isEmpty()) name else "$prefix/$name"
    }

    private fun size(block: ByteArray): Long {
        if (block[SIZE_START].toInt() and BASE256_FLAG != 0) {
            var value = 0L
            for (i in SIZE_START + 1 until SIZE_END) {
                value = (value shl BITS_PER_BYTE) or (block[i].toLong() and BYTE_MASK.toLong())
            }
            return value
        }
        val text = block.field(SIZE_START, SIZE_END).trim()
        return if (text.isEmpty()) 0 else text.toLong(OCTAL)
    }

    private fun paxPath(records: String): String? =
        records.lineSequence().firstNotNullOfOrNull { record ->
            record.substringAfter(' ', "").takeIf { it.startsWith("path=") }?.removePrefix("path=")
        }

    private fun padding(size: Long): Long = (BLOCK - size % BLOCK) % BLOCK

    private fun ByteArray.field(start: Int, end: Int): String {
        val stop = (start until end).firstOrNull { this[it].toInt() == 0 } ?: end
        return copyOfRange(start, stop).decodeToString()
    }
}
