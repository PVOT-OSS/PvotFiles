// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.files.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditHistoryTest {

    private fun EditHistory.type(text: String) {
        text.forEach { edit(current + it) }
    }

    @Test
    fun undoTakesBackAWordAtATime() {
        val history = EditHistory("")
        history.type("hello world")

        assertEquals("hello", history.undo())
        assertEquals("", history.undo())
        assertFalse(history.canUndo)
    }

    @Test
    fun redoReappliesWhatWasUndone() {
        val history = EditHistory("a")
        history.edit("a pasted block")
        history.undo()

        assertTrue(history.canRedo)
        assertEquals("a pasted block", history.redo())
        assertFalse(history.canRedo)
    }

    @Test
    fun aNewEditClearsRedo() {
        val history = EditHistory("one")
        history.edit("one two")
        history.undo()
        history.edit("one three")

        assertFalse(history.canRedo)
    }

    @Test
    fun aSpaceTypedMidTextStartsAStep() {
        val history = EditHistory("ab")
        history.edit("axb")
        history.edit("ax b")

        assertEquals("axb", history.undo())
        assertEquals("ab", history.undo())
    }

    @Test
    fun keepsAtMostTheLimit() {
        val history = EditHistory("", limit = 2)
        history.edit("one")
        history.edit("one two three")
        history.edit("")

        history.undo()
        history.undo()
        assertFalse(history.canUndo)
        assertEquals("one", history.current)
    }

    @Test
    fun ignoresAnEditThatChangesNothing() {
        val history = EditHistory("same")
        history.edit("same")

        assertFalse(history.canUndo)
    }
}
