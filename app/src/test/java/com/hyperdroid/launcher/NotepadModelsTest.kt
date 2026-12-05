package com.hyperdroid.launcher.notepad

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class NotepadModelsTest {

    @Test
    fun computeLineAndColumn_tracksMultilineCursorAccurately() {
        val sample = "Line1\nLine2\nABCDE"
        assertEquals(1 to 1, computeLineAndColumn(sample, 0))
        assertEquals(1 to 6, computeLineAndColumn(sample, 5))
        assertEquals(2 to 1, computeLineAndColumn(sample, 6))
        assertEquals(3 to 4, computeLineAndColumn(sample, 15))
    }

    @Test
    fun applyTextInsertionAtSelection_replacesSelectedRangeAndAdvancesCursor() {
        val initial = TextFieldValue("Hello world", selection = TextRange(6, 11))
        val updated = applyTextInsertionAtSelection(initial, "HyperDroid")

        assertEquals("Hello HyperDroid", updated.text)
        assertEquals(TextRange(16, 16), updated.selection)
    }
}
