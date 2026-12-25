// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.GZIPOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.prauga.files.core.model.ArchiveEntry

class TarArchiverTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun listsAndExtractsAPlainTar() {
        val archive =
            tar("a.tar", gzip = false, entry("docs/", '5'), entry("docs/a.txt", text = "alpha"))

        assertEquals(
            listOf(ArchiveEntry("docs", 0, true), ArchiveEntry("docs/a.txt", 5, false)),
            TarArchiver.entries(archive, gzip = false),
        )
        val out = File(folder.root, "out")
        TarArchiver.extract(archive, gzip = false, out)
        assertEquals("alpha", File(out, "docs/a.txt").readText())
    }

    @Test
    fun readsGzipAndGnuLongNames() {
        val long = "folder/" + "n".repeat(120) + ".txt"
        val archive =
            tar(
                "b.tar.gz",
                gzip = true,
                entry("././@LongLink", 'L', text = long + "\u0000"),
                entry("short", text = "beta!"),
                entry("./c.txt", text = ""),
            )

        assertEquals(
            listOf(ArchiveEntry(long, 5, false), ArchiveEntry("c.txt", 0, false)),
            TarArchiver.entries(archive, gzip = true),
        )
        val out = File(folder.root, "out")
        TarArchiver.extract(archive, gzip = true, out)
        assertEquals("beta!", File(out, long).readText())
    }

    @Test
    fun refusesEntriesOutsideTheDestination() {
        val archive = tar("evil.tar", gzip = false, entry("../escape.txt", text = "x"))
        val out = File(folder.root, "out")

        val failed =
            try {
                TarArchiver.extract(archive, gzip = false, out)
                false
            } catch (_: IOException) {
                true
            }
        assertEquals(true, failed)
        assertFalse(File(folder.root, "escape.txt").exists())
    }

    private class Entry(val name: String, val type: Char, val data: ByteArray)

    private fun entry(name: String, type: Char = '0', text: String = "") =
        Entry(name, type, text.toByteArray())

    private fun tar(name: String, gzip: Boolean, vararg entries: Entry): File {
        val bytes = ByteArrayOutputStream()
        entries.forEach { entry ->
            val header = ByteArray(BLOCK)
            entry.name.toByteArray().copyInto(header, 0, 0, minOf(entry.name.length, 100))
            "%011o".format(entry.data.size).toByteArray().copyInto(header, 124)
            header[156] = entry.type.code.toByte()
            "ustar\u000000".toByteArray().copyInto(header, 257)
            bytes.write(header)
            bytes.write(entry.data)
            bytes.write(ByteArray((BLOCK - entry.data.size % BLOCK) % BLOCK))
        }
        bytes.write(ByteArray(BLOCK * 2))
        val file = File(folder.root, name)
        if (gzip) {
            GZIPOutputStream(file.outputStream()).use { it.write(bytes.toByteArray()) }
        } else {
            file.writeBytes(bytes.toByteArray())
        }
        return file
    }

    private companion object {
        const val BLOCK = 512
    }
}
