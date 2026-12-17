package com.akitech.akismartnotes.core.domain.model

data class VaultNote(
    val id: String,
    val title: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
    val attachments: List<VaultAttachment> = emptyList(),
)

data class VaultAttachment(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
)
