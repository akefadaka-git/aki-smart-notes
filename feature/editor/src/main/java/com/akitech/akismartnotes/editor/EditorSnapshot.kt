package com.akitech.akismartnotes.editor

import com.akitech.akismartnotes.core.domain.model.NoteAttachment

/**
 * Immutable editor state used to detect meaningful autosave changes.
 */
internal data class EditorSnapshot(
    val title: String,
    val markdown: String,
    val json: String,
    val collectionId: String?,
    val attachments: List<NoteAttachment>,
)
