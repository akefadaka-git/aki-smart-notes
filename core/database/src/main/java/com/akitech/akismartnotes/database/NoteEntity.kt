package com.akitech.akismartnotes.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val createdAt: Long,
    val updatedAt: Long,
    val categoryId: String? = null,
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false,
)
