package com.akitech.akismartnotes.vault

import android.content.Context
import android.util.AtomicFile
import com.akitech.akismartnotes.core.domain.model.VaultAttachment
import com.akitech.akismartnotes.core.domain.model.VaultNote
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.UUID

class VaultStorage(context: Context, private val crypto: VaultCryptoManager) {
    private val root = File(context.applicationContext.filesDir, "vault")
    private val records = File(root, "records")
    private val attachments = File(root, "attachments")

    fun listNotes(): List<VaultNote> {
        check(crypto.isUnlocked) { "Unlock the secure vault before reading content." }
        records.mkdirs()
        return records.listFiles()?.filter { it.isFile && it.extension == "vault" }
            ?.map { file ->
                val id = file.nameWithoutExtension
                val plaintext = crypto.decrypt(file.readBytes(), recordAad(id))
                try {
                    parseNote(JSONObject(String(plaintext, Charsets.UTF_8)))
                } finally {
                    plaintext.fill(0)
                }
            }
            .orEmpty()
            .sortedByDescending { it.updatedAt }
    }

    fun saveNote(note: VaultNote) {
        check(crypto.isUnlocked) { "Unlock the secure vault before saving content." }
        requireSafeId(note.id)
        val attachmentArray = JSONArray()
        note.attachments.forEach { attachment ->
            attachmentArray.put(
                JSONObject()
                    .put("id", attachment.id)
                    .put("displayName", attachment.displayName)
                    .put("mimeType", attachment.mimeType)
                    .put("sizeBytes", attachment.sizeBytes),
            )
        }
        val json = JSONObject()
            .put("id", note.id)
            .put("title", note.title)
            .put("content", note.content)
            .put("createdAt", note.createdAt)
            .put("updatedAt", note.updatedAt)
            .put("attachments", attachmentArray)
        val encrypted = crypto.encrypt(json.toString().toByteArray(Charsets.UTF_8), recordAad(note.id))
        writeAtomic(File(records, "${note.id}.vault"), encrypted)
    }

    fun deleteNote(noteId: String) {
        check(crypto.isUnlocked)
        requireSafeId(noteId)
        File(records, "$noteId.vault").delete()
        attachments.listFiles()?.filter { it.name.startsWith("${noteId}_") }?.forEach(File::delete)
    }

    fun addAttachment(noteId: String, displayName: String, mimeType: String, bytes: ByteArray): VaultNote {
        check(crypto.isUnlocked)
        val note = listNotes().firstOrNull { it.id == noteId } ?: error("Vault note not found.")
        val attachmentId = UUID.randomUUID().toString()
        val encrypted = crypto.encrypt(bytes, attachmentAad(noteId, attachmentId))
        writeAtomic(File(attachments, "${noteId}_${attachmentId}.vault"), encrypted)
        val updated = note.copy(
            attachments = note.attachments + VaultAttachment(
                id = attachmentId,
                displayName = displayName,
                mimeType = mimeType,
                sizeBytes = bytes.size.toLong(),
            ),
            updatedAt = System.currentTimeMillis(),
        )
        saveNote(updated)
        return updated
    }

    fun readAttachment(noteId: String, attachmentId: String): ByteArray {
        check(crypto.isUnlocked)
        requireSafeId(noteId)
        requireSafeId(attachmentId)
        val file = File(attachments, "${noteId}_${attachmentId}.vault")
        if (!file.isFile) throw IOException("Vault attachment is missing.")
        return crypto.decrypt(file.readBytes(), attachmentAad(noteId, attachmentId))
    }

    fun removeAttachment(note: VaultNote, attachmentId: String): VaultNote {
        check(crypto.isUnlocked)
        requireSafeId(note.id)
        requireSafeId(attachmentId)
        val updated = note.copy(
            attachments = note.attachments.filterNot { it.id == attachmentId },
            updatedAt = System.currentTimeMillis(),
        )
        saveNote(updated)
        File(attachments, "${note.id}_${attachmentId}.vault").delete()
        return updated
    }

    private fun parseNote(json: JSONObject): VaultNote {
        val array = json.optJSONArray("attachments") ?: JSONArray()
        val attachmentList = (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.let {
                VaultAttachment(
                    id = it.getString("id"),
                    displayName = it.getString("displayName"),
                    mimeType = it.optString("mimeType", "application/octet-stream"),
                    sizeBytes = it.optLong("sizeBytes"),
                )
            }
        }
        return VaultNote(
            id = json.getString("id"),
            title = json.optString("title"),
            content = json.optString("content"),
            createdAt = json.getLong("createdAt"),
            updatedAt = json.getLong("updatedAt"),
            attachments = attachmentList,
        )
    }

    private fun writeAtomic(file: File, bytes: ByteArray) {
        file.parentFile?.mkdirs()
        val atomic = AtomicFile(file)
        val stream = atomic.startWrite()
        try {
            stream.write(bytes)
            stream.fd.sync()
            atomic.finishWrite(stream)
        } catch (error: Exception) {
            atomic.failWrite(stream)
            throw error
        }
    }

    private fun requireSafeId(id: String) {
        require(ID_PATTERN.matches(id)) { "Invalid vault identifier." }
    }

    private fun recordAad(id: String) = "aki-vault-record-v1|$id"
    private fun attachmentAad(noteId: String, attachmentId: String) =
        "aki-vault-attachment-v1|$noteId|$attachmentId"

    private companion object {
        val ID_PATTERN = Regex("[A-Za-z0-9-]{1,80}")
    }
}
