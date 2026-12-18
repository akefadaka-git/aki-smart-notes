package com.akitech.akismartnotes.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AkiLegacyDocumentAdapterTest {
    @Test fun migratesLegacyChecklistBeforeTextKitBlocksWithoutLosingStateOrFormatting() {
        val tasks = TaskListDocument(
            items = listOf(
                TaskItem(id = "task-1", text = "Review minutes", checked = true,
                    formatting = listOf(InlineFormatRange(0, 6, "bold"))),
                TaskItem(id = "task-2", text = "Follow up", checked = false),
            ),
            checklistMode = true,
        )
        val rich = """{"type":"doc","content":[{"type":"paragraph","content":[{"type":"text","text":"Hello ","marks":[{"type":"bold"}]},{"type":"text","text":"world"}]},{"type":"image","attrs":{"url":"content://image","name":"photo.png"}}]}"""
        val migrated = AkiLegacyDocumentAdapter.migrate(EditorDocumentCodec.encode(EditorDocumentEnvelope(rich, tasks)))
        val blocks = migrated.document.blocks

        assertEquals(4, blocks.size)
        val first = blocks[0] as AkiTaskBlock
        assertEquals("Review minutes", first.text)
        assertTrue(first.checked)
        assertEquals(listOf(AkiFormatRange(0, 6, "bold")), first.formatting)
        assertEquals("Follow up", blocks[1].text)
        val paragraph = blocks[2] as AkiParagraphBlock
        assertEquals("Hello world", paragraph.text)
        assertEquals(listOf(AkiFormatRange(0, 6, "bold")), paragraph.formatting)
        val image = blocks[3] as AkiEmbedBlock
        assertEquals("image", image.embedType)
        assertTrue(image.payload.contains("content://image"))
    }

    @Test fun preservesUnsupportedTextKitNodesAsOpaquePayloads() {
        val raw = """{"type":"doc","content":[{"type":"customWidget","attrs":{"value":"keep-me"}}]}"""
        val migrated = AkiLegacyDocumentAdapter.migrate(raw)
        val opaque = migrated.document.blocks.single() as AkiEmbedBlock

        assertEquals("legacy-textkit-node:customWidget", opaque.embedType)
        assertTrue(opaque.payload.contains("keep-me"))
    }

    @Test fun invalidLegacyJsonIsRetainedVerbatimInsteadOfSilentlyDiscarded() {
        val raw = "{not-valid-json"
        val migrated = AkiLegacyDocumentAdapter.migrate(raw)
        val opaque = migrated.document.blocks.single() as AkiEmbedBlock

        assertEquals(raw, AkiLegacyDocumentAdapter.legacyJsonPayload(opaque))
    }

    @Test fun rawTextKitJsonAndEmptyLegacyDocumentAreAccepted() {
        val raw = """{"type":"doc","content":[{"type":"paragraph","content":[{"type":"text","text":"legacy"}]}]}"""
        assertEquals("legacy", AkiLegacyDocumentAdapter.migrate(raw).document.blocks.single().text)
        assertTrue(AkiLegacyDocumentAdapter.migrate(null).document.blocks.single() is AkiParagraphBlock)
    }
}
