// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.model

enum class ModifiedWithin(val days: Long?) {
    Any(days = null),
    Week(days = 7),
    Month(days = 30),
    Year(days = 365),
}
