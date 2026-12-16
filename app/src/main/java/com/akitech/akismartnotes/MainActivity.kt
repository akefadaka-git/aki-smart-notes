package com.akitech.akismartnotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.room.Room
import com.akitech.akismartnotes.database.NoteEntity
import com.akitech.akismartnotes.database.NotesDatabase
import com.akitech.akismartnotes.designsystem.AkiSmartNotesTheme
import com.akitech.akismartnotes.notes.Note
import com.akitech.akismartnotes.notes.NotesHomeScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var notesDatabase: NotesDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        notesDatabase = Room.databaseBuilder(
            applicationContext,
            NotesDatabase::class.java,
            "aki-smart-notes.db",
        ).build()
        val noteDao = notesDatabase.noteDao()
        var notes by mutableStateOf(emptyList<Note>())

        activityScope.launch {
            notes = withContext(Dispatchers.IO) { noteDao.getAll().map(NoteEntity::toNote) }
        }

        setContent {
            AkiSmartNotesTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NotesHomeScreen(
                        notes = notes,
                        onSaveNote = { note ->
                            activityScope.launch {
                                withContext(Dispatchers.IO) { noteDao.upsert(note.toEntity()) }
                                notes = withContext(Dispatchers.IO) { noteDao.getAll().map(NoteEntity::toNote) }
                            }
                        },
                        onDeleteNote = { note ->
                            activityScope.launch {
                                withContext(Dispatchers.IO) { noteDao.delete(note.toEntity()) }
                                notes = withContext(Dispatchers.IO) { noteDao.getAll().map(NoteEntity::toNote) }
                            }
                        },
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        activityScope.cancel()
        super.onDestroy()
    }
}

private fun NoteEntity.toNote() = Note(id = id, title = title, body = body, updatedAt = updatedAt)

private fun Note.toEntity() = NoteEntity(id = id, title = title, body = body, updatedAt = updatedAt)
