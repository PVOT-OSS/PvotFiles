// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.browse

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.flow.Flow
import org.prauga.files.R
import org.prauga.files.common.operationMessages
import org.prauga.files.common.transferMessages
import org.prauga.files.transfer.ArchiveOperation

@Composable
internal fun BrowseEffects(
    effects: Flow<BrowseEffect>,
    snackbar: SnackbarHostState,
    onEvent: (BrowseEvent) -> Unit,
) {
    val messages = operationMessages()
    val trashedMessage = stringResource(R.string.moved_to_trash)
    val undo = stringResource(R.string.undo)
    val transferMessages = transferMessages()
    val resources = LocalResources.current
    val movedToSafe = stringResource(R.string.safe_moved_in)
    val compressedMessage = stringResource(R.string.archive_compressed)
    val extractedMessage = stringResource(R.string.archive_extracted)
    val failedMessage = stringResource(R.string.operation_failed)
    val safeNeedsSetup = stringResource(R.string.safe_needs_setup)
    LaunchedEffect(effects) {
        effects.collect { effect ->
            when (effect) {
                is BrowseEffect.OperationFailed ->
                    snackbar.showSnackbar(messages.getValue(effect.result))
                is BrowseEffect.TransferFinished ->
                    snackbar.showSnackbar(transferMessages.getValue(effect.kind to effect.outcome))
                BrowseEffect.MovedToSafe -> snackbar.showSnackbar(movedToSafe)
                is BrowseEffect.ArchiveFinished ->
                    snackbar.showSnackbar(
                        when {
                            !effect.succeeded -> failedMessage
                            effect.operation == ArchiveOperation.Compress -> compressedMessage
                            else -> extractedMessage
                        }
                    )
                BrowseEffect.SafeFolderNeedsSetup -> snackbar.showSnackbar(safeNeedsSetup)
                is BrowseEffect.Trashed -> {
                    val message =
                        if (effect.names.size == 1) {
                            trashedMessage.format(effect.names.first())
                        } else {
                            resources.getQuantityString(
                                R.plurals.moved_to_trash_count,
                                effect.names.size,
                                effect.names.size,
                            )
                        }
                    val result = snackbar.showSnackbar(message, actionLabel = undo)
                    if (result == SnackbarResult.ActionPerformed) {
                        onEvent(BrowseEvent.Restore(effect.trashIds))
                    }
                }
            }
        }
    }
}
