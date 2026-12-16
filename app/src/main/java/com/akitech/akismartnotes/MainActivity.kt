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
import com.akitech.akismartnotes.core.domain.model.Note
import com.akitech.akismartnotes.database.NoteEntity
import com.akitech.akismartnotes.database.NotesDatabase
import com.akitech.akismartnotes.designsystem.AkiSmartNotesTheme
import com.akitech.akismartnotes.notes.NotesHomeScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

class MainActivity : ComponentActivity() {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = Room.databaseBuilder(
            applicationContext,
            NotesDatabase::class.java,
            "aki-smart-notes.db",
        ).build()
        val noteDao = database.noteDao()
        var notes by mutableStateOf(emptyList<Note>())

        activityScope.launch {
            notes = withContext(Dispatchers.IO) { noteDao.getAll().map(NoteEntity::toDomain) }
        }

        setContent {
            AkiSmartNotesTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NotesHomeScreen(
                        notes = notes,
                        onSaveNote = { note ->
                            activityScope.launch {
                                withContext(Dispatchers.IO) { noteDao.upsert(note.toEntity()) }
                                notes = withContext(Dispatchers.IO) { noteDao.getAll().map(NoteEntity::toDomain) }
                            }
                        },
                        onDeleteNote = { note ->
                            activityScope.launch {
                                withContext(Dispatchers.IO) { noteDao.delete(note.toEntity()) }
                                notes = withContext(Dispatchers.IO) { noteDao.getAll().map(NoteEntity::toDomain) }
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

private fun NoteEntity.toDomain() = Note(
    id = id,
    title = title,
    content = body,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
)

private fun Note.toEntity() = NoteEntity(
    id = id,
    title = title,
    body = content,
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
)
