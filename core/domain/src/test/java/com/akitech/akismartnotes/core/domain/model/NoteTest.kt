package com.akitech.akismartnotes.core.domain.model

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NoteTest {
    @Test
    fun newNotePreservesCreationTimestampAndDefaults() {
        val created = Instant.parse("2026-12-16T00:00:00Z")
        val note = Note(
            id = "note-1",
            title = "First note",
            content = "Offline-first",
            createdAt = created,
            updatedAt = created,
        )
        assertEquals(created, note.createdAt)
        assertEquals(created, note.updatedAt)
        assertEquals(emptySet<String>(), note.tags)
        assertFalse(note.isPinned)
        assertFalse(note.isArchived)
        assertFalse(note.isDeleted)
    }
}
