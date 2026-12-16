package com.akitech.akismartnotes.core.domain.model

import java.time.Instant

/** Pure note lifecycle transitions. Permanent deletion is performed by the data layer. */
object NoteLifecycle {
    fun archive(note: Note, at: Instant = Instant.now()): Note =
        note.copy(isArchived = true, isDeleted = false, updatedAt = at)

    fun moveToTrash(note: Note, at: Instant = Instant.now()): Note =
        note.copy(isArchived = false, isDeleted = true, updatedAt = at)

    fun restoreFromArchive(note: Note, at: Instant = Instant.now()): Note =
        note.copy(isArchived = false, isDeleted = false, updatedAt = at)

    fun restoreFromTrash(note: Note, at: Instant = Instant.now()): Note =
        note.copy(isArchived = false, isDeleted = false, updatedAt = at)
}
