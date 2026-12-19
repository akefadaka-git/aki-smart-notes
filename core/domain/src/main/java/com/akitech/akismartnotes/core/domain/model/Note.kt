package com.akitech.akismartnotes.core.domain.model

import java.time.Instant

/**
 * Domain representation of a note.
 * createdAt is immutable; recordedAt and eventAt are separate concepts.
 */
data class Note(
    val id: String,
    val title: String,
    val content: String,
    val categoryId: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant,
    val recordedAt: Instant? = null,
    val eventAt: Instant? = null,
    val language: String = "en",
    val tags: Set<String> = emptySet(),
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false,
    val syncVersion: Long = 0L,
    val attachments: List<NoteAttachment> = emptyList(),
    /** Lossless structured rich-text document JSON; null means legacy Markdown content. */
    val richDocumentJson: String? = null,
)
