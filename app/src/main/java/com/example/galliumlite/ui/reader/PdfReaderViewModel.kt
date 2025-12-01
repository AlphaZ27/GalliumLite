package com.example.galliumlite.ui.reader

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.galliumlite.data.local.AppDatabase
import com.example.galliumlite.domain.repository.LibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PdfReaderViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LibraryRepository

    // We use this to tell the UI which page to jump to initially
    private val _initialPage = MutableStateFlow(0)
    val initialPage = _initialPage.asStateFlow()

    init {
        val db = AppDatabase.getDatabase(application)
        repository = LibraryRepository(db.bookDao(), db.folderDao(), db.readingProgressDao())
    }

    fun loadProgress(bookId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val progress = repository.getProgress(bookId)
            if (progress != null) {
                _initialPage.value = progress.lastPageOffset
            }
        }
    }

    fun saveProgress(bookId: Long, pageIndex: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            // PDF doesn't use "Chapters", so we store page in 'pageOffset' and 0 for chapter
            repository.saveProgress(bookId, 0, pageIndex)
        }
    }
}