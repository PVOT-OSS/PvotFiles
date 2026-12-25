// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.editor

/**
 * The edits of one document, for undo and redo. Typing joins the previous step, so undo takes back
 * a word or a pasted block rather than one letter; [limit] bounds the memory it holds.
 */
class EditHistory(initial: String, private val limit: Int = DEFAULT_LIMIT) {
    private val undo = ArrayDeque<String>()
    private val redo = ArrayDeque<String>()

    var current: String = initial
        private set

    val canUndo: Boolean
        get() = undo.isNotEmpty()

    val canRedo: Boolean
        get() = redo.isNotEmpty()

    fun edit(text: String) {
        if (text == current) return
        if (startsNewStep(current, text)) {
            undo.addLast(current)
            if (undo.size > limit) undo.removeFirst()
        }
        redo.clear()
        current = text
    }

    fun undo(): String {
        val previous = undo.removeLastOrNull() ?: return current
        redo.addLast(current)
        current = previous
        return current
    }

    fun redo(): String {
        val next = redo.removeLastOrNull() ?: return current
        undo.addLast(current)
        current = next
        return current
    }

    private fun startsNewStep(before: String, after: String): Boolean =
        undo.isEmpty() ||
            after.length - before.length != 1 ||
            after[before.commonPrefixWith(after).length].isWhitespace()

    companion object {
        const val DEFAULT_LIMIT = 200
    }
}
