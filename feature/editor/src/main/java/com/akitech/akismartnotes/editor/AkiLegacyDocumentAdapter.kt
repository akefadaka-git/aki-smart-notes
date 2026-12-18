package com.akitech.akismartnotes.editor

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * One-way, lossless reader for the legacy editor envelope and TextKit ProseMirror JSON.
 *
 * Legacy checklist rows were stored separately and rendered before the TextKit surface.
 * Migration therefore preserves that historical order (tasks, then rich-text blocks).
 * Unknown TextKit nodes are retained verbatim as opaque embed payloads rather than discarded.
 */
object AkiLegacyDocumentAdapter {
    fun migrate(raw: String?): AkiEditorSnapshot {
        val legacy = EditorDocumentCodec.decode(raw)
        val blocks = mutableListOf<AkiDocumentBlock>()
        legacy.tasks.items.forEach { item ->
            if (item.isChecklistItem) {
                blocks += AkiTaskBlock(
                    id = stableId("task", item.id),
                    text = item.text,
                    checked = item.checked,
                    formatting = item.formatting.map {
                        AkiFormatRange(it.start, it.end, it.kind)
                    }.filter { it.start >= 0 && it.end <= item.text.length },
                )
            } else {
                blocks += AkiParagraphBlock(
                    id = stableId("task-paragraph", item.id),
                    text = item.text,
                    formatting = item.formatting.map {
                        AkiFormatRange(it.start, it.end, it.kind)
                    }.filter { it.start >= 0 && it.end <= item.text.length },
                )
            }
        }

        val json = legacy.richTextJson
        if (json.isNotBlank() && json != "{}") {
            val root = runCatching { JSONObject(json) }.getOrElse {
                // Invalid/unknown legacy payload is retained intact, not replaced with empty text.
                blocks += AkiEmbedBlock(
                    id = stableId("legacy-json", json),
                    embedType = "legacy-textkit-json",
                    payload = json,
                    label = "Legacy rich document",
                )
                return snapshot(blocks)
            }
            appendNodes(root.optJSONArray("content"), blocks)
        }
        if (blocks.isEmpty()) blocks += AkiParagraphBlock()
        return snapshot(blocks)
    }

    /** Returns the original TextKit JSON exactly as supplied by the adapter. */
    fun legacyJsonPayload(block: AkiEmbedBlock): String? =
        block.payload.takeIf { block.embedType == "legacy-textkit-json" }

    private fun appendNodes(nodes: JSONArray?, out: MutableList<AkiDocumentBlock>) {
        if (nodes == null) return
        for (index in 0 until nodes.length()) {
            val node = nodes.optJSONObject(index) ?: continue
            val type = node.optString("type")
            when (type) {
                "paragraph", "heading", "blockquote" -> {
                    val text = StringBuilder()
                    val ranges = mutableListOf<AkiFormatRange>()
                    appendInline(node.optJSONArray("content"), text, ranges)
                    val blockText = text.toString()
                    val marks = if (type == "heading") {
                        ranges + if (blockText.isNotEmpty()) listOf(
                            AkiFormatRange(0, blockText.length, "heading-${node.optJSONObject("attrs")?.optInt("level", 1) ?: 1}"),
                        ) else emptyList()
                    } else if (type == "blockquote" && blockText.isNotEmpty()) {
                        ranges + AkiFormatRange(0, blockText.length, "blockquote")
                    } else ranges
                    out += AkiParagraphBlock(
                        id = stableId("textkit", node.toString()),
                        text = blockText,
                        formatting = marks,
                    )
                }
                "image", "document", "table" -> out += AkiEmbedBlock(
                    id = stableId("textkit-embed", node.toString()),
                    embedType = type,
                    payload = node.toString(),
                    label = node.optJSONObject("attrs")?.optString("name")
                        ?.takeIf { !it.isNullOrBlank() } ?: type.replaceFirstChar(Char::uppercase),
                )
                "bulletList", "orderedList", "listItem" -> appendNodes(node.optJSONArray("content"), out)
                "text" -> {
                    val text = node.optString("text")
                    if (text.isNotEmpty()) out += AkiParagraphBlock(
                        id = stableId("text-node", node.toString()),
                        text = text,
                        formatting = node.optJSONArray("marks").toRanges(text.length),
                    )
                }
                else -> {
                    // Preserve unsupported extensions byte-for-byte as opaque JSON.
                    out += AkiEmbedBlock(
                        id = stableId("unknown-node", node.toString()),
                        embedType = "legacy-textkit-node:$type",
                        payload = node.toString(),
                        label = type.ifBlank { "Legacy content" },
                    )
                }
            }
        }
    }

    private fun appendInline(nodes: JSONArray?, text: StringBuilder, ranges: MutableList<AkiFormatRange>) {
        if (nodes == null) return
        for (index in 0 until nodes.length()) {
            val node = nodes.optJSONObject(index) ?: continue
            when (node.optString("type")) {
                "text" -> {
                    val value = node.optString("text")
                    val start = text.length
                    text.append(value)
                    node.optJSONArray("marks").toRanges(value.length).forEach {
                        ranges += AkiFormatRange(start + it.start, start + it.end, it.mark)
                    }
                }
                "hardBreak" -> text.append('\n')
                else -> {
                    val start = text.length
                    appendInline(node.optJSONArray("content"), text, ranges)
                    if (text.length == start && node.has("text")) text.append(node.optString("text"))
                }
            }
        }
    }

    private fun JSONArray?.toRanges(textLength: Int): List<AkiFormatRange> {
        if (this == null || textLength == 0) return emptyList()
        return (0 until length()).mapNotNull { index ->
            val mark = optJSONObject(index) ?: return@mapNotNull null
            val type = mark.optString("type").takeIf(String::isNotBlank) ?: return@mapNotNull null
            AkiFormatRange(0, textLength, type)
        }
    }

    private fun stableId(namespace: String, source: String): String =
        UUID.nameUUIDFromBytes("$namespace:$source".toByteArray(Charsets.UTF_8)).toString()

    private fun snapshot(blocks: List<AkiDocumentBlock>): AkiEditorSnapshot {
        val normalized = blocks.ifEmpty { listOf(AkiParagraphBlock()) }
        return AkiEditorSnapshot(AkiDocument(normalized), AkiCaret(normalized.first().id, 0))
    }
}
