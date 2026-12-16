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
fun NotesHomeScreen(notes: List<Note>, onSaveNote: (Note) -> Unit, onDeleteNote: (Note) -> Unit) {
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
            if (editingNote == null && selectedTab != MainTab.Settings) FloatingActionButton(onClick = {
                editingNote = newNote()
            }) { Text("+", style = MaterialTheme.typography.headlineMedium) }
        },
    ) { padding ->
        val current = editingNote
        if (current != null) {
            EditorScreen(current.title, current.content, onSave = { title, body ->
                onSaveNote(current.copy(title = title.trim(), content = body, updatedAt = Instant.now()))
                editingNote = null
            }, onCancel = { editingNote = null })
        } else when (selectedTab) {
            MainTab.Home -> HomeContent(filteredNotes, notes.size, searchQuery, { searchQuery = it },
                { editingNote = it }, { editingNote = newNote() }, padding)
            MainTab.Notes -> NotesContent(filteredNotes, searchQuery, { searchQuery = it },
                { editingNote = it }, onDeleteNote, padding)
            MainTab.Collections -> CollectionsContent(padding)
            MainTab.Settings -> SettingsScreen(padding)
        }
    }
}

@Composable
private fun HomeContent(notes: List<Note>, totalNotes: Int, searchQuery: String, onSearchChange: (String) -> Unit,
    onOpenNote: (Note) -> Unit, onCreateNote: () -> Unit, padding: PaddingValues) {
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
            items(notes.take(8), key = { it.id }) { note -> NoteCard(note, { onOpenNote(note) }) }
        }
    }
}

@Composable
private fun NotesContent(notes: List<Note>, searchQuery: String, onSearchChange: (String) -> Unit,
    onOpenNote: (Note) -> Unit, onDeleteNote: (Note) -> Unit, padding: PaddingValues) {
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("All notes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(searchQuery, onSearchChange, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search notes") })
        Spacer(Modifier.height(14.dp))
        if (notes.isEmpty()) Text("No notes found. Tap + to create one.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(notes, key = { it.id }) { note -> NoteCard(note, { onOpenNote(note) }, { onDeleteNote(note) }) }
        }
    }
}

@Composable
private fun NoteCard(note: Note, onClick: () -> Unit, onDelete: (() -> Unit)? = null) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(16.dp)) {
            Text(note.title.ifBlank { "Untitled note" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
private fun CollectionsContent(padding: PaddingValues) {
    Column(Modifier.fillMaxSize().padding(padding).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Collections", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Text("Keep different parts of life in their own space.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        listOf("Personal", "Journal & reflections", "Work & meetings", "Study & learning", "Ideas & inspiration").forEachIndexed { index, name ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(listOf("✦", "◷", "▣", "⌘", "✧")[index], style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text(name, Modifier.padding(start = 14.dp), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        Text("Custom folders and tags will follow in the organization milestone.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
