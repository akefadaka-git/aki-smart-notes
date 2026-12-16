package com.akitech.akismartnotes.editor

/**
 * Small, deterministic Markdown editing operations used by the editor toolbar.
 * Content remains plain UTF-8 text so existing notes remain readable and portable.
 */
object MarkdownEditorActions {
    fun wrapSelection(text: String, start: Int, end: Int, prefix: String, suffix: String = prefix): EditResult {
        val safeStart = start.coerceIn(0, text.length)
        val safeEnd = end.coerceIn(safeStart, text.length)
        val selected = text.substring(safeStart, safeEnd).ifEmpty { "text" }
        val replacement = prefix + selected + suffix
        val updated = text.replaceRange(safeStart, safeEnd, replacement)
        val selectionStart = safeStart + prefix.length
        return EditResult(updated, selectionStart, selectionStart + selected.length)
    }

    fun prefixCurrentLine(text: String, cursor: Int, prefix: String): EditResult {
        val safeCursor = cursor.coerceIn(0, text.length)
        val lineStart = if (safeCursor == 0) 0 else {
            text.lastIndexOf('\n', safeCursor - 1).let { if (it < 0) 0 else it + 1 }
        }
        val updated = text.replaceRange(lineStart, lineStart, prefix)
        return EditResult(updated, safeCursor + prefix.length, safeCursor + prefix.length)
    }

    fun insertTable(text: String, cursor: Int): EditResult {
        val safeCursor = cursor.coerceIn(0, text.length)
        val table = "| Column 1 | Column 2 |\n| --- | --- |\n| Value | Value |"
        val separator = if (safeCursor > 0 && text[safeCursor - 1] != '\n') "\n\n" else ""
        val insertion = separator + table + "\n"
        val updated = text.replaceRange(safeCursor, safeCursor, insertion)
        val selection = safeCursor + insertion.length
        return EditResult(updated, selection, selection)
    }

    data class EditResult(val text: String, val selectionStart: Int, val selectionEnd: Int)
}
