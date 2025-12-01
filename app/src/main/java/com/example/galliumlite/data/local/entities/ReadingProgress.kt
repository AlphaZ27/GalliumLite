package com.example.galliumlite.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "reading_progress",
    foreignKeys = [
        ForeignKey(
            entity = Book::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ReadingProgress(
    @PrimaryKey val bookId: Long,
    val lastChapterIndex: Int, // Used for EPUB (Spine Index)
    val lastPageOffset: Int,   // Used for PDF (Page Number) or EPUB (Scroll Y - optional)
    val lastReadTime: Long = System.currentTimeMillis()
)