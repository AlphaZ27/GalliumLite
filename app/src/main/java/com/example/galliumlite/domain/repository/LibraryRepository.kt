package com.example.galliumlite.domain.repository

import com.example.galliumlite.data.local.AppDatabase
import com.example.galliumlite.data.local.dao.BookDao
import com.example.galliumlite.data.local.dao.FolderDao
import com.example.galliumlite.data.local.dao.ReadingProgressDao
import com.example.galliumlite.data.local.entities.Book
import com.example.galliumlite.data.local.entities.Folder
import com.example.galliumlite.data.local.entities.FolderBookCrossRef
import com.example.galliumlite.data.local.entities.ReadingProgress
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject


class LibraryRepository @Inject constructor(
    private val bookDao: BookDao,
    private val folderDao: FolderDao,
    //private val db: AppDatabase
    private val progressDao: ReadingProgressDao
) {
    // Book Operations
    val allBooks: Flow<List<Book>> = bookDao.getAllBooks()

    //private val progressDao = db.readingProgressDao() // Assumes you pass DB or DAO to constructor

    fun getContentsOfFolder(folderId: Long): Flow<List<Book>> = bookDao.getBooksInFolder(folderId)

    suspend fun importBook(book: Book, folderId: Long? = null) {
        val bookId = bookDao.insertBook(book)
        if (folderId != null) {
            bookDao.insertBookToFolder(FolderBookCrossRef(bookId, folderId))
        }
    }

    // --- Folder Operations ---
    fun getAllFolders(): Flow<List<Folder>> = folderDao.getAllFolders()
    fun getRootFolders(): Flow<List<Folder>> = folderDao.getRootFolders()
    fun getSubFolders(parentId: Long): Flow<List<Folder>> = folderDao.getSubFolders(parentId)

    suspend fun createFolder(name: String, parentId: Long?) {
        folderDao.insertFolder(Folder(name = name, parentId = parentId))
    }

    suspend fun addBooksToFolder(bookIds: Set<Long>, folderId: Long) {
        bookIds.forEach { bookId ->
            bookDao.insertBookToFolder(FolderBookCrossRef(bookId, folderId))
        }
    }

    // --- Progress Operations ---
    // Book Progress
    suspend fun saveProgress(bookId: Long, chapterIndex: Int, pageOffset: Int) {
        val now = System.currentTimeMillis()
        progressDao.saveProgress(ReadingProgress(bookId, chapterIndex, pageOffset, now))
        progressDao.updateBookTimestamp(bookId, now)
    }

    suspend fun getProgress(bookId: Long): ReadingProgress? {
        return progressDao.getProgress(bookId)
    }
}