// SPDX-FileCopyrightText: 2026 Anurag Singh <anuragsingh2313@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.transfer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.WorkManager
import java.util.UUID

/** Stops a running copy or move when the user taps Cancel on its notification. */
class CancelTransferReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_CANCEL) return
        val id =
            intent.getStringExtra(EXTRA_WORK_ID)?.let { value ->
                runCatching { UUID.fromString(value) }.getOrNull()
            } ?: return
        WorkManager.getInstance(context).cancelWorkById(id)
    }

    companion object {
        const val ACTION_CANCEL = "org.prauga.files.action.CANCEL_TRANSFER"
        const val EXTRA_WORK_ID = "work_id"
    }
}
