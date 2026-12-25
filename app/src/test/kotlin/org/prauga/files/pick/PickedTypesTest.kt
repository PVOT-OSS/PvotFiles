// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.pick

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PickedTypesTest {
    @Test
    fun takesAnythingWithoutAType() {
        assertTrue(PickedTypes.of(null, null).allows("application/pdf"))
        assertTrue(PickedTypes.of("*/*", null).allows("video/mp4"))
    }

    @Test
    fun matchesWildcardsAndExactTypes() {
        val images = PickedTypes.of("image/*", null)
        assertTrue(images.allows("image/png"))
        assertFalse(images.allows("application/pdf"))
        assertTrue(PickedTypes.of("application/pdf", null).allows("application/pdf"))
    }

    @Test
    fun prefersTheExtraTypes() {
        val types = PickedTypes.of("*/*", arrayOf("text/plain", "application/pdf"))
        assertTrue(types.allows("text/plain"))
        assertFalse(types.allows("image/jpeg"))
    }
}
