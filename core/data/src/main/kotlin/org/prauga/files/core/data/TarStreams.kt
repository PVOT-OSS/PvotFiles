// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream

internal fun InputStream.readBlock(block: ByteArray): Boolean {
    var filled = 0
    while (filled < block.size) {
        val read = read(block, filled, block.size - filled)
        if (read < 0) return if (filled == 0) false else throw EOFException()
        filled += read
    }
    return true
}

internal fun InputStream.readText(size: Long): String {
    val bytes = ByteArray(size.toInt())
    if (!readBlock(bytes) && size > 0) throw EOFException()
    return bytes.decodeToString()
}

internal fun InputStream.skipFully(count: Long) {
    var left = count
    while (left > 0) {
        val skipped = skip(left)
        if (skipped > 0) {
            left -= skipped
        } else {
            if (read() < 0) throw EOFException()
            left--
        }
    }
}

internal fun InputStream.copyExactly(count: Long, out: OutputStream) {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var left = count
    while (left > 0) {
        val read = read(buffer, 0, minOf(buffer.size.toLong(), left).toInt())
        if (read < 0) throw EOFException()
        out.write(buffer, 0, read)
        left -= read
    }
}
