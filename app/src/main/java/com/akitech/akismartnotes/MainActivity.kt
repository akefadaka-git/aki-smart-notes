package com.akitech.akismartnotes

import android.os.Bundle
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.content.Intent
import android.content.ActivityNotFoundException
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationResult
import androidx.biometric.AuthenticationResultCallback
import androidx.biometric.BiometricPrompt
import androidx.biometric.AuthenticationRequest.Biometric
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.registerForAuthenticationResult
import androidx.activity.compose.setContent
import androidx.core.content.FileProvider
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.room.Room
import com.akitech.akismartnotes.core.domain.model.Note
import com.akitech.akismartnotes.core.domain.model.NoteCollection
import com.akitech.akismartnotes.core.domain.model.NoteAttachment
import com.akitech.akismartnotes.core.domain.model.VaultNote
import com.akitech.akismartnotes.database.CollectionEntity
import com.akitech.akismartnotes.database.NoteEntity
import com.akitech.akismartnotes.database.NotesDatabase
import com.akitech.akismartnotes.designsystem.AkiSmartNotesTheme
import com.akitech.akismartnotes.notes.NotesHomeScreen
import com.akitech.akismartnotes.vault.VaultCryptoManager
import com.akitech.akismartnotes.vault.VaultStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.util.UUID
import javax.crypto.Cipher

class MainActivity : ComponentActivity() {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val vaultCrypto by lazy { VaultCryptoManager(this) }
    private val vaultStorage by lazy { VaultStorage(this, vaultCrypto) }
    private val lockHandler = Handler(Looper.getMainLooper())
    private val delayedVaultLock = Runnable { lockVaultNow() }

    private var vaultConfigured by mutableStateOf(false)
    private var vaultUnlocked by mutableStateOf(false)
    private var vaultNotes by mutableStateOf(emptyList<VaultNote>())
    private var vaultError by mutableStateOf<String?>(null)
    private var pendingVaultAction: ((Cipher) -> Unit)? = null

    private val vaultAuthLauncher = registerForAuthenticationResult(
        object : AuthenticationResultCallback {
            override fun onAuthResult(result: AuthenticationResult) {
                when (result) {
                    is AuthenticationResult.Success -> {
                        val action = pendingVaultAction
                        pendingVaultAction = null
                        val cipher = result.crypto?.cipher
                        if (action == null || cipher == null) {
                            vaultError = "Authentication completed without a usable vault key."
                            lockVaultNow()
                        } else {
                            runCatching { action(cipher) }.onFailure { error ->
                                lockVaultNow()
                                vaultError = error.message?.takeIf(String::isNotBlank)
                                    ?: "Unable to unlock the secure vault. The Keystore key may have been invalidated."
                            }
                        }
                    }
                    is AuthenticationResult.Error -> {
                        pendingVaultAction = null
                        lockVaultNow()
                        vaultError = result.errString.toString()
                    }
                    is AuthenticationResult.CustomFallbackSelected -> {
                        pendingVaultAction = null
                        lockVaultNow()
                        vaultError = "Vault authentication was not completed."
                    }
                }
            }

            override fun onAuthAttemptFailed() {
                // The system prompt remains visible for another biometric attempt.
            }
        },
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vaultConfigured = vaultCrypto.isConfigured
        val database = Room.databaseBuilder(
            applicationContext,
            NotesDatabase::class.java,
            "aki-smart-notes.db",
        ).addMigrations(NotesDatabase.MIGRATION_1_2, NotesDatabase.MIGRATION_2_3, NotesDatabase.MIGRATION_3_4, NotesDatabase.MIGRATION_4_5).build()
        val noteDao = database.noteDao()
        val collectionDao = database.collectionDao()
        var notes by mutableStateOf(emptyList<Note>())
        var collections by mutableStateOf(emptyList<NoteCollection>())

        activityScope.launch {
            withContext(Dispatchers.IO) {
                notes = noteDao.getAll().map(NoteEntity::toDomain)
                collections = collectionDao.getAll().map(CollectionEntity::toDomain)
            }
        }

        setContent {
            AkiSmartNotesTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NotesHomeScreen(
                        notes = notes,
                        collections = collections,
                        onSaveNote = { note ->
                            activityScope.launch {
                                withContext(Dispatchers.IO) { noteDao.upsert(note.toEntity()) }
                                notes = withContext(Dispatchers.IO) { noteDao.getAll().map(NoteEntity::toDomain) }
                            }
                        },
                        onDeleteNote = { note ->
                            activityScope.launch {
                                withContext(Dispatchers.IO) {
                                    File(filesDir, "attachments/${note.id}").deleteRecursively()
                                    noteDao.delete(note.toEntity())
                                }
                                notes = withContext(Dispatchers.IO) { noteDao.getAll().map(NoteEntity::toDomain) }
                            }
                        },
                        onAddAttachment = { note, uri ->
                            withContext(Dispatchers.IO) { copyAttachment(note.id, uri) }
                        },
                        onAttachmentContentUri = { attachment ->
                            runCatching {
                                val file = File(filesDir, attachment.relativePath).canonicalFile
                                FileProvider.getUriForFile(
                                    this@MainActivity,
                                    applicationContext.packageName + ".fileprovider",
                                    file,
                                ).toString()
                            }.getOrNull()
                        },
                        onRemoveAttachment = { _, attachment ->
                            withContext(Dispatchers.IO) { File(filesDir, attachment.relativePath).delete() }
                        },
                        onLoadAttachmentImage = { attachment ->
                            withContext(Dispatchers.IO) {
                                if (attachment.mimeType.startsWith("image/")) BitmapFactory.decodeFile(File(filesDir, attachment.relativePath).absolutePath) else null
                            }
                        },
                        onOpenAttachment = { attachment ->
                            runCatching {
                                val attachmentRoot = File(filesDir, "attachments").canonicalFile
                                val file = File(filesDir, attachment.relativePath).canonicalFile
                                require(file.path.startsWith(attachmentRoot.path + File.separator)) {
                                    "Attachment path is invalid."
                                }
                                require(file.isFile) { "Attachment is missing from this device." }
                                val uri = FileProvider.getUriForFile(
                                    this@MainActivity,
                                    applicationContext.packageName + ".fileprovider",
                                    file,
                                )
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, attachment.mimeType.ifBlank { "application/octet-stream" })
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                startActivity(intent)
                                null
                            }.getOrElse { error ->
                                when (error) {
                                    is ActivityNotFoundException -> "No app is installed that can open this file type."
                                    is SecurityException -> "Android denied access to this attachment."
                                    else -> error.message?.takeIf { it.isNotBlank() }
                                        ?: "Unable to open attachment. Try another app or file."
                                }
                            }
                        },
                        onCreateCollection = { name ->
                            activityScope.launch {
                                val collection = NoteCollection(
                                    id = UUID.randomUUID().toString(),
                                    name = name.trim(),
                                    createdAt = Instant.now(),
                                )
                                withContext(Dispatchers.IO) { collectionDao.upsert(collection.toEntity()) }
                                collections = withContext(Dispatchers.IO) {
                                    collectionDao.getAll().map(CollectionEntity::toDomain)
                                }
                            }
                        },
                        onDeleteCollection = { collection ->
                            activityScope.launch {
                                withContext(Dispatchers.IO) {
                                    noteDao.clearCategory(collection.id)
                                    collectionDao.delete(collection.toEntity())
                                }
                                notes = withContext(Dispatchers.IO) { noteDao.getAll().map(NoteEntity::toDomain) }
                                collections = withContext(Dispatchers.IO) {
                                    collectionDao.getAll().map(CollectionEntity::toDomain)
                                }
                            }
                        },
                        vaultConfigured = vaultConfigured,
                        vaultUnlocked = vaultUnlocked,
                        vaultNotes = vaultNotes,
                        vaultError = vaultError,
                        onCreateVault = ::startVaultSetup,
                        onUnlockVault = ::startVaultUnlock,
                        onLockVault = ::lockVaultNow,
                        onSaveVaultNote = { note ->
                            runCatching {
                                val loaded = withContext(Dispatchers.IO) {
                                    vaultStorage.saveNote(note)
                                    vaultStorage.listNotes()
                                }
                                vaultNotes = loaded
                                vaultError = null
                            }.onFailure { vaultError = it.message ?: "Unable to save secure note." }
                        },
                        onDeleteVaultNote = { note ->
                            runCatching {
                                val loaded = withContext(Dispatchers.IO) {
                                    vaultStorage.deleteNote(note.id)
                                    vaultStorage.listNotes()
                                }
                                vaultNotes = loaded
                                vaultError = null
                            }.onFailure { vaultError = it.message ?: "Unable to delete secure note." }
                        },
                        onAddVaultAttachment = { note, uri ->
                            runCatching {
                                val updated = withContext(Dispatchers.IO) {
                                    val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                        ?: error("Unable to read the selected file.")
                                    try {
                                        vaultStorage.addAttachment(
                                            noteId = note.id,
                                            displayName = queryDisplayName(uri),
                                            mimeType = contentResolver.getType(uri) ?: "application/octet-stream",
                                            bytes = bytes,
                                        )
                                    } finally {
                                        bytes.fill(0)
                                    }
                                }
                                vaultNotes = withContext(Dispatchers.IO) { vaultStorage.listNotes() }
                                vaultError = null
                                updated
                            }.getOrElse {
                                vaultError = it.message ?: "Unable to encrypt the selected attachment."
                                null
                            }
                        },
                        onRemoveVaultAttachment = { note, attachmentId ->
                            runCatching {
                                val updated = withContext(Dispatchers.IO) {
                                    vaultStorage.removeAttachment(note, attachmentId)
                                }
                                vaultNotes = withContext(Dispatchers.IO) { vaultStorage.listNotes() }
                                vaultError = null
                                updated
                            }.getOrElse {
                                vaultError = it.message ?: "Unable to remove encrypted attachment."
                                null
                            }
                        },
                    )
                }
            }
        }
    }

    private fun startVaultSetup() {
        runCatching {
            val cipher = vaultCrypto.prepareCreateCipher()
            pendingVaultAction = { authenticatedCipher ->
                if (vaultCrypto.completeCreate(authenticatedCipher)) {
                    vaultConfigured = true
                    vaultUnlocked = true
                    vaultError = null
                    refreshVaultNotes()
                } else {
                    error("Unable to initialize the secure vault.")
                }
            }
            vaultAuthLauncher.launch(buildVaultAuthRequest(cipher, creating = true))
        }.onFailure {
            pendingVaultAction = null
            lockVaultNow()
            vaultError = it.message ?: "Unable to prepare secure vault creation."
        }
    }

    private fun startVaultUnlock() {
        runCatching {
            val cipher = vaultCrypto.prepareUnlockCipher()
            pendingVaultAction = { authenticatedCipher ->
                if (vaultCrypto.completeUnlock(authenticatedCipher)) {
                    vaultConfigured = true
                    vaultUnlocked = true
                    vaultError = null
                    refreshVaultNotes()
                } else {
                    error("Unable to unlock the secure vault.")
                }
            }
            vaultAuthLauncher.launch(buildVaultAuthRequest(cipher, creating = false))
        }.onFailure {
            pendingVaultAction = null
            lockVaultNow()
            vaultError = it.message ?: "Unable to prepare vault authentication."
        }
    }

    private fun buildVaultAuthRequest(cipher: Cipher, creating: Boolean): AuthenticationRequest {
        val title = if (creating) "Create AKI Secure Vault" else "Unlock AKI Secure Vault"
        val subtitle = "Authenticate to protect your encrypted private notes and files."
        val cryptoObject = BiometricPrompt.CryptoObject(cipher)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            biometricRequest(title, Biometric.Fallback.DeviceCredential) {
                setSubtitle(subtitle)
                setMinStrength(Biometric.Strength.Class3(cryptoObject))
                setIsConfirmationRequired(false)
            }
        } else {
            biometricRequest(title) {
                setSubtitle(subtitle)
                setMinStrength(Biometric.Strength.Class3(cryptoObject))
                setIsConfirmationRequired(false)
            }
        }
    }

    private fun refreshVaultNotes() {
        activityScope.launch {
            runCatching { withContext(Dispatchers.IO) { vaultStorage.listNotes() } }
                .onSuccess { vaultNotes = it; vaultError = null }
                .onFailure { lockVaultNow(); vaultError = it.message ?: "Unable to read secure vault data." }
        }
    }

    private fun lockVaultNow() {
        vaultCrypto.lock()
        vaultUnlocked = false
        vaultNotes = emptyList()
    }

    private fun queryDisplayName(uri: Uri): String {
        return contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            ?.takeIf { it.isNotBlank() }
            ?: "secure-attachment"
    }

    override fun onStart() {
        super.onStart()
        lockHandler.removeCallbacks(delayedVaultLock)
    }

    override fun onStop() {
        super.onStop()
        lockHandler.postDelayed(delayedVaultLock, 15_000L)
    }

    override fun onDestroy() {
        lockHandler.removeCallbacks(delayedVaultLock)
        lockVaultNow()
        activityScope.cancel()
        super.onDestroy()
    }
}

private fun NoteEntity.toDomain() = Note(
    id = id,
    title = title,
    content = body,
    categoryId = categoryId,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    isArchived = isArchived,
    isDeleted = isDeleted,
    attachments = attachmentsJson.toAttachments(),
    richDocumentJson = richDocumentJson,
)

private fun Note.toEntity() = NoteEntity(
    id = id,
    title = title,
    body = content,
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
    categoryId = categoryId,
    isArchived = isArchived,
    isDeleted = isDeleted,
    attachmentsJson = attachments.toAttachmentsJson(),
    richDocumentJson = richDocumentJson,
)

private fun CollectionEntity.toDomain() = NoteCollection(
    id = id,
    name = name,
    createdAt = Instant.ofEpochMilli(createdAt),
)

private fun NoteCollection.toEntity() = CollectionEntity(
    id = id,
    name = name,
    createdAt = createdAt.toEpochMilli(),
)


private fun String.toAttachments(): List<NoteAttachment> = runCatching {
    val array = JSONArray(this)
    (0 until array.length()).map { index ->
        val item = array.getJSONObject(index)
        NoteAttachment(
            id = item.getString("id"),
            displayName = item.getString("displayName"),
            mimeType = item.getString("mimeType"),
            relativePath = item.getString("relativePath"),
            sizeBytes = item.getLong("sizeBytes"),
        )
    }
}.getOrDefault(emptyList())

private fun List<NoteAttachment>.toAttachmentsJson(): String {
    val array = JSONArray()
    forEach { attachment ->
        array.put(
            JSONObject()
                .put("id", attachment.id)
                .put("displayName", attachment.displayName)
                .put("mimeType", attachment.mimeType)
                .put("relativePath", attachment.relativePath)
                .put("sizeBytes", attachment.sizeBytes),
        )
    }
    return array.toString()
}

private fun MainActivity.copyAttachment(noteId: String, uri: Uri): NoteAttachment? = runCatching {
    val displayName = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        ?.takeIf { it.isNotBlank() } ?: "attachment"
    val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"
    val id = UUID.randomUUID().toString()
    val safeName = displayName.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
        .ifBlank { "attachment" }
    val directory = File(filesDir, "attachments/$noteId").apply { mkdirs() }
    val target = File(directory, "$id-$safeName")
    contentResolver.openInputStream(uri)?.use { input ->
        target.outputStream().use { output -> input.copyTo(output) }
    } ?: return null
    NoteAttachment(
        id = id,
        displayName = displayName,
        mimeType = mimeType,
        relativePath = "attachments/$noteId/${target.name}",
        sizeBytes = target.length(),
    )
}.getOrNull()
