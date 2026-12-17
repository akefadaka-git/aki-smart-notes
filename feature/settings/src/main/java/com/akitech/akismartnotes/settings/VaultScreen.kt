package com.akitech.akismartnotes.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.akitech.akismartnotes.core.domain.model.VaultNote
import com.akitech.akismartnotes.designsystem.AkiConfirmDialog
import com.akitech.akismartnotes.designsystem.AkiPageHeader
import com.akitech.akismartnotes.designsystem.AkiSectionCard
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun VaultScreen(
    contentPadding: PaddingValues = PaddingValues(0.dp),
    isConfigured: Boolean,
    isUnlocked: Boolean,
    notes: List<VaultNote>,
    errorMessage: String?,
    onCreateVault: () -> Unit,
    onUnlock: () -> Unit,
    onLock: () -> Unit,
    onSaveNote: suspend (VaultNote) -> Unit,
    onDeleteNote: suspend (VaultNote) -> Unit,
    onAddAttachment: suspend (VaultNote, Uri) -> VaultNote?,
    onRemoveAttachment: suspend (VaultNote, String) -> VaultNote?,
) {
    var editingNote by remember { mutableStateOf<VaultNote?>(null) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<VaultNote?>(null) }
    var showSetupWarning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isUnlocked) {
        if (!isUnlocked) {
            editingNote = null
            title = ""
            body = ""
            pendingDelete = null
        }
    }

    val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        val current = editingNote ?: return@rememberLauncherForActivityResult
        uris.forEach { uri ->
            scope.launch {
                onAddAttachment(current, uri)?.let { updated ->
                    editingNote = updated
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AkiPageHeader(
            title = "Secure Vault",
            subtitle = if (isUnlocked) "Encrypted private notes and files on this device." else "A separate encrypted space for content you want protected.",
            eyebrow = "PRIVACY & SECURITY",
            trailing = if (isUnlocked) {
                { TextButton(onClick = { editingNote = null; onLock() }) { Text("Lock") } }
            } else null,
        )

        errorMessage?.let {
            AkiSectionCard(title = "Vault status") {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }

        if (!isConfigured) {
            AkiSectionCard(title = "Create your encrypted vault", subtitle = "A random 256-bit data key is wrapped by Android Keystore and requires strong biometric authentication. Newer Android versions can also use the device credential.") {
                Text("Vault content and attachments are encrypted with AES-GCM before they are written to app-private storage. The vault key is not stored in plaintext.", style = MaterialTheme.typography.bodyMedium)
                Text("Important: protect your device account and keep your device credential available. Recovery after Keystore key invalidation is not yet supported in this build.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Button(onClick = { showSetupWarning = true }) { Text("Create secure vault") }
            }
        } else if (!isUnlocked) {
            AkiSectionCard(title = "Vault locked", subtitle = "No vault titles, note bodies or attachment names are shown while locked.") {
                Text("Authenticate with your fingerprint/strong biometric or, on supported Android versions, your device screen lock.", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onUnlock) { Text("Unlock vault") }
            }
        } else if (editingNote == null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Private notes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Button(onClick = {
                    val now = System.currentTimeMillis()
                    val created = VaultNote(UUID.randomUUID().toString(), "", "", now, now)
                    scope.launch {
                        onSaveNote(created)
                        editingNote = created
                    }
                    title = ""
                    body = ""
                }) { Text("New secure note") }
            }
            if (notes.isEmpty()) {
                AkiSectionCard(title = "Your vault is empty") {
                    Text("Create a secure note. Its title and body are encrypted before local storage.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                notes.forEach { note ->
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(note.title.ifBlank { "Untitled secure note" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(note.content, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                            Text("${note.attachments.size} encrypted attachments", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { editingNote = note; title = note.title; body = note.content }) { Text("Open") }
                                TextButton(onClick = { pendingDelete = note }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
        } else {
            val current = editingNote!!
            AkiPageHeader(title = "Edit secure note", subtitle = "Changes are encrypted and saved locally.")
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Title") },
                singleLine = true,
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                modifier = Modifier.fillMaxWidth().height(220.dp),
                label = { Text("Private content") },
            )
            AkiSectionCard(title = "Encrypted attachments") {
                if (current.attachments.isEmpty()) {
                    Text("No files attached.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    current.attachments.forEach { attachment ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(attachment.displayName, style = MaterialTheme.typography.bodyMedium)
                                Text("${attachment.mimeType} · ${attachment.sizeBytes} bytes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = {
                                scope.launch {
                                onRemoveAttachment(current, attachment.id)?.let { editingNote = it }
                            }
                            }) { Text("Remove") }
                        }
                    }
                }
                TextButton(onClick = { attachmentPicker.launch(arrayOf("*/*")) }) { Text("Add encrypted file") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { editingNote = null }) { Text("Back") }
                Button(onClick = {
                    val updated = current.copy(
                        title = title.trim(),
                        content = body,
                        updatedAt = System.currentTimeMillis(),
                    )
                    scope.launch {
                        onSaveNote(updated)
                        editingNote = updated
                    }
                }) { Text("Save securely") }
            }
        }
    }

    if (showSetupWarning) {
        AkiConfirmDialog(
            title = "Confirm secure vault setup",
            message = "The vault key is protected by Android Keystore. If the key is invalidated by device security changes, recovery is not available in this build and encrypted content may become inaccessible. Continue only if you understand this limitation.",
            confirmLabel = "I understand — continue",
            onConfirm = { showSetupWarning = false; onCreateVault() },
            onDismiss = { showSetupWarning = false },
        )
    }

    pendingDelete?.let { note ->
        AkiConfirmDialog(
            title = "Delete secure note?",
            message = "This permanently deletes the encrypted note and its encrypted attachments.",
            confirmLabel = "Delete",
            onConfirm = {
                scope.launch {
                    onDeleteNote(note)
                    pendingDelete = null
                }
            },
            onDismiss = { pendingDelete = null },
        )
    }
}
