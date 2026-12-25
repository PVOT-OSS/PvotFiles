// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.pick

/** The MIME types an asking app takes, such as `image/png` or `image/` followed by a star. */
class PickedTypes private constructor(private val patterns: List<String>) {

    fun allows(mimeType: String): Boolean {
        val type = mimeType.lowercase()
        return patterns.any { pattern ->
            pattern == ANY ||
                pattern == type ||
                (pattern.endsWith("/*") && type.startsWith(pattern.dropLast(1)))
        }
    }

    companion object {
        private const val ANY = "*/*"

        fun of(type: String?, extraTypes: Array<String>?): PickedTypes {
            val patterns =
                extraTypes?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
                    ?: listOfNotNull(type?.takeIf { it.isNotBlank() })
            return PickedTypes(patterns.map { it.lowercase() }.ifEmpty { listOf(ANY) })
        }
    }
}
