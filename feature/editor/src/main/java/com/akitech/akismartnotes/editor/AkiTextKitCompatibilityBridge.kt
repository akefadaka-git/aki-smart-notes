package com.akitech.akismartnotes.editor

import org.json.JSONArray
import org.json.JSONObject

/**
 * Compatibility boundary between TextKit's ProseMirror JSON document and AKI's persisted
 * ordered document. TextKit nodes are deliberately retained as one opaque, versioned document
 * payload: no flattening, lossy mark conversion, or unsupported-node filtering occurs.
 *
 * AKI owns the outer document and task transactions. TextKit remains the rich-text renderer/editor
 * for this payload until AKI has native editing parity for every TextKit node and mark.
 */
data class TextKitAttachmentReference(
    val attachmentId: String?,
    val url: String?,
    val name: String?,
    val mimeType: String?,
    val nodeType: String?,
)

object AkiTextKitCompatibilityBridge {
    /**
     * Reads legacy raw TextKit JSON, the legacy task envelope, or the AKI document codec.
     * The returned envelope is a UI projection only; the durable value remains the AKI codec.
     */
    fun decode(stored: String?): EditorDocumentEnvelope =
        toEditorEnvelope(AkiDocumentPersistence.read(stored))

    /** Encode TextKit JSON and checklist state together as one AKI document snapshot. */
    fun encode(textKitJson: String, tasks: TaskListDocument): String {
        val legacyEnvelope = EditorDocumentCodec.encode(
            EditorDocumentEnvelope(
                richTextJson = textKitJson,
                tasks = tasks,
            ),
        )
        return AkiDocumentPersistence.write(AkiLegacyDocumentAdapter.migrate(legacyEnvelope))
    }

    /**
     * Project AKI blocks back into TextKit + task state without changing the original TextKit JSON.
     * Rich JSON is returned byte-for-byte from its payload, including unknown extensions.
     */
    fun toEditorEnvelope(snapshot: AkiEditorSnapshot): EditorDocumentEnvelope {
        val richJson = snapshot.document.blocks
            .filterIsInstance<AkiEmbedBlock>()
            .firstOrNull { it.embedType == "textkit-document" || it.embedType == "legacy-textkit-json" }
            ?.payload
            ?: "{}"

        val tasks = snapshot.document.blocks.mapNotNull { block ->
            when (block) {
                is AkiTaskBlock -> TaskItem(
                    id = block.id,
                    text = block.text,
                    checked = block.checked,
                    formatting = block.formatting.map { InlineFormatRange(it.start, it.end, it.mark) },
                    isChecklistItem = true,
                )
                is AkiParagraphBlock -> TaskItem(
                    id = block.id,
                    text = block.text,
                    checked = false,
                    formatting = block.formatting.map { InlineFormatRange(it.start, it.end, it.mark) },
                    isChecklistItem = false,
                )
                is AkiEmbedBlock -> null
            }
        }
        return EditorDocumentEnvelope(
            richTextJson = richJson,
            tasks = TaskListDocument(items = tasks, checklistMode = tasks.any { it.isChecklistItem }),
        )
    }

    /**
     * Enumerates references anywhere in the TextKit tree, including nested attrs and mark attrs.
     * This is inspection only: references are not rewritten or normalized.
     */
    fun attachmentReferences(textKitJson: String): List<TextKitAttachmentReference> {
        val root = JSONObject(textKitJson)
        val found = mutableListOf<TextKitAttachmentReference>()

        fun inspect(value: Any?, inheritedNodeType: String? = null) {
            when (value) {
                is JSONObject -> {
                    val nodeType = value.optString("type").takeIf { it.isNotBlank() } ?: inheritedNodeType
                    val attrs = value.optJSONObject("attrs")
                    if (attrs != null) {
                        val id = attrs.optString("attachmentId").takeIf { it.isNotBlank() && it != "null" }
                        val url = sequenceOf("url", "src", "href").mapNotNull { key ->
                            attrs.optString(key).takeIf { it.isNotBlank() && it != "null" }
                        }.firstOrNull()
                        if (id != null || url != null) {
                            found += TextKitAttachmentReference(
                                attachmentId = id,
                                url = url,
                                name = attrs.optString("name").takeIf { it.isNotBlank() && it != "null" },
                                mimeType = attrs.optString("mimeType").takeIf { it.isNotBlank() && it != "null" },
                                nodeType = nodeType,
                            )
                        }
                    }
                    val keys = value.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        inspect(value.opt(key), nodeType)
                    }
                }
                is JSONArray -> for (index in 0 until value.length()) inspect(value.opt(index), inheritedNodeType)
            }
        }

        inspect(root)
        return found.distinct()
    }
}
