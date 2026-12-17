// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.prauga.files.common.WhileScreenSubscribed
import org.prauga.files.core.data.DisplayOptionsRepository
import org.prauga.files.core.model.DisplayOptions
import org.prauga.files.core.model.ThemeMode

@HiltViewModel
class SettingsViewModel @Inject constructor(private val options: DisplayOptionsRepository) :
    ViewModel() {
    val state: StateFlow<DisplayOptions> =
        options.options.stateIn(
            viewModelScope,
            WhileScreenSubscribed,
            DisplayOptions(),
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { options.update { it.copy(themeMode = mode) } }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { options.update { it.copy(dynamicColor = enabled) } }
    }

    fun setShowHidden(show: Boolean) {
        viewModelScope.launch { options.update { it.copy(showHidden = show) } }
    }
}
