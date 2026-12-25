// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.prauga.files.core.model.TextFileRead

internal class LocalTextFileRepository
@Inject
constructor(
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
    private val mediaIndex: MediaIndex,
) : TextFileRepository {

    override suspend fun read(path: String): TextFileRead =
        withContext(dispatcher) {
            val file = File(path)
            try {
                if (file.length() > MAX_BYTES) return@withContext TextFileRead.TooLarge
                decode(file.readBytes())?.let(TextFileRead::Read) ?: TextFileRead.NotText
            } catch (_: IOException) {
                TextFileRead.Failed
            }
        }

    // Written beside the file and renamed over it, so a failed write never leaves it half-saved.
    override suspend fun write(path: String, text: String): Boolean =
        withContext(dispatcher) {
            val file = File(path)
            val parent = file.parentFile ?: return@withContext false
            val temp = File(parent, ".${file.name}.saving")
            try {
                temp.writeText(text, Charsets.UTF_8)
                val saved = temp.renameTo(file)
                if (saved) mediaIndex.update(listOf(path))
                saved
            } catch (_: IOException) {
                false
            } finally {
                if (temp.exists()) temp.delete()
            }
        }

    private fun decode(bytes: ByteArray): String? =
        try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
                .takeUnless { '\u0000' in it }
        } catch (_: CharacterCodingException) {
            null
        }

    companion object {
        const val MAX_BYTES = 2L * 1024 * 1024
    }
}
