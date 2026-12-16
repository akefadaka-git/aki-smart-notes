package com.akitech.akismartnotes.notes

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
import com.akitech.akismartnotes.editor.EditorScreen
import com.akitech.akismartnotes.settings.SettingsScreen
import java.text.DateFormat
import java.time.Instant
import java.util.Date
import java.util.UUID

private enum class MainTab(val label: String, val glyph: String) {
    Home("Home", "⌂"), Notes("Notes", "▤"), Collections("Collections", "▦"), Settings("Settings", "⚙")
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
    onCreateCollection: (String) -> Unit,
    onDeleteCollection: (NoteCollection) -> Unit,
) {
    var selectedTab by remember { mutableStateOf(MainTab.Home) }
    var editingNote by remember { mutableStateOf<Note?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val filteredNotes = remember(notes, searchQuery) {
        notes.filter { it.title.contains(searchQuery, true) || it.content.contains(searchQuery, true) }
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
            if (editingNote == null && selectedTab != MainTab.Settings && selectedTab != MainTab.Collections) {
                FloatingActionButton(onClick = { editingNote = newNote() }) {
                    Text("+", style = MaterialTheme.typography.headlineMedium)
                }
            }
        },
    ) { padding ->
        val current = editingNote
        if (current != null) {
            EditorScreen(
                noteTitle = current.title,
                noteBody = current.content,
                collections = collections,
                selectedCollectionId = current.categoryId,
                onAutosave = { title, body, collectionId ->
                    onSaveNote(current.copy(
                        title = title.trim(),
                        content = body,
                        categoryId = collectionId,
                        updatedAt = Instant.now(),
                    ))
                },
                onSave = { title, body, collectionId ->
                    onSaveNote(current.copy(
                        title = title.trim(),
                        content = body,
                        categoryId = collectionId,
                        updatedAt = Instant.now(),
                    ))
                    editingNote = null
                },
                onCancel = { editingNote = null },
            )
        } else when (selectedTab) {
            MainTab.Home -> HomeContent(
                filteredNotes, notes.size, collections, searchQuery, { searchQuery = it },
                { editingNote = it }, { editingNote = newNote() }, padding,
            )
            MainTab.Notes -> NotesContent(
                filteredNotes, collections, searchQuery, { searchQuery = it },
                { editingNote = it }, onDeleteNote, padding,
            )
            MainTab.Collections -> CollectionsContent(collections, notes, onCreateCollection, onDeleteCollection, padding)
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
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("AKI SMART NOTES", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("Your thoughts, beautifully\norganized.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("A private space for everything on your mind.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(22.dp))
        OutlinedTextField(searchQuery, onSearchChange, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search your notes") }, leadingIcon = { Text("⌕") })
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Recent notes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("$totalNotes saved", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        if (notes.isEmpty()) Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Your space starts here", style = MaterialTheme.typography.titleMedium)
                Text("Capture an idea, make a plan, or write a reflection. Your notes stay on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    onOpenNote: (Note) -> Unit,
    onDeleteNote: (Note) -> Unit,
    padding: PaddingValues,
) {
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("All notes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(searchQuery, onSearchChange, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search notes") })
        Spacer(Modifier.height(14.dp))
        if (notes.isEmpty()) Text("No notes found. Tap + to create one.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(notes, key = { it.id }) { note ->
                NoteCard(note, collections.firstOrNull { it.id == note.categoryId }?.name, { onOpenNote(note) }, { onDeleteNote(note) })
            }
        }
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
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Collections", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Button(onClick = { collectionName = ""; showCreateDialog = true }) { Text("New") }
        }
        Text("Create your own spaces and assign notes while editing.", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
