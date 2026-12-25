// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.io.File
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.prauga.files.core.model.TextFileRead

class LocalTextFileRepositoryTest {
    @get:Rule val folder = TemporaryFolder()
    private val index = RecordingMediaIndex()

    @Test
    fun readsAndWritesUtf8() = runTest {
        val file = File(folder.root, "notes.txt").apply { writeText("héllo") }
        val repository = repository()

        assertEquals(TextFileRead.Read("héllo"), repository.read(file.path))
        assertTrue(repository.write(file.path, "wörld"))
        assertEquals("wörld", file.readText())
        assertEquals(listOf(listOf(file.path)), index.updates)
        assertEquals(listOf("notes.txt"), folder.root.list()?.toList())
    }

    @Test
    fun refusesBinaryFiles() = runTest {
        val file =
            File(folder.root, "a.bin").apply {
                writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00, -1))
            }

        assertEquals(TextFileRead.NotText, repository().read(file.path))
    }

    @Test
    fun refusesLargeFiles() = runTest {
        val file = File(folder.root, "big.txt")
        file.outputStream().use { out ->
            val chunk = ByteArray(1024) { 'a'.code.toByte() }
            repeat(2 * 1024 + 1) { out.write(chunk) }
        }

        assertEquals(TextFileRead.TooLarge, repository().read(file.path))
    }

    private fun TestScope.repository() =
        LocalTextFileRepository(StandardTestDispatcher(testScheduler), index)
}
