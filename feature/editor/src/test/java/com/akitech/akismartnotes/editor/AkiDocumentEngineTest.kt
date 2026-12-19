package com.akitech.akismartnotes.editor

import org.junit.Assert.*
import org.junit.Test

class AkiDocumentEngineTest {
    private fun engine(blocks: List<AkiDocumentBlock>, blockId: String, offset: Int) =
        AkiDocumentEngine(AkiEditorSnapshot(AkiDocument(blocks), AkiCaret(blockId, offset)))

    @Test fun checklistInsertionAtCaretKeepsTextOnBothSidesInDocumentOrder() {
        val paragraph = AkiParagraphBlock(id = "p1", text = "alpha omega")
        val editor = engine(listOf(paragraph), "p1", 6)

        val result = editor.insertChecklistAtCaret()

        assertTrue(result.changed)
        assertEquals(3, result.snapshot.document.blocks.size)
        assertEquals("alpha ", (result.snapshot.document.blocks[0] as AkiParagraphBlock).text)
        val task = result.snapshot.document.blocks[1] as AkiTaskBlock
        assertEquals("", task.text)
        assertFalse(task.checked)
        assertEquals("omega", (result.snapshot.document.blocks[2] as AkiParagraphBlock).text)
        assertEquals(AkiCaret(task.id, 0), result.snapshot.caret)
        assertTrue(editor.canUndo)
    }

    @Test fun checkboxToggleIsOneUndoableDocumentTransaction() {
        val task = AkiTaskBlock(id = "task", text = "Call the team")
        val editor = engine(listOf(task), task.id, 4)

        assertTrue(editor.toggleTask(task.id).changed)
        assertTrue((editor.snapshot.document.blocks.single() as AkiTaskBlock).checked)
        assertTrue(editor.undo())
        assertFalse((editor.snapshot.document.blocks.single() as AkiTaskBlock).checked)
        assertEquals(AkiCaret(task.id, 4), editor.snapshot.caret)
        assertTrue(editor.redo())
        assertTrue((editor.snapshot.document.blocks.single() as AkiTaskBlock).checked)
    }

    @Test fun enterSplitsTaskAtCaretAndContinuesWithNewTask() {
        val task = AkiTaskBlock(
            id = "task",
            text = "Prepare agenda",
            formatting = listOf(AkiFormatRange(0, 7, "bold"), AkiFormatRange(8, 13, "italic")),
        )
        val editor = engine(listOf(task), task.id, 8)

        val result = editor.enter(task.id)

        assertEquals(listOf("Prepare ", "agenda"), result.snapshot.document.blocks.map { it.text })
        assertTrue(result.snapshot.document.blocks.all { it is AkiTaskBlock })
        assertEquals(listOf(AkiFormatRange(0, 7, "bold")), result.snapshot.document.blocks[0].formatting)
        assertEquals(listOf(AkiFormatRange(0, 5, "italic")), result.snapshot.document.blocks[1].formatting)
        assertEquals(result.snapshot.document.blocks[1].id, result.snapshot.caret.blockId)
        assertEquals(0, result.snapshot.caret.offset)
    }

    @Test fun enterOnEmptyTaskConvertsItToParagraphAndExitsChecklist() {
        val task = AkiTaskBlock(id = "task", text = "")
        val editor = engine(listOf(task), task.id, 0)

        val result = editor.enter(task.id)

        assertTrue(result.changed)
        assertTrue(result.snapshot.document.blocks.single() is AkiParagraphBlock)
        assertEquals(task.id, result.snapshot.document.blocks.single().id)
        assertEquals(AkiCaret(task.id, 0), result.snapshot.caret)
    }

    @Test fun backspaceAtStartRemovesEmptyTaskAndKeepsAdjacentBlocks() {
        val before = AkiParagraphBlock(id = "before", text = "Keep")
        val task = AkiTaskBlock(id = "task", text = "")
        val after = AkiParagraphBlock(id = "after", text = "Next")
        val editor = engine(listOf(before, task, after), task.id, 0)

        val result = editor.backspaceAtTaskStart(task.id)

        assertTrue(result.changed)
        assertEquals(listOf("before", "after"), result.snapshot.document.blocks.map { it.id })
        assertEquals(AkiCaret("before", 4), result.snapshot.caret)
    }

    @Test fun backspaceAtStartDemotesNonEmptyTaskWithoutLosingFormatting() {
        val task = AkiTaskBlock(
            id = "task",
            text = "Private decision",
            checked = true,
            formatting = listOf(AkiFormatRange(0, 7, "bold"), AkiFormatRange(8, 16, "italic")),
        )
        val editor = engine(listOf(task), task.id, 0)

        val result = editor.backspaceAtTaskStart(task.id)

        val paragraph = result.snapshot.document.blocks.single() as AkiParagraphBlock
        assertEquals("Private decision", paragraph.text)
        assertEquals(task.formatting, paragraph.formatting)
        assertEquals(AkiCaret(task.id, 0), result.snapshot.caret)
    }

    @Test fun backspaceAwayFromTaskStartDoesNotChangeDocumentOrHistory() {
        val task = AkiTaskBlock(id = "task", text = "Keep")
        val editor = engine(listOf(task), task.id, 2)
        val before = editor.snapshot

        val result = editor.backspaceAtTaskStart(task.id)

        assertFalse(result.changed)
        assertEquals(before, editor.snapshot)
        assertFalse(editor.canUndo)
    }

    @Test fun mixedFormattingSurvivesInsertionAndTextEdits() {
        val paragraph = AkiParagraphBlock(
            id = "p",
            text = "bold plain italic",
            formatting = listOf(AkiFormatRange(0, 4, "bold"), AkiFormatRange(11, 17, "italic")),
        )
        val editor = engine(listOf(paragraph), "p", 9)

        editor.insertChecklistAtCaret()
        val left = editor.snapshot.document.blocks.first() as AkiParagraphBlock
        val right = editor.snapshot.document.blocks.last() as AkiParagraphBlock
        assertEquals(listOf(AkiFormatRange(0, 4, "bold")), left.formatting)
        assertEquals(listOf(AkiFormatRange(2, 8, "italic")), right.formatting)

        val edit = engine(listOf(paragraph), "p", 4)
        edit.replaceText("p", 4, 4, "!")
        assertEquals(listOf(AkiFormatRange(0, 4, "bold"), AkiFormatRange(12, 18, "italic")),
            edit.snapshot.document.blocks.single().formatting)
    }

    @Test fun autosaveReopenPreservesOrderedBlocksCheckedStateFormattingAndCaret() {
        val paragraph = AkiParagraphBlock(
            id = "p1",
            text = "Minutes",
            formatting = listOf(AkiFormatRange(0, 7, "bold")),
        )
        val task = AkiTaskBlock(
            id = "t1",
            text = "Send the summary",
            checked = true,
            formatting = listOf(AkiFormatRange(0, 4, "italic")),
        )
        val embed = AkiEmbedBlock(id = "e1", embedType = "table", payload = "{rows:2}", label = "Meeting table")
        val original = AkiEditorSnapshot(AkiDocument(listOf(paragraph, task, embed)), AkiCaret("t1", 6))

        val reopened = AkiDocumentCodec.decode(AkiDocumentCodec.encode(original))

        assertEquals(original, reopened)
        assertEquals(listOf("p1", "t1", "e1"), reopened.document.blocks.map { it.id })
        assertTrue((reopened.document.blocks[1] as AkiTaskBlock).checked)
    }

    @Test fun codecSupportsLongNotesBeyondModifiedUtfEightLimit() {
        val text = "አ".repeat(80_000)
        val paragraph = AkiParagraphBlock(id = "long", text = text)
        val original = AkiEditorSnapshot(AkiDocument(listOf(paragraph)), AkiCaret("long", text.length))

        assertEquals(original, AkiDocumentCodec.decode(AkiDocumentCodec.encode(original)))
    }
    @Test fun formattingMutationIsUndoableAndRedoable() {
        val paragraph = AkiParagraphBlock(id = "p", text = "AKI notes")
        val editor = engine(listOf(paragraph), "p", 4)

        val formatted = editor.applyFormat("p", 0, 3, "bold")
        assertEquals(listOf(AkiFormatRange(0, 3, "bold")), formatted.snapshot.document.blocks.single().formatting)
        assertTrue(editor.undo())
        assertTrue((editor.snapshot.document.blocks.single() as AkiParagraphBlock).formatting.isEmpty())
        assertTrue(editor.redo())
        assertEquals(listOf(AkiFormatRange(0, 3, "bold")), editor.snapshot.document.blocks.single().formatting)
    }
}
