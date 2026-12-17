// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.space

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.prauga.files.core.data.AppCacheRepository

@HiltViewModel
class ManageSpaceViewModel @Inject constructor(private val cache: AppCacheRepository) :
    ViewModel() {
    private val clearedChannel = Channel<Unit>(Channel.BUFFERED)
    val cacheCleared: Flow<Unit> = clearedChannel.receiveAsFlow()

    fun clearCache() {
        viewModelScope.launch {
            cache.clear()
            clearedChannel.send(Unit)
        }
    }
}
