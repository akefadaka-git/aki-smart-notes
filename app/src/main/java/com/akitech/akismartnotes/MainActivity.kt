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
import com.akitech.akismartnotes.core.domain.model.NoteCollection
import com.akitech.akismartnotes.database.CollectionEntity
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
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = Room.databaseBuilder(
            applicationContext,
            NotesDatabase::class.java,
            "aki-smart-notes.db",
        ).addMigrations(NotesDatabase.MIGRATION_1_2, NotesDatabase.MIGRATION_2_3).build()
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
                                withContext(Dispatchers.IO) { noteDao.delete(note.toEntity()) }
                                notes = withContext(Dispatchers.IO) { noteDao.getAll().map(NoteEntity::toDomain) }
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
    categoryId = categoryId,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    isArchived = isArchived,
    isDeleted = isDeleted,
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
