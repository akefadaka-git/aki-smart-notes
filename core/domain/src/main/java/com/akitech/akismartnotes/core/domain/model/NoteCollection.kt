package com.akitech.akismartnotes.core.domain.model

import java.time.Instant

data class NoteCollection(
    val id: String,
    val name: String,
    val createdAt: Instant,
)
