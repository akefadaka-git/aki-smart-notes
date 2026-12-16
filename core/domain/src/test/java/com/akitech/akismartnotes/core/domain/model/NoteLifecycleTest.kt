package com.akitech.akismartnotes.core.domain.model

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteLifecycleTest {
    private val createdAt = Instant.parse("2026-12-01T10:00:00Z")
    private val changedAt = Instant.parse("2026-12-16T10:00:00Z")
    private val note = Note(
        id = "lifecycle-note",
        title = "Lifecycle test",
        content = "Keep this content",
        createdAt = createdAt,
        updatedAt = createdAt,
    )

    @Test
    fun archiveRemovesNoteFromActiveStateWithoutChangingCreationTime() {
        val archived = NoteLifecycle.archive(note, changedAt)
        assertTrue(archived.isArchived)
        assertFalse(archived.isDeleted)
        assertEquals(createdAt, archived.createdAt)
        assertEquals(changedAt, archived.updatedAt)
        assertEquals(note.content, archived.content)
    }

    @Test
    fun movingArchivedNoteToTrashClearsArchiveFlag() {
        val trashed = NoteLifecycle.moveToTrash(NoteLifecycle.archive(note, changedAt), changedAt)
        assertFalse(trashed.isArchived)
        assertTrue(trashed.isDeleted)
        assertEquals(createdAt, trashed.createdAt)
    }

    @Test
    fun restoringFromArchiveReturnsNoteToActiveState() {
        val restored = NoteLifecycle.restoreFromArchive(NoteLifecycle.archive(note, changedAt), changedAt)
        assertFalse(restored.isArchived)
        assertFalse(restored.isDeleted)
        assertEquals(note.id, restored.id)
        assertEquals(note.content, restored.content)
    }

    @Test
    fun restoringFromTrashReturnsNoteToActiveState() {
        val restored = NoteLifecycle.restoreFromTrash(NoteLifecycle.moveToTrash(note, changedAt), changedAt)
        assertFalse(restored.isArchived)
        assertFalse(restored.isDeleted)
        assertEquals(note.id, restored.id)
        assertEquals(note.content, restored.content)
    }
}
