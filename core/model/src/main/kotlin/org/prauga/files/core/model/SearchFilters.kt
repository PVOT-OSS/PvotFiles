// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.model

data class SearchFilters(
    val category: FileCategory? = null,
    val modified: ModifiedWithin = ModifiedWithin.Any,
    val size: SizeRange = SizeRange.Any,
    val folder: String? = null,
) {
    val isDefault: Boolean
        get() = this == SearchFilters()
}
