// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.model

private const val MIB = 1024L * 1024

enum class SizeRange(val minBytes: Long?, val maxBytes: Long?) {
    Any(minBytes = null, maxBytes = null),
    Small(minBytes = null, maxBytes = MIB),
    Medium(minBytes = MIB, maxBytes = 100 * MIB),
    Large(minBytes = 100 * MIB, maxBytes = null),
}
