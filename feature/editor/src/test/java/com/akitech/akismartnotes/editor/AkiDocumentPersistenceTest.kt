package com.akitech.akismartnotes.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AkiDocumentPersistenceTest {
    @Test fun legacyEnvelopeIsMigratedAndSubsequentWritesUseAkiCodec() {
        val legacy = EditorDocumentCodec.encode(
            EditorDocumentEnvelope(
                richTextJson = """{"type":"doc","content":[{"type":"paragraph","content":[{"type":"text","text":"Body"}]}]}""",
                tasks = TaskListDocument(items = listOf(TaskItem(id = "old-task", text = "Action", checked = true))),
            ),
        )

        val snapshot = AkiDocumentPersistence.read(legacy)
        val stored = AkiDocumentPersistence.write(snapshot)
        val reopened = AkiDocumentPersistence.read(stored)

        assertTrue(stored.startsWith("AKI_DOCUMENT_V1:"))
        assertEquals(snapshot, reopened)
        assertEquals(listOf("Action", "Body"), reopened.document.blocks.map { it.text })
        assertTrue((reopened.document.blocks.first() as AkiTaskBlock).checked)
    }

    @Test fun alreadyMigratedDocumentsRemainStableAcrossAutosaveReopen() {
        val paragraph = AkiParagraphBlock(id = "p", text = "Offline note")
        val original = AkiEditorSnapshot(AkiDocument(listOf(paragraph)), AkiCaret("p", 5))
        assertEquals(original, AkiDocumentPersistence.read(AkiDocumentPersistence.write(original)))
    }
}
