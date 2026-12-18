package com.akitech.akismartnotes.notes

import android.net.Uri
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.akitech.akismartnotes.core.domain.model.Note
import com.akitech.akismartnotes.core.domain.model.NoteCollection
import com.akitech.akismartnotes.core.domain.model.NoteAttachment
import com.akitech.akismartnotes.core.domain.model.NoteLifecycle
import com.akitech.akismartnotes.core.domain.model.VaultNote
import com.akitech.akismartnotes.editor.EditorScreen
import com.akitech.akismartnotes.designsystem.AkiPageHeader
import com.akitech.akismartnotes.designsystem.AkiConfirmDialog
import com.akitech.akismartnotes.designsystem.AkiBarChartCard
import com.akitech.akismartnotes.designsystem.AkiChartEntry
import com.akitech.akismartnotes.designsystem.AkiStatCard
import com.akitech.akismartnotes.designsystem.AkiSectionCard
import com.akitech.akismartnotes.settings.SettingsScreen
import com.akitech.akismartnotes.settings.VaultScreen
import java.text.DateFormat
import java.time.Instant
import java.util.Date
import java.util.UUID
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

private enum class MainTab(val label: String, val glyph: String) {
    Home("Home", "⌂"), Notes("Notes", "▤"), Collections("Collections", "▦"), Vault("Vault", "◇"), Settings("Settings", "⚙")
}

private enum class NoteView(val label: String) {
    ACTIVE("Active"), ARCHIVED("Archived"), TRASH("Trash")
}

private fun newNote(): Note {
    val now = Instant.now()
    return Note(id = UUID.randomUUID().toString(), title = "", content = "", createdAt = now, updatedAt = now)
}

@Composable
fun NotesHomeScreen(
    notes: List<Note>,
    collections: List<NoteCollection>,
    onSaveNote: (Note) -> Unit,
    onDeleteNote: (Note) -> Unit,
    onAddAttachment: suspend (Note, Uri) -> NoteAttachment?,
    onAttachmentContentUri: (NoteAttachment) -> String?,
    onRemoveAttachment: suspend (Note, NoteAttachment) -> Unit,
    onLoadAttachmentImage: suspend (NoteAttachment) -> Bitmap?,
    onOpenAttachment: (NoteAttachment) -> String?,
    onCreateCollection: (String) -> Unit,
    onDeleteCollection: (NoteCollection) -> Unit,
    vaultConfigured: Boolean,
    vaultUnlocked: Boolean,
    vaultNotes: List<VaultNote>,
    vaultError: String?,
    onCreateVault: () -> Unit,
    onUnlockVault: () -> Unit,
    onLockVault: () -> Unit,
    onSaveVaultNote: suspend (VaultNote) -> Unit,
    onDeleteVaultNote: suspend (VaultNote) -> Unit,
    onAddVaultAttachment: suspend (VaultNote, Uri) -> VaultNote?,
    onRemoveVaultAttachment: suspend (VaultNote, String) -> VaultNote?,
) {
    var selectedTab by remember { mutableStateOf(MainTab.Home) }
    var previousTab by remember { mutableStateOf(MainTab.Home) }
    LaunchedEffect(selectedTab) {
        if (previousTab == MainTab.Vault && selectedTab != MainTab.Vault) onLockVault()
        previousTab = selectedTab
    }
    var editingNote by remember { mutableStateOf<Note?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var noteView by remember { mutableStateOf(NoteView.ACTIVE) }
    val activeNotes = remember(notes) { notes.filter { !it.isArchived && !it.isDeleted } }
    val filteredNotes = remember(activeNotes, searchQuery) {
        activeNotes.filter { it.title.contains(searchQuery, true) || it.content.contains(searchQuery, true) }
            .sortedByDescending { it.updatedAt }
    }
    Scaffold(
        bottomBar = {
            if (editingNote == null) NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(selected = selectedTab == tab, onClick = { selectedTab = tab },
                        icon = { Text(tab.glyph) }, label = { Text(tab.label) })
                }
            }
        },
        floatingActionButton = {
            if (editingNote == null && selectedTab != MainTab.Settings && selectedTab != MainTab.Collections && selectedTab != MainTab.Vault) {
                FloatingActionButton(onClick = { editingNote = newNote() }) {
                    Text("+", style = MaterialTheme.typography.headlineMedium)
                }
            }
        },
    ) { padding ->
        val current = editingNote
        if (current != null) {
            EditorScreen(
                noteId = current.id,
                noteTitle = current.title,
                noteBody = current.content,
                initialDocumentJson = current.richDocumentJson,
                initialAttachments = current.attachments,
                collections = collections,
                selectedCollectionId = current.categoryId,
                onAutosave = { title, body, richDocumentJson, collectionId, attachments ->
                    onSaveNote(current.copy(
                        title = title.trim(),
                        content = body,
                        categoryId = collectionId,
                        attachments = attachments,
                        richDocumentJson = richDocumentJson,
                        updatedAt = Instant.now(),
                    ))
                },
                onSave = { title, body, richDocumentJson, collectionId, attachments ->
                    onSaveNote(current.copy(
                        title = title.trim(),
                        content = body,
                        categoryId = collectionId,
                        attachments = attachments,
                        richDocumentJson = richDocumentJson,
                        updatedAt = Instant.now(),
                    ))
                    editingNote = null
                },
                onAddAttachment = { uri -> onAddAttachment(current, uri) },
                onAttachmentContentUri = onAttachmentContentUri,
                onRemoveAttachment = { attachment -> onRemoveAttachment(current, attachment) },
                onLoadImage = onLoadAttachmentImage,
                onOpenAttachment = onOpenAttachment,
                onCancel = { editingNote = null },
            )
        } else when (selectedTab) {
            MainTab.Home -> HomeContent(
                filteredNotes, activeNotes.size, collections, searchQuery, { searchQuery = it },
                { editingNote = it }, { editingNote = newNote() }, padding,
            )
            MainTab.Notes -> NotesContent(
                notes, collections, searchQuery, { searchQuery = it }, noteView, { noteView = it },
                { editingNote = it }, onSaveNote, onDeleteNote, padding,
            )
            MainTab.Collections -> CollectionsContent(collections, notes, onCreateCollection, onDeleteCollection, padding)
            MainTab.Vault -> VaultScreen(
                contentPadding = padding,
                isConfigured = vaultConfigured,
                isUnlocked = vaultUnlocked,
                notes = vaultNotes,
                errorMessage = vaultError,
                onCreateVault = onCreateVault,
                onUnlock = onUnlockVault,
                onLock = onLockVault,
                onSaveNote = onSaveVaultNote,
                onDeleteNote = onDeleteVaultNote,
                onAddAttachment = onAddVaultAttachment,
                onRemoveAttachment = onRemoveVaultAttachment,
            )
            MainTab.Settings -> SettingsScreen(padding)
        }
    }
}

@Composable
private fun HomeContent(
    notes: List<Note>,
    totalNotes: Int,
    collections: List<NoteCollection>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onOpenNote: (Note) -> Unit,
    onCreateNote: () -> Unit,
    padding: PaddingValues,
) {
    val activityEntries = remember(notes) {
        val today = LocalDate.now()
        (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            AkiChartEntry(
                label = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                value = notes.count { note ->
                    note.updatedAt.atZone(ZoneId.systemDefault()).toLocalDate() == day
                }.toFloat(),
            )
        }
    }
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("AKI SMART NOTES", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("Your thoughts, beautifully\norganized.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("A private space for everything on your mind.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(22.dp))
        OutlinedTextField(searchQuery, onSearchChange, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search your notes") }, leadingIcon = { Text("⌕") })
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AkiStatCard("Notes", totalNotes.toString(), modifier = Modifier.weight(1f))
            AkiStatCard("Collections", collections.size.toString(), modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        AkiBarChartCard(
            title = "Writing activity · last 7 days",
            entries = if (notes.isEmpty()) emptyList() else activityEntries,
            emptyMessage = "Your writing activity will appear here after you create notes.",
        )
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Recent notes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("$totalNotes saved", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        if (notes.isEmpty()) {
            AkiSectionCard(
                title = "Your space starts here",
                subtitle = "Capture an idea, make a plan, or write a reflection. Your notes stay on this device.",
            ) {
                Button(onClick = onCreateNote) { Text("Create your first note") }
            }
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(notes.take(8), key = { it.id }) { note ->
                NoteCard(note, collections.firstOrNull { it.id == note.categoryId }?.name, { onOpenNote(note) })
            }
        }
    }
}

@Composable
private fun NotesContent(
    notes: List<Note>,
    collections: List<NoteCollection>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    noteView: NoteView,
    onNoteViewChange: (NoteView) -> Unit,
    onOpenNote: (Note) -> Unit,
    onUpdateNote: (Note) -> Unit,
    onPermanentlyDelete: (Note) -> Unit,
    padding: PaddingValues,
) {
    var notePendingPermanentDelete by remember { mutableStateOf<Note?>(null) }
    val visibleNotes = remember(notes, searchQuery, noteView) {
        notes.filter { note ->
            when (noteView) {
                NoteView.ACTIVE -> !note.isArchived && !note.isDeleted
                NoteView.ARCHIVED -> note.isArchived && !note.isDeleted
                NoteView.TRASH -> note.isDeleted
            }
        }.filter { it.title.contains(searchQuery, true) || it.content.contains(searchQuery, true) }
            .sortedByDescending { it.updatedAt }
    }
    val activityEntries = remember(notes) {
        val today = LocalDate.now()
        (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            AkiChartEntry(
                label = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                value = notes.count { it.updatedAt.atZone(ZoneId.systemDefault()).toLocalDate() == day }.toFloat(),
            )
        }
    }
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(24.dp))
        AkiPageHeader(title = "Notes", subtitle = "Capture, organize and revisit your ideas.")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NoteView.entries.forEach { view ->
                TextButton(onClick = { onNoteViewChange(view) }) {
                    Text(if (noteView == view) "✓ ${view.label}" else view.label)
                }
            }
        }
        OutlinedTextField(searchQuery, onSearchChange, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search notes") })
        Spacer(Modifier.height(14.dp))
        if (visibleNotes.isEmpty()) {
            Text(
                when (noteView) {
                    NoteView.ACTIVE -> "No active notes. Create a note or check Archive and Trash."
                    NoteView.ARCHIVED -> "No archived notes."
                    NoteView.TRASH -> "Trash is empty."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(visibleNotes, key = { it.id }) { note ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(note.title.ifBlank { "Untitled note" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        collections.firstOrNull { it.id == note.categoryId }?.let {
                            Text(it.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(note.content.ifBlank { "No additional text" }, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(note.updatedAt.toEpochMilli())),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (noteView != NoteView.TRASH) {
                                TextButton(onClick = { onOpenNote(note) }) { Text("Open") }
                            }
                            when (noteView) {
                                NoteView.ACTIVE -> {
                                    TextButton(onClick = { onUpdateNote(NoteLifecycle.archive(note)) }) { Text("Archive") }
                                    TextButton(onClick = { onUpdateNote(NoteLifecycle.moveToTrash(note)) }) { Text("Move to Trash") }
                                }
                                NoteView.ARCHIVED -> {
                                    TextButton(onClick = { onUpdateNote(NoteLifecycle.restoreFromArchive(note)) }) { Text("Restore") }
                                    TextButton(onClick = { onUpdateNote(note.copy(isArchived = false, isDeleted = true, updatedAt = Instant.now())) }) { Text("Move to Trash") }
                                }
                                NoteView.TRASH -> {
                                    TextButton(onClick = { onUpdateNote(NoteLifecycle.restoreFromTrash(note)) }) { Text("Restore") }
                                    TextButton(onClick = { notePendingPermanentDelete = note }) { Text("Delete permanently") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    notePendingPermanentDelete?.let { note ->
        AkiConfirmDialog(
            title = "Delete permanently?",
            message = "This permanently removes this note from this device. This action cannot be undone.",
            confirmLabel = "Delete permanently",
            onConfirm = {
                onPermanentlyDelete(note)
                notePendingPermanentDelete = null
            },
            onDismiss = { notePendingPermanentDelete = null },
        )
    }
}

@Composable
private fun NoteCard(note: Note, collectionName: String?, onClick: () -> Unit, onDelete: (() -> Unit)? = null) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(16.dp)) {
            Text(note.title.ifBlank { "Untitled note" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (collectionName != null) {
                Spacer(Modifier.height(4.dp))
                Text(collectionName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(5.dp))
            Text(note.content.ifBlank { "No additional text" }, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(note.updatedAt.toEpochMilli())),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (onDelete != null) TextButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun CollectionsContent(
    collections: List<NoteCollection>,
    notes: List<Note>,
    onCreateCollection: (String) -> Unit,
    onDeleteCollection: (NoteCollection) -> Unit,
    padding: PaddingValues,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var collectionName by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(padding).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AkiPageHeader(
            title = "Collections",
            subtitle = "Create focused spaces and assign notes while editing.",
            trailing = { Button(onClick = { collectionName = ""; showCreateDialog = true }) { Text("New") } },
        )
        if (collections.isEmpty()) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Text("No custom collections yet. Create one to organize your notes.", Modifier.padding(18.dp))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(collections, key = { it.id }) { collection ->
                    val count = notes.count { it.categoryId == collection.id }
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                        Row(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(collection.name, style = MaterialTheme.typography.titleMedium)
                                Text("$count notes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onDeleteCollection(collection) }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New collection") },
            text = {
                OutlinedTextField(
                    value = collectionName,
                    onValueChange = { collectionName = it },
                    singleLine = true,
                    label = { Text("Collection name") },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreateCollection(collectionName.trim())
                        showCreateDialog = false
                    },
                    enabled = collectionName.isNotBlank(),
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } },
        )
    }
}
