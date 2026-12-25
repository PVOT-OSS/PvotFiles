// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.common

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.prauga.pvot.designsystem.components.PvotSheetItem
import org.prauga.files.R
import org.prauga.files.core.model.ArchiveFormat
import org.prauga.files.core.model.FileEntry

@Composable
fun FileActionsSheet(
    entry: FileEntry?,
    launcher: FileLauncher,
    onDismiss: () -> Unit,
    onRename: ((FileEntry) -> Unit)? = null,
    onDelete: ((FileEntry) -> Unit)? = null,
    onCopy: ((FileEntry) -> Unit)? = null,
    onMove: ((FileEntry) -> Unit)? = null,
    onTags: ((FileEntry) -> Unit)? = null,
    onInfo: ((FileEntry) -> Unit)? = null,
    onCompress: ((FileEntry) -> Unit)? = null,
    onExtract: ((FileEntry) -> Unit)? = null,
    onMoveToSafe: ((FileEntry) -> Unit)? = null,
    isFavourite: Boolean = false,
    onToggleFavourite: ((FileEntry) -> Unit)? = null,
) {
    var shown by remember { mutableStateOf(entry) }
    if (entry != null) shown = entry
    val target = shown
    FilesBottomSheet(visible = entry != null, onDismissRequest = onDismiss, title = target?.name) {
        if (target is FileEntry.File) LaunchActions(target, launcher, onDismiss)
        if (target != null) {
            EntryAction(R.string.action_copy, R.drawable.ic_copy, target, onCopy, onDismiss)
            EntryAction(R.string.action_move, R.drawable.ic_move, target, onMove, onDismiss)
            EntryAction(
                R.string.action_compress,
                R.drawable.ic_archive,
                target,
                onCompress,
                onDismiss,
            )
            if (target is FileEntry.File && ArchiveFormat.of(target.name) != null) {
                EntryAction(
                    R.string.action_extract,
                    R.drawable.ic_unarchive,
                    target,
                    onExtract,
                    onDismiss,
                )
            }
            EntryAction(
                if (isFavourite) R.string.favourite_remove else R.string.favourite_add,
                if (isFavourite) R.drawable.ic_star else R.drawable.ic_star_border,
                target,
                onToggleFavourite,
                onDismiss,
            )
            if (target is FileEntry.File) {
                EntryAction(
                    R.string.action_move_to_safe,
                    R.drawable.ic_lock,
                    target,
                    onMoveToSafe,
                    onDismiss,
                )
            }
            EntryAction(R.string.action_tags, R.drawable.ic_tag, target, onTags, onDismiss)
            EntryAction(R.string.action_rename, R.drawable.ic_rename, target, onRename, onDismiss)
            EntryAction(R.string.action_info, R.drawable.ic_info, target, onInfo, onDismiss)
            EntryAction(
                R.string.action_delete,
                R.drawable.ic_delete,
                target,
                onDelete,
                onDismiss,
                destructive = true,
            )
        }
    }
}

@Composable
private fun LaunchActions(target: FileEntry.File, launcher: FileLauncher, onDismiss: () -> Unit) {
    Action(R.string.action_open_with, R.drawable.ic_open_with) {
        launcher.openWith(target)
        onDismiss()
    }
    Action(R.string.action_share, R.drawable.ic_share) {
        launcher.share(target)
        onDismiss()
    }
}

@Composable
private fun EntryAction(
    title: Int,
    @DrawableRes icon: Int,
    target: FileEntry,
    action: ((FileEntry) -> Unit)?,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    if (action != null) {
        Action(title, icon, destructive) {
            onDismiss()
            action(target)
        }
    }
}

@Composable
private fun Action(
    title: Int,
    @DrawableRes icon: Int,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    PvotSheetItem(
        title = stringResource(title),
        onClick = onClick,
        icon = { Icon(painterResource(icon), contentDescription = null) },
        destructive = destructive,
    )
}
