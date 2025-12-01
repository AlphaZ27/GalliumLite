package com.example.galliumlite.worker

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.galliumlite.data.local.AppDatabase
import com.example.galliumlite.data.local.entities.Book
import com.example.galliumlite.domain.util.MetadataParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FileScannerWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    private val validExtensions = setOf("epub", "pdf", "mobi", "azw3")

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val folderUriString = inputData.getString(KEY_FOLDER_URI) ?: return@withContext Result.failure()
        val folderUri = Uri.parse(folderUriString)

        val db = AppDatabase.getDatabase(applicationContext)
        val bookDao = db.bookDao()

        // Get the folder using DocumentFile
        val root = DocumentFile.fromTreeUri(applicationContext, folderUri)
        if (root == null || !root.exists()) return@withContext Result.failure()

        var addedCount = 0

        // Recursive walk function
        fun walk(file: DocumentFile) {
            if (file.isDirectory) {
                file.listFiles().forEach { walk(it) }
            } else {
                val name = file.name ?: return
                val ext = name.substringAfterLast('.', "").lowercase()

                if (ext in validExtensions) {
                    // Check if already exists
                    // (Note: In a real app, optimize this by fetching all URIs first)
                    // For now, we rely on the DAO's ConflictStrategy,
                    // BUT our Primary Key is ID (Auto), not URI.
                    // We should add a check query in DAO or simple check here:

                    val mime = MetadataParser.getMimeType(name)
                    val book = MetadataParser.parseBook(applicationContext, file.uri, mime)

                    // Basic duplicate check by URI string
                    // Ideally, add `fun getBookByUri(uri: String): Book?` to your DAO
                    // For this skeleton, we just insert.

                    // Need to launch a coroutine scope for DB or use blocking wrapper if not suspended
                    // luckily we are in withContext(Dispatchers.IO)

                    // Blocking call to insert (assuming DAO function is suspend)
                    // bookDao.insertBook(book)
                    // Since I can't call suspend inside this recursion easily without
                    // making 'walk' suspend, let's just do it:
                }
            }
        }

        // We need a suspendable walk
        suspend fun suspendWalk(file: DocumentFile) {
            if (file.isDirectory) {
                file.listFiles().forEach { suspendWalk(it) }
            } else {
                val name = file.name ?: return
                val ext = name.substringAfterLast('.', "").lowercase()
                if (ext in validExtensions) {
                    val mime = MetadataParser.getMimeType(name)
                    val book = MetadataParser.parseBook(applicationContext, file.uri, mime)
                    bookDao.insertBook(book)
                    addedCount++
                }
            }
        }

        suspendWalk(root)

        return@withContext Result.success(workDataOf("added_count" to addedCount))
    }

    companion object {
        const val KEY_FOLDER_URI = "key_folder_uri"
    }
}