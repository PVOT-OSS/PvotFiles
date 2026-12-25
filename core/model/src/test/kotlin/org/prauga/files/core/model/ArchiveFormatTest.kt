// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArchiveFormatTest {
    @Test
    fun recognisesFormatsByName() {
        assertEquals(ArchiveFormat.Zip, ArchiveFormat.of("A.ZIP"))
        assertEquals(ArchiveFormat.TarGz, ArchiveFormat.of("src.tar.gz"))
        assertEquals(ArchiveFormat.TarGz, ArchiveFormat.of("src.tgz"))
        assertEquals(ArchiveFormat.Tar, ArchiveFormat.of("backup.tar"))
        assertNull(ArchiveFormat.of("photo.gz"))
    }

    @Test
    fun dropsTheWholeSuffix() {
        assertEquals("src", ArchiveFormat.TarGz.baseName("src.tar.gz"))
        assertEquals("src", ArchiveFormat.TarGz.baseName("src.tgz"))
        assertEquals("Photos", ArchiveFormat.Zip.baseName("Photos.zip"))
    }
}
