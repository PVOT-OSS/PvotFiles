// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.transfer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.hilt.android.EntryPointAccessors
import org.prauga.files.R
import org.prauga.files.core.model.TransferKind
import org.prauga.files.core.model.TransferProgress
import org.prauga.files.core.model.TransferResult

class TransferWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val sources = inputData.getStringArray(KEY_SOURCES)?.toList()
        val destination = inputData.getString(KEY_DESTINATION)
        val kind = kind()
        if (sources == null || destination == null || kind == null) return Result.failure()
        val transfers =
            EntryPointAccessors.fromApplication(applicationContext, TransferEntryPoint::class.java)
                .transfers()
        setForeground(foregroundInfo(kind, null))
        var lastUpdate = 0L
        val result =
            transfers.transfer(sources, destination, kind) { progress ->
                val now = System.currentTimeMillis()
                if (
                    now - lastUpdate >= UPDATE_INTERVAL_MILLIS ||
                        progress.doneBytes == progress.totalBytes
                ) {
                    lastUpdate = now
                    setForegroundAsync(foregroundInfo(kind, progress))
                }
            }
        // Outputs become the next chained transfer's inputs, so they must not reuse an input key.
        val output = workDataOf(KEY_OUTCOME to result.outcome())
        return when (result) {
            is TransferResult.Done -> Result.success(output)
            else -> Result.failure(output)
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo =
        foregroundInfo(kind() ?: TransferKind.Copy, null)

    private fun kind(): TransferKind? =
        TransferKind.entries.firstOrNull { it.name == inputData.getString(KEY_KIND) }

    private fun foregroundInfo(kind: TransferKind, progress: TransferProgress?): ForegroundInfo {
        createChannel()
        val title =
            applicationContext.getString(
                if (kind == TransferKind.Copy) R.string.transfer_copying
                else R.string.transfer_moving
            )
        val notification =
            NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_folder)
                .setContentTitle(title)
                .setContentText(progress?.currentName)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setProgress(
                    PROGRESS_MAX,
                    progress?.let { fraction(it) } ?: 0,
                    progress == null || progress.totalBytes == 0L,
                )
                .addAction(
                    R.drawable.ic_clear,
                    applicationContext.getString(R.string.cancel),
                    cancelIntent(),
                )
                .build()
        return ForegroundInfo(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
    }

    private fun cancelIntent(): PendingIntent {
        val cancel =
            Intent(applicationContext, CancelTransferReceiver::class.java)
                .setAction(CancelTransferReceiver.ACTION_CANCEL)
                .putExtra(CancelTransferReceiver.EXTRA_WORK_ID, id.toString())
        return PendingIntent.getBroadcast(
            applicationContext,
            id.hashCode(),
            cancel,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun createChannel() {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                applicationContext.getString(R.string.transfer_channel),
                NotificationManager.IMPORTANCE_LOW,
            )
        manager.createNotificationChannel(channel)
    }

    private fun fraction(progress: TransferProgress): Int =
        if (progress.totalBytes <= 0) 0
        else (progress.doneBytes * PROGRESS_MAX / progress.totalBytes).toInt()

    companion object {
        const val KEY_SOURCES = "sources"
        const val KEY_DESTINATION = "destination"
        const val KEY_KIND = "kind"
        const val KEY_OUTCOME = "outcome"
        const val OUTCOME_DONE = "done"
        const val OUTCOME_INTO_ITSELF = "into_itself"
        const val OUTCOME_CANCELLED = "cancelled"
        const val OUTCOME_FAILED = "failed"
        private const val CHANNEL_ID = "transfers"
        private const val NOTIFICATION_ID = 1
        private const val PROGRESS_MAX = 100
        private const val UPDATE_INTERVAL_MILLIS = 500L

        private fun TransferResult.outcome(): String =
            when (this) {
                is TransferResult.Done -> OUTCOME_DONE
                TransferResult.IntoItself -> OUTCOME_INTO_ITSELF
                TransferResult.Cancelled -> OUTCOME_CANCELLED
                TransferResult.Failed -> OUTCOME_FAILED
            }
    }
}
