package com.akitech.akismartnotes.editor

import java.util.UUID

/**
 * Lossless reader for the legacy editor envelope and TextKit ProseMirror JSON.
 *
 * The entire TextKit document is retained as one opaque payload. This is intentional: flattening
 * ProseMirror nodes into plain paragraphs loses nested lists, node/mark attributes, table cell
 * structure, link metadata and extension nodes. AKI therefore owns the outer ordered document while
 * preserving TextKit's complete JSON tree until native AKI editing has full feature parity.
 */
object AkiLegacyDocumentAdapter {
    fun migrate(raw: String?): AkiEditorSnapshot {
        val legacy = EditorDocumentCodec.decode(raw)
        val blocks = mutableListOf<AkiDocumentBlock>()

        legacy.tasks.items.forEach { item ->
            val ranges = item.formatting.map { AkiFormatRange(it.start, it.end, it.kind) }
                .filter { it.start >= 0 && it.end <= item.text.length }
            if (item.isChecklistItem) {
                blocks += AkiTaskBlock(
                    id = item.id.ifBlank { stableId("task", item.text) },
                    text = item.text,
                    checked = item.checked,
                    formatting = ranges,
                )
            } else {
                blocks += AkiParagraphBlock(
                    id = item.id.ifBlank { stableId("task-paragraph", item.text) },
                    text = item.text,
                    formatting = ranges,
                )
            }
        }

        val richJson = legacy.richTextJson
        if (richJson.isNotBlank() && richJson != "{}") {
            // Keep every node, attr, mark, nested child and extension verbatim.
            blocks += AkiEmbedBlock(
                id = stableId("textkit-document", richJson),
                embedType = "textkit-document",
                payload = richJson,
                label = "Rich document",
            )
        }
        if (blocks.isEmpty()) blocks += AkiParagraphBlock()
        return snapshot(blocks)
    }

    /** Returns the complete original TextKit JSON payload, without flattening or rewriting it. */
    fun legacyJsonPayload(block: AkiEmbedBlock): String? =
        block.payload.takeIf { block.embedType == "legacy-textkit-json" || block.embedType == "textkit-document" }

    private fun stableId(namespace: String, source: String): String =
        UUID.nameUUIDFromBytes("$namespace:$source".toByteArray(Charsets.UTF_8)).toString()

    private fun snapshot(blocks: List<AkiDocumentBlock>): AkiEditorSnapshot {
        val normalized = blocks.ifEmpty { listOf(AkiParagraphBlock()) }
        return AkiEditorSnapshot(AkiDocument(normalized), AkiCaret(normalized.first().id, 0))
    }
}
