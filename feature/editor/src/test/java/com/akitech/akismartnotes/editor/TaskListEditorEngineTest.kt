package com.akitech.akismartnotes.editor

import org.junit.Assert.*
import org.junit.Test

class TaskListEditorEngineTest {
    @Test fun insertsRealTaskNodeWithoutMarkdownMarkers() {
        val inserted = TaskListEditorEngine.insert(TaskListDocument())
        assertEquals(1, inserted.document.items.size)
        assertTrue(inserted.document.checklistMode)
        assertEquals("", inserted.document.items.single().text)
        assertFalse(inserted.document.items.single().checked)
    }

    @Test fun checkboxToggleChangesPersistedBoolean() {
        val inserted = TaskListEditorEngine.insert(TaskListDocument())
        val id = inserted.focusTaskId!!
        val checked = TaskListEditorEngine.toggle(inserted.document, id)
        assertTrue(checked.items.single().checked)
        assertFalse(TaskListEditorEngine.toggle(checked, id).items.single().checked)
    }

    @Test fun enterContinuesNonEmptyTaskWithSibling() {
        val first = TaskItem(text = "Prepare notes")
        val result = TaskListEditorEngine.enter(TaskListDocument(listOf(first), true), first.id)
        assertEquals(listOf("Prepare notes", ""), result.document.items.map { it.text })
        assertEquals(2, result.document.items.size)
        assertEquals(result.document.items[1].id, result.focusTaskId)
        assertTrue(result.document.checklistMode)
    }

    @Test fun enterOnEmptyTaskExitsChecklistMode() {
        val first = TaskItem(text = "Completed thought")
        val empty = TaskItem()
        val result = TaskListEditorEngine.enter(TaskListDocument(listOf(first, empty), true), empty.id)
        assertEquals(listOf(first, empty.copy(isChecklistItem = false)), result.document.items)
        assertFalse(result.document.checklistMode)
        assertTrue(result.exitChecklist)
        assertEquals(empty.id, result.focusTaskId)
    }

    @Test fun backspaceAtStartOfEmptyTaskRemovesIt() {
        val first = TaskItem(text = "Keep")
        val empty = TaskItem()
        val result = TaskListEditorEngine.backspace(TaskListDocument(listOf(first, empty), true), empty.id, 0)
        assertEquals(listOf(first, empty.copy(isChecklistItem = false)), result.document.items)
        assertFalse(result.document.checklistMode)
        assertEquals(empty.id, result.focusTaskId)
    }

    @Test fun backspaceAwayFromStartDoesNotMutateDocument() {
        val item = TaskItem(text = "Keep this task")
        val document = TaskListDocument(listOf(item), true)
        assertEquals(document, TaskListEditorEngine.backspace(document, item.id, 3).document)
    }

    @Test fun backspaceAtStartDemotesNonEmptyTaskWithoutLosingTextOrFormatting() {
        val item = TaskItem(
            text = "Preserve this",
            formatting = listOf(InlineFormatRange(0, 8, "bold")),
        )
        val result = TaskListEditorEngine.backspace(TaskListDocument(listOf(item), true), item.id, 0)
        val paragraph = result.document.items.single()
        assertFalse(paragraph.isChecklistItem)
        assertEquals(item.text, paragraph.text)
        assertEquals(item.formatting, paragraph.formatting)
        assertFalse(result.document.checklistMode)
    }

    @Test fun inlineFormattingRangesSurviveTaskEditsAndSerialization() {
        val item = TaskItem(
            text = "Bold and italic",
            formatting = listOf(InlineFormatRange(0, 4, "bold"), InlineFormatRange(9, 15, "italic")),
        )
        val envelope = EditorDocumentEnvelope("{\"type\":\"doc\",\"content\":[{\"type\":\"paragraph\"}]}", TaskListDocument(listOf(item), true))
        val reopened = EditorDocumentCodec.decode(EditorDocumentCodec.encode(envelope))
        assertEquals(envelope, reopened)
        assertEquals(listOf("bold", "italic"), reopened.tasks.items.single().formatting.map { it.kind })
    }

    @Test fun autosaveAndReopenPreserveRichTextAndCheckedTasks() {
        val richText = "{\"type\":\"doc\",\"content\":[{\"type\":\"paragraph\",\"content\":[{\"type\":\"text\",\"text\":\"Keep **formatting**\"}]}]}"
        val item = TaskItem(text = "Persist me", checked = true)
        val saved = EditorDocumentCodec.encode(EditorDocumentEnvelope(richText, TaskListDocument(listOf(item), true)))
        val reopened = EditorDocumentCodec.decode(saved)
        assertEquals(richText, reopened.richTextJson)
        assertEquals(item, reopened.tasks.items.single())
        assertTrue(reopened.tasks.checklistMode)
    }

    @Test fun autosavePayloadChangesWhenCheckboxIsToggledAndReopensChecked() {
        val inserted = TaskListEditorEngine.insert(TaskListDocument())
        val taskId = inserted.focusTaskId!!
        val uncheckedPayload = EditorDocumentCodec.encode(
            EditorDocumentEnvelope("{\"type\":\"doc\",\"content\":[]}", inserted.document),
        )
        val checkedDocument = TaskListEditorEngine.toggle(inserted.document, taskId)
        val checkedPayload = EditorDocumentCodec.encode(
            EditorDocumentEnvelope("{\"type\":\"doc\",\"content\":[]}", checkedDocument),
        )

        assertNotEquals(uncheckedPayload, checkedPayload)
        assertTrue(EditorDocumentCodec.decode(checkedPayload).tasks.items.single().checked)
    }

    @Test fun legacyTextKitJsonRemainsReadable() {
        val legacy = "{\"type\":\"doc\",\"content\":[]}"
        assertEquals(legacy, EditorDocumentCodec.decode(legacy).richTextJson)
        assertTrue(EditorDocumentCodec.decode(legacy).tasks.items.isEmpty())
    }
}
