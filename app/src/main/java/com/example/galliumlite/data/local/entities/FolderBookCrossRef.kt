package com.example.galliumlite.data.local.entities

import androidx.room.Entity

@Entity(primaryKeys = ["bookId", "folderId"])
data class FolderBookCrossRef(
    val bookId: Long,
    val folderId: Long
)