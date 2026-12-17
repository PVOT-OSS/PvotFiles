// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.io.File
import java.io.FilterInputStream
import java.io.FilterOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.prauga.files.core.model.SafeItem

class SafeVaultTest {
    @get:Rule val folder = TemporaryFolder()
    private val cipher = FlippingCipher()
    private val vault by lazy { SafeVault(File(folder.root, "safe"), cipher) }

    @Test
    fun anEmptyVaultHasAnEmptyIndex() {
        assertEquals(emptyList<SafeItem>(), vault.readIndex())
    }

    @Test
    fun theIndexRoundTripsThroughTheCipher() {
        val items = listOf(SafeItem("a-1", "tab\tname.txt", 3, 10), SafeItem("b-2", "b.pdf", 5, 20))

        assertTrue(vault.writeIndex(items))

        assertEquals(items, vault.readIndex())
        val stored = File(folder.root, "safe/index").readBytes()
        assertNotEquals(SafeIndexCodec.encode(items), stored.decodeToString())
    }

    @Test
    fun aFileIsStoredEncryptedAndDecryptsBack() {
        val source = File(folder.root, "f.txt").apply { writeText("secret") }
        val item = SafeItem("id-1", "f.txt", 6, 1)

        assertTrue(vault.encrypt(source, item))
        val stored = File(folder.root, "safe/id-1.bin")
        assertNotEquals("secret", stored.readText())

        val target = File(folder.root, "out.txt")
        assertTrue(vault.decryptTo(item, target))
        assertEquals("secret", target.readText())

        assertTrue(vault.delete(item))
        assertFalse(stored.exists())
    }

    @Test
    fun aFailedDecryptLeavesNoPartialFileAndNoIndex() {
        val source = File(folder.root, "f.txt").apply { writeText("secret") }
        val item = SafeItem("id-1", "f.txt", 6, 1)
        vault.encrypt(source, item)
        vault.writeIndex(listOf(item))
        cipher.failDecrypting = true

        val target = File(folder.root, "out.txt")

        assertFalse(vault.decryptTo(item, target))
        assertFalse(target.exists())
        assertNull(vault.readIndex())
    }

    private class FlippingCipher : SafeCipher {
        var failDecrypting = false

        override fun encrypting(output: OutputStream, associatedData: ByteArray): OutputStream =
            object : FilterOutputStream(output) {
                override fun write(b: Int) = out.write(b xor FLIP)
            }

        override fun decrypting(input: InputStream, associatedData: ByteArray): InputStream {
            if (failDecrypting) throw GeneralSecurityException("wrong key")
            return object : FilterInputStream(input) {
                override fun read(): Int = super.read().let { if (it < 0) it else it xor FLIP }

                override fun read(b: ByteArray, off: Int, len: Int): Int {
                    val count = super.read(b, off, len)
                    for (i in off until off + count.coerceAtLeast(0)) {
                        b[i] = (b[i].toInt() xor FLIP).toByte()
                    }
                    return count
                }
            }
        }
    }

    private companion object {
        const val FLIP = 0x5A
    }
}
