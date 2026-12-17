// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.common

import kotlinx.coroutines.flow.SharingStarted

private const val SUBSCRIPTION_TIMEOUT_MILLIS = 5_000L

val WhileScreenSubscribed: SharingStarted =
    SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MILLIS)
