// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.data

import org.prauga.files.core.model.TextFileRead

interface TextFileRepository {
    suspend fun read(path: String): TextFileRead

    suspend fun write(path: String, text: String): Boolean
}
