package com.example.galliumlite.ui.reader

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.galliumlite.data.local.AppDatabase
import com.example.galliumlite.data.local.ReaderFont
import com.example.galliumlite.data.local.ReaderPreferences
import com.example.galliumlite.data.local.ReaderSettings
import com.example.galliumlite.data.local.ReaderTheme
import com.example.galliumlite.domain.repository.LibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.siegmann.epublib.domain.Book
import nl.siegmann.epublib.epub.EpubReader

// Table of Contents data class
data class TocEntry(val title: String, val spineIndex: Int)

class EpubReaderViewModel(application: Application) : AndroidViewModel(application) {

    // FIX: Initialize the repository so we can save progress
    private val repository: LibraryRepository = run {
        val db = AppDatabase.getDatabase(application)
        LibraryRepository(db.bookDao(), db.folderDao(), db.readingProgressDao())
    }

    private val preferences = ReaderPreferences(application)

    private var book: Book? = null
    private var spineIndex = 0
    // Add Book ID to track which book we are reading
    private var currentBookId: Long = -1 // Track the current book ID

    // Combine settings with standard loading
    val settings: StateFlow<ReaderSettings> = preferences.readerSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000),
            ReaderSettings(100, ReaderTheme.LIGHT, ReaderFont.SERIF))

    // ToC
    private val _toc = MutableStateFlow<List<TocEntry>>(emptyList())
    val toc: StateFlow<List<TocEntry>> = _toc.asStateFlow()

    private val _currentChapterContent = MutableStateFlow<String?>(null)
    val currentChapterContent: StateFlow<String?> = _currentChapterContent.asStateFlow()

    private val _chapterTitle = MutableStateFlow("Loading...")
    val chapterTitle: StateFlow<String> = _chapterTitle.asStateFlow()

    private val _isFirstChapter = MutableStateFlow(true)
    val isFirstChapter: StateFlow<Boolean> = _isFirstChapter.asStateFlow()

    private val _isLastChapter = MutableStateFlow(false)
    val isLastChapter: StateFlow<Boolean> = _isLastChapter.asStateFlow()

    // Track the initial scroll offset to restore
    private var _initialScrollY = 0
    val initialScrollY: Int get() = _initialScrollY

    fun loadBook(uriString: String, bookId: Long) {
        currentBookId = bookId
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriString)
                val inputStream = getApplication<Application>().contentResolver.openInputStream(uri)
                book = EpubReader().readEpub(inputStream)
                inputStream?.close()

                // Extract TOC and map to Spine Index
                val currentBook = book!!
                val extractedToc = currentBook.tableOfContents.tocReferences.mapNotNull { ref ->
                    // Find where this TOC item lives in the linear spine
                    val index = currentBook.spine.getResourceIndex(ref.resource)
                    if (index >= 0) TocEntry(ref.title ?: "Chapter", index) else null
                }
                // Fallback: If TOC is empty, just list chapters 1..N
                _toc.value = if (extractedToc.isNotEmpty()) extractedToc else {
                    currentBook.spine.spineReferences.mapIndexed { index, _ ->
                        TocEntry("Chapter ${index + 1}", index)
                    }
                }

                // Load the first chapter (Spine Index 0)
                val savedProgress = repository.getProgress(bookId)
                spineIndex = savedProgress?.lastChapterIndex ?: 0
                _initialScrollY = savedProgress?.lastPageOffset ?: 0 // Restore Scroll Y

                loadChapterAtIndex(spineIndex)

            } catch (e: Exception) {
                e.printStackTrace()
                _chapterTitle.value = "Error loading book"
            }
        }
    }

    // Helper to save scroll position updates from the UI
    fun onScrollChange(scrollY: Int) {
        if (currentBookId != -1L) {
            // We debounce this in a real app, but for now direct saving is okay
            // (Room handles high-frequency writes surprisingly well)
            viewModelScope.launch(Dispatchers.IO) {
                repository.saveProgress(currentBookId, spineIndex, scrollY)
            }
        }
    }

    // Jump to specific chapter
    fun jumpToChapter(index: Int) {
        spineIndex = index
        loadChapterAtIndex(spineIndex)
    }

    fun nextChapter() {
        if (book != null && spineIndex < (book!!.spine.size() - 1)) {
            spineIndex++
            loadChapterAtIndex(spineIndex)
        }
    }

    fun previousChapter() {
        if (book != null && spineIndex > 0) {
            spineIndex--
            loadChapterAtIndex(spineIndex)
        }
    }

    private fun loadChapterAtIndex(index: Int) {
        val currentBook = book ?: return
        viewModelScope.launch(Dispatchers.IO) {

            _initialScrollY = 0

            // Save progress
            if (currentBookId != -1L) {
                viewModelScope.launch(Dispatchers.IO) {
                    repository.saveProgress(currentBookId, index, 0)
                }
            }

            val spineReferences = currentBook.spine.spineReferences
            if (index in spineReferences.indices) {
                val resource = spineReferences[index].resource
                val rawHtml = String(resource.data, Charsets.UTF_8)
                val title = currentBook.tableOfContents.tocReferences
                    .find { it.resourceId == resource.id }?.title ?: "Chapter ${index + 1}"

                withContext(Dispatchers.Main) {
                    _currentChapterContent.value = rawHtml
                    _chapterTitle.value = title
                    _isFirstChapter.value = index == 0
                    _isLastChapter.value = index == spineReferences.size - 1
                }
            }
        }
    }

    // --- Settings Actions ---
    fun updateTextSize(newSize: Int) {
        viewModelScope.launch { preferences.updateTextSize(newSize.coerceIn(50, 300)) }
    }

    fun updateTheme(theme: ReaderTheme) {
        viewModelScope.launch { preferences.updateTheme(theme) }
    }

    fun updateFont(font: ReaderFont) {
        viewModelScope.launch { preferences.updateFont(font) }
    }
}