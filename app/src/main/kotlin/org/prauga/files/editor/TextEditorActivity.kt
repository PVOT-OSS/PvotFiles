// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.editor

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContract
import com.prauga.pvot.designsystem.platform.PvotBaseActivity
import dagger.hilt.android.AndroidEntryPoint
import org.prauga.files.FilesTheme

/** Edits a text file in place; reports [Activity.RESULT_OK] when it saved a change. */
@AndroidEntryPoint
class TextEditorActivity : PvotBaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setPvotContent {
            FilesTheme {
                TextEditorScreen(
                    onClose = { changed ->
                        setResult(if (changed) RESULT_OK else RESULT_CANCELED)
                        finish()
                    }
                )
            }
        }
    }

    class Edit : ActivityResultContract<String, Boolean>() {
        override fun createIntent(context: Context, input: String): Intent = intent(context, input)

        override fun parseResult(resultCode: Int, intent: Intent?): Boolean =
            resultCode == RESULT_OK
    }

    companion object {
        const val EXTRA_PATH = "path"

        fun intent(context: Context, path: String): Intent =
            Intent(context, TextEditorActivity::class.java).putExtra(EXTRA_PATH, path)
    }
}
