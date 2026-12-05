package com.hyperdroid.launcher.notepad

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

@Immutable
data class NotepadState(
    val filePath: String? = null,
    val fileName: String = "Untitled.txt",
    val textFieldValue: TextFieldValue = TextFieldValue(""),
    val isDirty: Boolean = false,
    val undoStack: List<TextFieldValue> = emptyList(),
    val statusMessage: String? = null
) {
    val characterCount: Int
        get() = textFieldValue.text.length

    val cursorLineColumn: Pair<Int, Int>
        get() = computeLineAndColumn(
            text = textFieldValue.text,
            cursorPosition = textFieldValue.selection.start
        )

    val canUndo: Boolean
        get() = undoStack.isNotEmpty()
}

fun computeLineAndColumn(text: String, cursorPosition: Int): Pair<Int, Int> {
    val safeCursor = cursorPosition.coerceIn(0, text.length)
    var line = 1
    var col = 1
    for (i in 0 until safeCursor) {
        if (text[i] == '\n') {
            line++
            col = 1
        } else {
            col++
        }
    }
    return line to col
}

fun applyTextInsertionAtSelection(
    current: TextFieldValue,
    inserted: String
): TextFieldValue {
    val min = minOf(current.selection.start, current.selection.end).coerceIn(0, current.text.length)
    val max = maxOf(current.selection.start, current.selection.end).coerceIn(0, current.text.length)
    val updatedText = buildString {
        append(current.text.substring(0, min))
        append(inserted)
        append(current.text.substring(max))
    }
    val nextCursor = min + inserted.length
    return TextFieldValue(
        text = updatedText,
        selection = TextRange(nextCursor, nextCursor)
    )
}
