package com.akitech.akismartnotes.core.domain.model

/**
 * Metadata for a note attachment stored in the app-private files directory.
 * The relative path is never a cloud URL and is not uploaded automatically.
 */
data class NoteAttachment(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val relativePath: String,
    val sizeBytes: Long,
)
