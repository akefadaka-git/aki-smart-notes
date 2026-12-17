package com.akitech.akismartnotes.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownEditorActionsTest {
    @Test fun wrapsSelectedTextAndPreservesSurroundingContent() {
        val result = MarkdownEditorActions.wrapSelection("hello world", 6, 11, "**")
        assertEquals("hello **world**", result.text)
        assertEquals(8, result.selectionStart)
        assertEquals(13, result.selectionEnd)
    }

    @Test fun insertsChecklistPrefixAtCurrentLine() {
        val result = MarkdownEditorActions.prefixCurrentLine("Title\nTask", 8, "- [ ] ")
        assertEquals("Title\n- [ ] Task", result.text)
    }

    @Test fun insertsMarkdownTableAtCursor() {
        val result = MarkdownEditorActions.insertTable("Notes", 5)
        assertEquals("Notes\n\n| Column 1 | Column 2 |\n| --- | --- |\n| Value | Value |\n", result.text)
    }
}
