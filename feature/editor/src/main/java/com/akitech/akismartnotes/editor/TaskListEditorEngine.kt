package com.akitech.akismartnotes.editor

import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.UUID

/** A real task node in AKI's editor document; never represented by visible Markdown markers. */
data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val checked: Boolean = false,
    val formatting: List<InlineFormatRange> = emptyList(),
    val isChecklistItem: Boolean = true,
)

data class InlineFormatRange(
    val start: Int,
    val end: Int,
    val kind: String,
)

data class TaskListDocument(
    val items: List<TaskItem> = emptyList(),
    val checklistMode: Boolean = false,
)

data class TaskEditResult(
    val document: TaskListDocument,
    val focusTaskId: String?,
    val exitChecklist: Boolean = false,
)

/**
 * Deterministic editor-engine transitions. The UI only renders these nodes and forwards
 * keyboard/checkbox events; it does not manufacture Markdown task prefixes.
 */
object TaskListEditorEngine {
    fun insert(document: TaskListDocument, afterTaskId: String? = null): TaskEditResult {
        val item = TaskItem()
        val index = document.items.indexOfFirst { it.id == afterTaskId }
        val insertion = if (index < 0) document.items.size else index + 1
        val updated = document.items.toMutableList().apply { add(insertion, item) }
        return TaskEditResult(document.copy(items = updated, checklistMode = true), item.id)
    }

    fun updateText(document: TaskListDocument, taskId: String, text: String): TaskListDocument =
        document.copy(items = document.items.map { if (it.id == taskId) it.copy(text = text) else it })

    fun toggle(document: TaskListDocument, taskId: String): TaskListDocument =
        document.copy(items = document.items.map { if (it.id == taskId) it.copy(checked = !it.checked) else it })

    /** Enter continues a non-empty task; Enter on an empty task removes it and exits list mode. */
    fun enter(document: TaskListDocument, taskId: String): TaskEditResult {
        val index = document.items.indexOfFirst { it.id == taskId }
        if (index < 0) return TaskEditResult(document, null)
        val current = document.items[index]
        if (!current.isChecklistItem) {
            val next = TaskItem(isChecklistItem = false)
            val updated = document.items.toMutableList().apply { add(index + 1, next) }
            return TaskEditResult(document.copy(items = updated, checklistMode = false), next.id)
        }
        if (current.text.isBlank()) {
            val paragraph = current.copy(isChecklistItem = false, checked = false)
            val updated = document.items.toMutableList().apply { this[index] = paragraph }
            return TaskEditResult(document.copy(items = updated, checklistMode = updated.any { it.isChecklistItem }), current.id, true)
        }
        val next = TaskItem()
        val updated = document.items.toMutableList().apply { add(index + 1, next) }
        return TaskEditResult(document.copy(items = updated, checklistMode = true), next.id)
    }

    /** Backspace at the start of an empty task removes it; at the start of text demotes it. */
    fun backspace(document: TaskListDocument, taskId: String, cursor: Int): TaskEditResult {
        val index = document.items.indexOfFirst { it.id == taskId }
        if (index < 0 || cursor != 0) return TaskEditResult(document, taskId)
        val current = document.items[index]
        if (!current.isChecklistItem) return TaskEditResult(document, taskId)
        // Demote to a normal paragraph and keep the caret on that paragraph.
        val updated = document.items.toMutableList().apply {
            this[index] = current.copy(isChecklistItem = false, checked = false)
        }
        return TaskEditResult(
            document.copy(items = updated, checklistMode = updated.any { it.isChecklistItem }),
            taskId,
            exitChecklist = true,
        )
    }
}

/**
 * Versioned envelope keeps TextKit's rich JSON byte-for-byte intact while persisting task
 * nodes separately. Legacy raw TextKit JSON is accepted unchanged on decode.
 */
data class EditorDocumentEnvelope(
    val richTextJson: String,
    val tasks: TaskListDocument = TaskListDocument(),
)

object EditorDocumentCodec {
    private const val HEADER = "AKI_EDITOR_DOCUMENT_V1"
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun encode(envelope: EditorDocumentEnvelope): String {
        val rich = encodeText(envelope.richTextJson)
        val tasks = encodeText(encodeTasks(envelope.tasks))
        return "$HEADER\n$rich\n$tasks"
    }

    fun decode(raw: String?): EditorDocumentEnvelope {
        if (raw.isNullOrBlank()) return EditorDocumentEnvelope("{}")
        if (!raw.startsWith("$HEADER\n")) return EditorDocumentEnvelope(raw)
        val lines = raw.split('\n', limit = 3)
        require(lines.size == 3) { "Corrupt AKI editor document envelope" }
        return EditorDocumentEnvelope(
            richTextJson = decodeText(lines[1]),
            tasks = decodeTasks(decodeText(lines[2])),
        )
    }

    private fun encodeTasks(document: TaskListDocument): String = buildString {
        append(if (document.checklistMode) "1" else "0").append('\n')
        document.items.forEach { item ->
            append(encodeText(item.id)).append('|')
            append(if (item.checked) "1" else "0").append('|')
            append(encodeText(item.text)).append('|')
            append(if (item.isChecklistItem) "1" else "0").append('|')
            append(item.formatting.joinToString(";") { range ->
                "${range.start},${range.end},${encodeText(range.kind)}"
            })
            append('\n')
        }
    }

    private fun decodeTasks(raw: String): TaskListDocument {
        val lines = raw.split('\n')
        val items = lines.drop(1).filter { it.isNotEmpty() }.map { line ->
            val fields = line.split('|', limit = 5)
            require(fields.size == 5) { "Corrupt AKI task item" }
            val formatting = fields[4].split(';').filter { it.isNotEmpty() }.map { encoded ->
                val parts = encoded.split(',', limit = 3)
                require(parts.size == 3) { "Corrupt AKI inline formatting range" }
                InlineFormatRange(parts[0].toInt(), parts[1].toInt(), decodeText(parts[2]))
            }
            TaskItem(
                id = decodeText(fields[0]),
                checked = fields[1] == "1",
                text = decodeText(fields[2]),
                isChecklistItem = fields[3] == "1",
                formatting = formatting,
            )
        }
        return TaskListDocument(items, checklistMode = lines.firstOrNull() == "1")
    }

    private fun encodeText(value: String): String =
        encoder.encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodeText(value: String): String =
        String(decoder.decode(value), StandardCharsets.UTF_8)
}
