package com.akitech.akismartnotes.editor

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AkiLegacyDocumentAdapterTest {
    @Test fun preservesCompleteTextKitTreeIncludingMarksAttrsNestedListsTablesImagesAndLinks() {
        val rich = """{"type":"doc","attrs":{"documentId":"d-1","custom":{"flag":true}},"content":[{"type":"paragraph","attrs":{"align":"center","customAttr":"keep"},"content":[{"type":"text","text":"Read this","marks":[{"type":"bold","attrs":{"weight":700}},{"type":"link","attrs":{"href":"https://example.test","target":"_blank","rel":"noopener"}}]}]},{"type":"bulletList","attrs":{"tight":true},"content":[{"type":"listItem","attrs":{"indent":2},"content":[{"type":"paragraph","content":[{"type":"text","text":"Nested"}]},{"type":"orderedList","attrs":{"start":4},"content":[{"type":"listItem","content":[{"type":"paragraph","content":[{"type":"text","text":"Child"}]}]}]}]}]},{"type":"table","attrs":{"layout":"wide","customTableAttr":"x"},"content":[{"type":"tableRow","attrs":{"rowId":"r1"},"content":[{"type":"tableHeader","attrs":{"colspan":2,"colwidth":[120,180]},"content":[{"type":"paragraph","content":[{"type":"text","text":"Header"}]}]}]},{"type":"tableRow","content":[{"type":"tableCell","attrs":{"rowspan":2},"content":[{"type":"paragraph","content":[{"type":"text","text":"Cell"}]}]}]}]},{"type":"image","attrs":{"url":"content://image/1","name":"photo.png","attachmentId":"att-image","mimeType":"image/png","width":640,"height":480}},{"type":"document","attrs":{"url":"content://file/2","name":"minutes.pdf","attachmentId":"att-file","mimeType":"application/pdf","custom":"preserve"}}]}"""
        val legacy = EditorDocumentCodec.encode(
            EditorDocumentEnvelope(
                richTextJson = rich,
                tasks = TaskListDocument(items = listOf(TaskItem(id = "task-1", text = "Review", checked = true))),
            ),
        )

        val migrated = AkiLegacyDocumentAdapter.migrate(legacy)
        val richBlock = migrated.document.blocks.filterIsInstance<AkiEmbedBlock>().single()
        assertEquals("textkit-document", richBlock.embedType)
        assertEquals(rich, richBlock.payload)
        assertEquals("Review", (migrated.document.blocks.first() as AkiTaskBlock).text)
        assertEquals(rich, AkiLegacyDocumentAdapter.legacyJsonPayload(richBlock))
        // JSON semantic round trip is exact, including nested nodes and all extension attributes.
        assertEquals(JSONObject(rich).toString(), JSONObject(richBlock.payload).toString())
    }

    @Test fun attachmentReferencesIncludeImageDocumentAndLinkTargets() {
        val rich = """{"type":"doc","content":[{"type":"image","attrs":{"url":"content://img","attachmentId":"img-1","name":"photo.png","mimeType":"image/png"}},{"type":"document","attrs":{"src":"content://doc","attachmentId":"doc-1","name":"file.pdf"}},{"type":"paragraph","content":[{"type":"text","text":"site","marks":[{"type":"link","attrs":{"href":"https://example.test","target":"_blank"}}]}]}]}"""
        val references = AkiTextKitCompatibilityBridge.attachmentReferences(rich)

        assertTrue(references.any { it.attachmentId == "img-1" && it.url == "content://img" && it.mimeType == "image/png" })
        assertTrue(references.any { it.attachmentId == "doc-1" && it.url == "content://doc" })
        assertTrue(references.any { it.url == "https://example.test" && it.nodeType == "link" })
    }

    @Test fun invalidLegacyJsonIsRetainedVerbatimInsteadOfSilentlyDiscarded() {
        val raw = "{not-valid-json"
        val migrated = AkiLegacyDocumentAdapter.migrate(raw)
        val opaque = migrated.document.blocks.single() as AkiEmbedBlock
        assertEquals(raw, AkiLegacyDocumentAdapter.legacyJsonPayload(opaque))
    }

    @Test fun rawTextKitJsonAndEmptyLegacyDocumentAreAccepted() {
        val raw = """{"type":"doc","content":[{"type":"paragraph","content":[{"type":"text","text":"legacy"}]}]}"""
        val migrated = AkiLegacyDocumentAdapter.migrate(raw)
        val rich = migrated.document.blocks.single() as AkiEmbedBlock
        assertEquals(raw, rich.payload)
        assertTrue(AkiLegacyDocumentAdapter.migrate(null).document.blocks.single() is AkiParagraphBlock)
    }
}
