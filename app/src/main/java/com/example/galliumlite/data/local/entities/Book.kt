package com.example.galliumlite.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val author: String?,
    val description: String?,
    val coverUri: String?,      // Path to locally cached image
    val fileUri: String,        // Content URI or File path
    val mimeType: String,       // e.g., "application/epub+zip"
    val addedAt: Long,
    val lastReadAt: Long? = null,
    val pageCount: Int? = null,
    val fileSize: Long? = null,
    val isDrm: Boolean = false  // Helper to flag unsupported files
)