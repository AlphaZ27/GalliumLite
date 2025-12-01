package com.example.galliumlite.data.local.dao

import androidx.room.*
import com.example.galliumlite.data.local.entities.Book
import com.example.galliumlite.data.local.entities.FolderBookCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    // Basic CRUD
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: Book): Long

    @Delete
    suspend fun deleteBook(book: Book)

    // Fetch all books (for "All Books" view)
    @Query("SELECT * FROM books ORDER BY title ASC")
    fun getAllBooks(): Flow<List<Book>>

    // Search query
    @Query("SELECT * FROM books WHERE title LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%'")
    fun searchBooks(query: String): Flow<List<Book>>

    // Get books in a specific folder (Using Inner Join via CrossRef)
    @Query("""
        SELECT books.* FROM books 
        INNER JOIN FolderBookCrossRef ON books.id = FolderBookCrossRef.bookId 
        WHERE FolderBookCrossRef.folderId = :folderId
    """)
    fun getBooksInFolder(folderId: Long): Flow<List<Book>>

    // Link a book to a folder
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBookToFolder(crossRef: FolderBookCrossRef)
}