// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.pick

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.content.FileProvider
import com.prauga.pvot.designsystem.platform.PvotBaseActivity
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import org.prauga.files.AppScaffold
import org.prauga.files.FilesTheme
import org.prauga.files.common.FilePicker
import org.prauga.files.common.mimeTypeOf
import org.prauga.files.core.model.FileEntry

/**
 * Lets another app ask for a file: the user browses as usual, and the file they open is returned.
 */
@AndroidEntryPoint
class PickActivity : PvotBaseActivity(), FilePicker {
    private val accepted: PickedTypes by lazy {
        PickedTypes.of(intent.type, intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setPvotContent {
            FilesTheme { AppScaffold() }
        }
    }

    override fun pick(file: FileEntry.File): Boolean {
        val mimeType = mimeTypeOf(file)
        val uri = if (accepted.allows(mimeType)) uriFor(file) else null
        if (uri == null) return false
        val result =
            Intent().setDataAndType(uri, mimeType).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        result.clipData = ClipData.newRawUri(file.name, uri)
        setResult(RESULT_OK, result)
        finish()
        return true
    }

    private fun uriFor(file: FileEntry.File): Uri? =
        try {
            FileProvider.getUriForFile(this, "$packageName.files", File(file.path))
        } catch (_: IllegalArgumentException) {
            null
        }
}
