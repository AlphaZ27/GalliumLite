package com.example.galliumlite.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.galliumlite.data.local.dao.BookDao
import com.example.galliumlite.data.local.dao.FolderDao
import com.example.galliumlite.data.local.dao.ReadingProgressDao
import com.example.galliumlite.data.local.entities.Book
import com.example.galliumlite.data.local.entities.Folder
import com.example.galliumlite.data.local.entities.FolderBookCrossRef
import com.example.galliumlite.data.local.entities.ReadingProgress


@Database(
    entities = [Book::class, Folder::class, FolderBookCrossRef::class, ReadingProgress::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun folderDao(): FolderDao
    abstract fun readingProgressDao(): ReadingProgressDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "reader_app_db"
                )
                    .fallbackToDestructiveMigration() // Wipes data on schema change
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}