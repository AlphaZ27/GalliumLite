package com.example.galliumlite.ui.library

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.galliumlite.data.local.AppDatabase
import com.example.galliumlite.data.local.entities.Book
import com.example.galliumlite.data.local.entities.Folder
import com.example.galliumlite.domain.repository.LibraryRepository
import com.example.galliumlite.worker.FileScannerWorker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// Data class for the Tree Structure
data class FolderNode(val folder: Folder, val children: MutableList<FolderNode>)

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LibraryRepository = run {
        val db = AppDatabase.getDatabase(application)
        LibraryRepository(db.bookDao(), db.folderDao(), db.readingProgressDao())
    }

    private val _selectedFolderId = MutableStateFlow<Long?>(null)

    // --- Selection State ---
    private val _selectedBookIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedBookIds: StateFlow<Set<Long>> = _selectedBookIds.asStateFlow()

    // Helper to show/hide context bar
    val isSelectionMode: StateFlow<Boolean> = _selectedBookIds
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // --- Main UI State ---
    val uiState: StateFlow<LibraryUiState> = _selectedFolderId
        .flatMapLatest { folderId ->
            if (folderId == null) repository.allBooks
            else repository.getContentsOfFolder(folderId)
        }
        .map { books ->
            if (books.isEmpty()) LibraryUiState.Empty else LibraryUiState.Success(books)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState.Loading)

    // Flat list (Good for lookups and Dialogs)
    val folders: StateFlow<List<Folder>> = repository.getAllFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Tree Structure (Good for the Drawer)
    val folderTree: StateFlow<List<FolderNode>> = folders
        .map { allFolders ->
            // Create a map of ID -> Node
            val nodes = allFolders.associate { it.id to FolderNode(it, mutableListOf()) }
            val roots = mutableListOf<FolderNode>()

            allFolders.forEach { folder ->
                val node = nodes[folder.id]
                if (node != null) {
                    if (folder.parentId == null) {
                        roots.add(node)
                    } else {
                        val parent = nodes[folder.parentId]
                        parent?.children?.add(node)
                    }
                }
            }
            roots
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Current Folder Name
    val currentFolderName: StateFlow<String> = _selectedFolderId.combine(folders) { id, list ->
        if (id == null) "All Books"
        else list.find { it.id == id }?.name ?: "Unknown Folder"
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "All Books")



    // --- Actions ---

    fun toggleSelection(bookId: Long) {
        val current = _selectedBookIds.value.toMutableSet()
        if (current.contains(bookId)) {
            current.remove(bookId)
        } else {
            current.add(bookId)
        }
        _selectedBookIds.value = current
    }

    fun clearSelection() {
        _selectedBookIds.value = emptySet()
    }

    fun addSelectedBooksToFolder(folderId: Long) {
        viewModelScope.launch {
            repository.addBooksToFolder(_selectedBookIds.value, folderId)
            clearSelection() // Exit selection mode after adding
        }
    }

    fun selectFolder(id: Long?) {
        _selectedFolderId.value = id
    }

    fun createFolder(name: String) {
        viewModelScope.launch {
            repository.createFolder(name, null) // Creating root folders for now
        }
    }

    fun scanFolder(uri: Uri) {
        val contentResolver = getApplication<Application>().contentResolver
        val takeFlags: Int = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        contentResolver.takePersistableUriPermission(uri, takeFlags)

        val data = workDataOf(FileScannerWorker.KEY_FOLDER_URI to uri.toString())
        val scanWork = OneTimeWorkRequestBuilder<FileScannerWorker>()
            .setInputData(data)
            .build()
        WorkManager.getInstance(getApplication()).enqueue(scanWork)
    }
}

// Simple State definition
sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data object Empty : LibraryUiState
    data class Success(val books: List<Book>) : LibraryUiState
}

