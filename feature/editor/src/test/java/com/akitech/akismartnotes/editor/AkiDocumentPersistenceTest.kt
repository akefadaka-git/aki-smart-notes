package com.akitech.akismartnotes.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AkiDocumentPersistenceTest {
    private val complexTextKit = """{"type":"doc","attrs":{"page":"one"},"content":[{"type":"paragraph","attrs":{"align":"right"},"content":[{"type":"text","text":"Body","marks":[{"type":"bold","attrs":{"weight":700}}]}]},{"type":"bulletList","content":[{"type":"listItem","content":[{"type":"paragraph","content":[{"type":"text","text":"Nested action"}]}]}]},{"type":"table","attrs":{"layout":"wide"},"content":[{"type":"tableRow","content":[{"type":"tableCell","attrs":{"colspan":2},"content":[{"type":"paragraph","content":[{"type":"text","text":"cell"}]}]}]}]},{"type":"image","attrs":{"url":"content://image","attachmentId":"image-id","name":"photo.png"}}]}"""

    @Test fun legacyEnvelopeMigratesToUnifiedAkiCodecAndReopensWithoutLoss() {
        val legacy = EditorDocumentCodec.encode(
            EditorDocumentEnvelope(
                richTextJson = complexTextKit,
                tasks = TaskListDocument(items = listOf(TaskItem(id = "old-task", text = "Action", checked = true))),
            ),
        )

        val snapshot = AkiDocumentPersistence.read(legacy)
        val stored = AkiDocumentPersistence.write(snapshot)
        val reopened = AkiDocumentPersistence.read(stored)
        val editorProjection = AkiTextKitCompatibilityBridge.toEditorEnvelope(reopened)

        assertTrue(stored.startsWith("AKI_DOCUMENT_V1:"))
        assertEquals(snapshot, reopened)
        assertEquals(complexTextKit, editorProjection.richTextJson)
        assertEquals("Action", editorProjection.tasks.items.single().text)
        assertTrue(editorProjection.tasks.items.single().checked)
    }

    @Test fun autosaveReopenAndFreshEngineInstanceRetainRichTreeAndAttachmentReferences() {
        val firstSave = AkiTextKitCompatibilityBridge.encode(
            complexTextKit,
            TaskListDocument(items = listOf(TaskItem(id = "task-a", text = "Saved action", checked = true))),
        )
        // A new persistence/editor instance simulates closing and reopening after process death.
        val reopenedSnapshot = AkiDocumentPersistence.read(firstSave)
        val reopenedEditor = AkiTextKitCompatibilityBridge.toEditorEnvelope(reopenedSnapshot)
        val secondSave = AkiTextKitCompatibilityBridge.encode(reopenedEditor.richTextJson, reopenedEditor.tasks)
        val afterSecondRestart = AkiTextKitCompatibilityBridge.decode(secondSave)

        assertEquals(complexTextKit, afterSecondRestart.richTextJson)
        assertEquals("Saved action", afterSecondRestart.tasks.items.single().text)
        assertTrue(afterSecondRestart.tasks.items.single().checked)
        assertTrue(AkiTextKitCompatibilityBridge.attachmentReferences(afterSecondRestart.richTextJson)
            .any { it.attachmentId == "image-id" && it.url == "content://image" })
    }

    @Test fun editingChecklistDoesNotRewriteOrDiscardTextKitContent() {
        val original = AkiTextKitCompatibilityBridge.encode(
            complexTextKit,
            TaskListDocument(items = listOf(TaskItem(id = "task-b", text = "Before"))),
        )
        val envelope = AkiTextKitCompatibilityBridge.decode(original)
        val changedTasks = TaskListEditorEngine.updateText(envelope.tasks, "task-b", "After")
        val saved = AkiTextKitCompatibilityBridge.encode(envelope.richTextJson, changedTasks)
        val reopened = AkiTextKitCompatibilityBridge.decode(saved)

        assertEquals(complexTextKit, reopened.richTextJson)
        assertEquals("After", reopened.tasks.items.single().text)
    }

    @Test fun alreadyMigratedDocumentsRemainStableAcrossAutosaveReopen() {
        val paragraph = AkiParagraphBlock(id = "p", text = "Offline note")
        val original = AkiEditorSnapshot(AkiDocument(listOf(paragraph)), AkiCaret("p", 5))
        assertEquals(original, AkiDocumentPersistence.read(AkiDocumentPersistence.write(original)))
    }
    @Test fun engineDrivenChecklistEditsPersistWithStableIdsAndOpaqueTextKitPayload() {
        val rich = complexTextKit
        val legacy = AkiTextKitCompatibilityBridge.encode(rich, TaskListDocument())
        // bridge.encode returns the versioned AKI persistence format; read it through the persistence codec.
        val migrated = AkiDocumentPersistence.read(legacy)
        val paragraph = AkiParagraphBlock(id = "insertion-point", text = "Notes")
        val seeded = migrated.copy(
            document = AkiDocument(migrated.document.blocks + paragraph),
            caret = AkiCaret(paragraph.id, paragraph.text.length),
        )
        val engine = AkiDocumentEngine(seeded)

        val inserted = engine.insertChecklistAtCaret()
        val task = inserted.snapshot.document.blocks.filterIsInstance<AkiTaskBlock>().single()
        engine.setCaret(task.id, 0)
        engine.replaceText(task.id, 0, 0, "Review draft")
        engine.toggleTask(task.id)

        val durable = AkiDocumentPersistence.write(engine.snapshot)
        val reopened = AkiDocumentPersistence.read(durable)
        val projection = AkiTextKitCompatibilityBridge.toEditorEnvelope(reopened)

        assertEquals(rich, projection.richTextJson)
        assertEquals("Review draft", projection.tasks.items.first { it.id == task.id }.text)
        assertTrue(projection.tasks.items.first { it.id == task.id }.checked)
        assertEquals(task.id, projection.tasks.items.first { it.id == task.id }.id)
        assertTrue(engine.undo())
        assertTrue(!(engine.snapshot.document.blocks.filterIsInstance<AkiTaskBlock>().single().checked))
        assertTrue(engine.redo())
        assertTrue(engine.snapshot.document.blocks.filterIsInstance<AkiTaskBlock>().single().checked)
    }

}
