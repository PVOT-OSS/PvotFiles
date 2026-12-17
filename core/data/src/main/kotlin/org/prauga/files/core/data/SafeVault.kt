// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import org.prauga.files.core.model.SafeItem

internal class SafeVault(private val folder: File, private val cipher: SafeCipher) {

    fun encrypt(source: File, item: SafeItem): Boolean {
        val target = dataFile(item.id)
        return try {
            folder.mkdirs()
            source.inputStream().use { input ->
                cipher.encrypting(target.outputStream(), item.id.toByteArray()).use {
                    input.copyTo(it)
                }
            }
            true
        } catch (_: IOException) {
            target.delete()
            false
        } catch (_: GeneralSecurityException) {
            target.delete()
            false
        }
    }

    fun decryptTo(item: SafeItem, target: File): Boolean =
        try {
            cipher.decrypting(dataFile(item.id).inputStream(), item.id.toByteArray()).use { input ->
                target.outputStream().use { input.copyTo(it) }
            }
            true
        } catch (_: IOException) {
            target.delete()
            false
        } catch (_: GeneralSecurityException) {
            target.delete()
            false
        }

    fun readIndex(): List<SafeItem>? {
        val index = File(folder, INDEX_FILE)
        if (!index.exists()) return emptyList()
        return try {
            cipher.decrypting(index.inputStream(), INDEX_DATA).use {
                SafeIndexCodec.decode(it.readBytes().decodeToString())
            }
        } catch (_: IOException) {
            null
        } catch (_: GeneralSecurityException) {
            null
        }
    }

    fun writeIndex(items: List<SafeItem>): Boolean {
        folder.mkdirs()
        val temporary = File(folder, "$INDEX_FILE.tmp")
        return try {
            cipher.encrypting(temporary.outputStream(), INDEX_DATA).use {
                it.write(SafeIndexCodec.encode(items).encodeToByteArray())
            }
            temporary.renameTo(File(folder, INDEX_FILE))
        } catch (_: IOException) {
            temporary.delete()
            false
        } catch (_: GeneralSecurityException) {
            temporary.delete()
            false
        }
    }

    fun delete(item: SafeItem): Boolean = dataFile(item.id).delete()

    private fun dataFile(id: String): File = File(folder, "$id$DATA_SUFFIX")

    private companion object {
        const val INDEX_FILE = "index"
        const val DATA_SUFFIX = ".bin"
        val INDEX_DATA = "index".toByteArray()
    }
}
