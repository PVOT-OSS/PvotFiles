// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.prauga.files.core.data.TextFileRepository
import org.prauga.files.core.model.TextFileRead

@HiltViewModel
class TextEditorViewModel
@Inject
constructor(savedStateHandle: SavedStateHandle, private val files: TextFileRepository) :
    ViewModel() {

    private val path: String =
        requireNotNull(savedStateHandle.get<String>(TextEditorActivity.EXTRA_PATH)) {
            "TextEditorActivity is started only through intent()"
        }
    private val name = File(path).name

    private val mutableState = MutableStateFlow<TextEditorLoad>(TextEditorLoad.Loading)
    val state: StateFlow<TextEditorLoad> = mutableState.asStateFlow()

    private val effectChannel = Channel<TextEditorEffect>(Channel.BUFFERED)
    val effects: Flow<TextEditorEffect> = effectChannel.receiveAsFlow()

    private var history = EditHistory("")
    private var savedText = ""
    private var savedOnce = false

    init {
        viewModelScope.launch {
            mutableState.value =
                when (val read = files.read(path)) {
                    is TextFileRead.Read -> {
                        history = EditHistory(read.text)
                        savedText = read.text
                        TextEditorLoad.Ready(editorState())
                    }
                    TextFileRead.TooLarge -> TextEditorLoad.TooLarge
                    TextFileRead.NotText -> TextEditorLoad.NotText
                    TextFileRead.Failed -> TextEditorLoad.Failed
                }
        }
    }

    fun onEvent(event: TextEditorEvent) {
        when (event) {
            is TextEditorEvent.Edit -> change { history.edit(event.text) }
            TextEditorEvent.Undo -> change { history.undo() }
            TextEditorEvent.Redo -> change { history.redo() }
            TextEditorEvent.Save -> save(leaving = false, quiet = false)
            TextEditorEvent.Pause -> save(leaving = false, quiet = true)
            TextEditorEvent.Leave -> save(leaving = true, quiet = false)
            TextEditorEvent.Discard -> effectChannel.trySend(TextEditorEffect.Close(savedOnce))
        }
    }

    private fun change(action: () -> Unit) {
        if (mutableState.value !is TextEditorLoad.Ready) return
        action()
        mutableState.value = TextEditorLoad.Ready(editorState())
    }

    private fun save(leaving: Boolean, quiet: Boolean) {
        val text = history.current
        if (mutableState.value !is TextEditorLoad.Ready || text == savedText) {
            if (leaving) effectChannel.trySend(TextEditorEffect.Close(savedOnce))
            return
        }
        setSaving(true)
        viewModelScope.launch {
            val written = files.write(path, text)
            if (written) {
                savedText = text
                savedOnce = true
            }
            setSaving(false)
            when {
                written && leaving -> effectChannel.send(TextEditorEffect.Close(changed = true))
                written && !quiet -> effectChannel.send(TextEditorEffect.Saved)
                !written && !quiet -> effectChannel.send(TextEditorEffect.CannotSave)
                else -> Unit
            }
        }
    }

    private fun setSaving(saving: Boolean) {
        mutableState.update { load ->
            if (load is TextEditorLoad.Ready) {
                TextEditorLoad.Ready(editorState().copy(saving = saving))
            } else {
                load
            }
        }
    }

    private fun editorState() =
        TextEditorUiState(
            name = name,
            text = history.current,
            dirty = history.current != savedText,
            saving = false,
            canUndo = history.canUndo,
            canRedo = history.canRedo,
        )
}
