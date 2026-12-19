package com.akitech.akismartnotes.editor

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.util.Base64
import java.util.UUID

/**
 * AKI-owned ordered document model. Every editable block participates in one transaction stream;
 * task items are not stored in a side list or rendered in a detached panel.
 */
sealed interface AkiDocumentBlock {
    val id: String
    val text: String
    val formatting: List<AkiFormatRange>
}

data class AkiParagraphBlock(
    override val id: String = UUID.randomUUID().toString(),
    override val text: String = "",
    override val formatting: List<AkiFormatRange> = emptyList(),
) : AkiDocumentBlock

data class AkiTaskBlock(
    override val id: String = UUID.randomUUID().toString(),
    override val text: String = "",
    val checked: Boolean = false,
    override val formatting: List<AkiFormatRange> = emptyList(),
) : AkiDocumentBlock

data class AkiEmbedBlock(
    override val id: String = UUID.randomUUID().toString(),
    val embedType: String,
    val payload: String,
    val label: String,
    override val text: String = label,
    override val formatting: List<AkiFormatRange> = emptyList(),
) : AkiDocumentBlock

data class AkiFormatRange(
    val start: Int,
    val end: Int,
    val mark: String,
) {
    init {
        require(start >= 0 && end >= start)
        require(mark.isNotBlank())
    }
}

data class AkiDocument(val blocks: List<AkiDocumentBlock>) {
    init {
        require(blocks.map { it.id }.distinct().size == blocks.size) { "Document block IDs must be unique." }
        blocks.forEach { block ->
            require(block.formatting.all { it.end <= block.text.length }) {
                "Formatting range exceeds block text."
            }
        }
    }
}

data class AkiCaret(val blockId: String, val offset: Int) {
    init { require(offset >= 0) }
}

data class AkiEditorSnapshot(
    val document: AkiDocument,
    val caret: AkiCaret,
)

data class AkiEditResult(
    val snapshot: AkiEditorSnapshot,
    val changed: Boolean,
)

/**
 * Immutable, undoable editor transactions. The UI sends commands and renders [snapshot]; it never
 * mutates block state directly. Each command records the pre-edit document and caret as one undo step.
 */
class AkiDocumentEngine(initial: AkiEditorSnapshot) {
    var snapshot: AkiEditorSnapshot = normalize(initial)
        private set

    private val undoStack = ArrayDeque<AkiEditorSnapshot>()
    private val redoStack = ArrayDeque<AkiEditorSnapshot>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun setCaret(blockId: String, offset: Int) {
        val block = snapshot.document.blocks.firstOrNull { it.id == blockId } ?: return
        snapshot = snapshot.copy(caret = AkiCaret(blockId, offset.coerceIn(0, block.text.length)))
    }

    fun insertChecklistAtCaret(): AkiEditResult = transact {
        val index = snapshot.document.blocks.indexOfFirst { it.id == snapshot.caret.blockId }
        if (index < 0) return@transact snapshot
        val current = snapshot.document.blocks[index] as? AkiParagraphBlock ?: return@transact snapshot
        val offset = snapshot.caret.offset.coerceIn(0, current.text.length)
        val before = current.text.substring(0, offset)
        val after = current.text.substring(offset)
        val replacements = buildList {
            if (before.isNotEmpty()) add(current.copy(text = before, formatting = clipRanges(current.formatting, 0, offset)))
            val task = AkiTaskBlock(text = "", formatting = emptyList())
            add(task)
            if (after.isNotEmpty()) add(AkiParagraphBlock(text = after, formatting = clipRanges(current.formatting, offset, current.text.length, offset)))
        }
        val updated = snapshot.document.blocks.toMutableList().apply {
            removeAt(index)
            addAll(index, replacements)
        }
        val task = replacements.filterIsInstance<AkiTaskBlock>().single()
        AkiEditorSnapshot(AkiDocument(updated), AkiCaret(task.id, 0))
    }

    fun toggleTask(taskId: String): AkiEditResult = transact {
        val updated = snapshot.document.blocks.map { block ->
            if (block is AkiTaskBlock && block.id == taskId) block.copy(checked = !block.checked) else block
        }
        if (updated == snapshot.document.blocks) snapshot else snapshot.copy(document = AkiDocument(updated))
    }

    fun replaceText(blockId: String, start: Int, end: Int, replacement: String): AkiEditResult = transact {
        val blocks = snapshot.document.blocks.toMutableList()
        val index = blocks.indexOfFirst { it.id == blockId }
        if (index < 0) return@transact snapshot
        val block = blocks[index]
        if (block is AkiEmbedBlock) return@transact snapshot
        val from = start.coerceIn(0, block.text.length)
        val to = end.coerceIn(from, block.text.length)
        val newText = block.text.substring(0, from) + replacement + block.text.substring(to)
        val delta = replacement.length - (to - from)
        val newRanges = block.formatting.flatMap { range ->
            when {
                from == to && range.start < from && from < range.end ->
                    listOf(range.copy(end = range.end + delta))
                range.end <= from -> listOf(range)
                range.start >= to -> listOf(range.copy(start = range.start + delta, end = range.end + delta))
                else -> buildList {
                    if (range.start < from) add(range.copy(end = from))
                    if (range.end > to) add(range.copy(start = from + replacement.length, end = range.end + delta))
                }
            }
        }
        blocks[index] = when (block) {
            is AkiParagraphBlock -> block.copy(text = newText, formatting = newRanges)
            is AkiTaskBlock -> block.copy(text = newText, formatting = newRanges)
            is AkiEmbedBlock -> block
        }
        AkiEditorSnapshot(AkiDocument(blocks), AkiCaret(blockId, from + replacement.length))
    }

    /** Enter in a non-empty task splits at the caret and continues in a new task. Empty task exits. */
    fun enter(taskId: String): AkiEditResult = transact {
        val index = snapshot.document.blocks.indexOfFirst { it.id == taskId }
        val task = snapshot.document.blocks.getOrNull(index) as? AkiTaskBlock ?: return@transact snapshot
        if (task.text.isBlank()) {
            val paragraph = AkiParagraphBlock(id = task.id, text = task.text, formatting = task.formatting)
            val blocks = snapshot.document.blocks.toMutableList().apply { this[index] = paragraph }
            return@transact AkiEditorSnapshot(AkiDocument(blocks), AkiCaret(paragraph.id, 0))
        }
        val offset = if (snapshot.caret.blockId == taskId) snapshot.caret.offset.coerceIn(0, task.text.length) else task.text.length
        val before = task.text.substring(0, offset)
        val after = task.text.substring(offset)
        val first = task.copy(text = before, formatting = clipRanges(task.formatting, 0, offset))
        val next = AkiTaskBlock(text = after, formatting = clipRanges(task.formatting, offset, task.text.length, offset))
        val blocks = snapshot.document.blocks.toMutableList().apply {
            this[index] = first
            add(index + 1, next)
        }
        AkiEditorSnapshot(AkiDocument(blocks), AkiCaret(next.id, 0))
    }

    /** Backspace at a task's start removes an empty task or demotes a non-empty task to a paragraph. */
    fun backspaceAtTaskStart(taskId: String): AkiEditResult = transact {
        val index = snapshot.document.blocks.indexOfFirst { it.id == taskId }
        val task = snapshot.document.blocks.getOrNull(index) as? AkiTaskBlock ?: return@transact snapshot
        if (snapshot.caret.blockId != taskId || snapshot.caret.offset != 0) return@transact snapshot
        val blocks = snapshot.document.blocks.toMutableList()
        if (task.text.isEmpty()) {
            blocks.removeAt(index)
            val target = blocks.getOrNull(index - 1) ?: blocks.getOrNull(index)
            if (target == null) {
                val empty = AkiParagraphBlock()
                blocks.add(empty)
                return@transact AkiEditorSnapshot(AkiDocument(blocks), AkiCaret(empty.id, 0))
            }
            return@transact AkiEditorSnapshot(AkiDocument(blocks), AkiCaret(target.id, target.text.length))
        }
        val paragraph = AkiParagraphBlock(id = task.id, text = task.text, formatting = task.formatting)
        blocks[index] = paragraph
        AkiEditorSnapshot(AkiDocument(blocks), AkiCaret(paragraph.id, 0))
    }

    fun applyFormat(blockId: String, start: Int, end: Int, mark: String): AkiEditResult = transact {
        val blocks = snapshot.document.blocks.toMutableList()
        val index = blocks.indexOfFirst { it.id == blockId }
        if (index < 0) return@transact snapshot
        val block = blocks[index]
        if (block is AkiEmbedBlock) return@transact snapshot
        val from = start.coerceIn(0, block.text.length)
        val to = end.coerceIn(from, block.text.length)
        if (from == to) return@transact snapshot
        val range = AkiFormatRange(from, to, mark)
        blocks[index] = when (block) {
            is AkiParagraphBlock -> block.copy(formatting = block.formatting + range)
            is AkiTaskBlock -> block.copy(formatting = block.formatting + range)
            is AkiEmbedBlock -> block
        }
        AkiEditorSnapshot(AkiDocument(blocks), snapshot.caret)
    }

    fun undo(): Boolean {
        if (undoStack.isEmpty()) return false
        redoStack.addLast(snapshot)
        snapshot = undoStack.removeLast()
        return true
    }

    fun redo(): Boolean {
        if (redoStack.isEmpty()) return false
        undoStack.addLast(snapshot)
        snapshot = redoStack.removeLast()
        return true
    }

    private inline fun transact(crossinline operation: () -> AkiEditorSnapshot): AkiEditResult {
        val before = snapshot
        val after = operation()
        if (after == before) return AkiEditResult(snapshot, false)
        undoStack.addLast(before)
        redoStack.clear()
        snapshot = normalize(after)
        return AkiEditResult(snapshot, true)
    }

    private fun normalize(value: AkiEditorSnapshot): AkiEditorSnapshot {
        val document = if (value.document.blocks.isEmpty()) {
            val paragraph = AkiParagraphBlock()
            AkiDocument(listOf(paragraph))
        } else value.document
        val block = document.blocks.firstOrNull { it.id == value.caret.blockId } ?: document.blocks.first()
        return AkiEditorSnapshot(document, AkiCaret(block.id, value.caret.offset.coerceIn(0, block.text.length)))
    }

    private fun clipRanges(ranges: List<AkiFormatRange>, start: Int, end: Int, shift: Int = 0): List<AkiFormatRange> =
        ranges.mapNotNull { range ->
            val from = maxOf(range.start, start)
            val to = minOf(range.end, end)
            if (from >= to) null else AkiFormatRange(from - shift, to - shift, range.mark)
        }
}

/** Versioned, deterministic persistence codec for AKI's ordered document tree. */
object AkiDocumentCodec {
    private const val MAGIC = 0x414B4944 // AKID
    private const val VERSION = 1

    fun encode(snapshot: AkiEditorSnapshot): String {
        val bytes = ByteArrayOutputStream().use { buffer ->
            DataOutputStream(buffer).use { out ->
                out.writeInt(MAGIC)
                out.writeInt(VERSION)
                out.writeInt(snapshot.document.blocks.size)
                snapshot.document.blocks.forEach { block ->
                    when (block) {
                        is AkiParagraphBlock -> {
                            out.writeByte(1); writeCommon(out, block); writeString(out, block.text)
                        }
                        is AkiTaskBlock -> {
                            out.writeByte(2); writeCommon(out, block); writeString(out, block.text); out.writeBoolean(block.checked)
                        }
                        is AkiEmbedBlock -> {
                            out.writeByte(3); writeCommon(out, block); writeString(out, block.text)
                            writeString(out, block.embedType); writeString(out, block.payload); writeString(out, block.label)
                        }
                    }
                }
                out.writeUTF(snapshot.caret.blockId)
                out.writeInt(snapshot.caret.offset)
            }
            buffer.toByteArray()
        }
        return "AKI_DOCUMENT_V1:" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun decode(encoded: String): AkiEditorSnapshot {
        require(encoded.startsWith("AKI_DOCUMENT_V1:")) { "Unsupported AKI document format." }
        val bytes = Base64.getUrlDecoder().decode(encoded.removePrefix("AKI_DOCUMENT_V1:"))
        DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            require(input.readInt() == MAGIC) { "Invalid AKI document signature." }
            require(input.readInt() == VERSION) { "Unsupported AKI document version." }
            val count = input.readInt()
            require(count in 1..100_000) { "Invalid AKI block count." }
            val blocks = List(count) {
                when (input.readUnsignedByte()) {
                    1 -> {
                        val (id, formatting) = readCommon(input)
                        AkiParagraphBlock(id, readString(input), formatting)
                    }
                    2 -> {
                        val (id, formatting) = readCommon(input)
                        AkiTaskBlock(id, readString(input), input.readBoolean(), formatting)
                    }
                    3 -> {
                        val (id, formatting) = readCommon(input)
                        val text = readString(input)
                        val type = readString(input)
                        val payload = readString(input)
                        val label = readString(input)
                        AkiEmbedBlock(id, type, payload, label, text, formatting)
                    }
                    else -> error("Unknown AKI document block type.")
                }
            }
            val caret = AkiCaret(input.readUTF(), input.readInt())
            require(input.available() == 0) { "Trailing data in AKI document." }
            return AkiEditorSnapshot(AkiDocument(blocks), caret)
        }
    }

    private fun writeCommon(out: DataOutputStream, block: AkiDocumentBlock) {
        writeString(out, block.id)
        out.writeInt(block.formatting.size)
        block.formatting.forEach { range ->
            out.writeInt(range.start); out.writeInt(range.end); writeString(out, range.mark)
        }
    }

    private fun readCommon(input: DataInputStream): Pair<String, List<AkiFormatRange>> {
        val id = readString(input)
        val count = input.readInt()
        require(count in 0..100_000) { "Invalid formatting range count." }
        val ranges = List(count) {
            AkiFormatRange(input.readInt(), input.readInt(), readString(input))
        }
        return id to ranges
    }

    private fun writeString(out: DataOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        out.writeInt(bytes.size)
        out.write(bytes)
    }

    private fun readString(input: DataInputStream): String {
        val size = input.readInt()
        require(size in 0..16_777_216) { "Invalid AKI string length." }
        val bytes = ByteArray(size)
        input.readFully(bytes)
        return String(bytes, Charsets.UTF_8)
    }
}
