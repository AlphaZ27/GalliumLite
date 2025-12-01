package com.example.galliumlite.ui.reader


import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDeepLinkRequest.Builder.Companion.fromUri
import com.github.barteksc.pdfviewer.PDFView
import com.github.barteksc.pdfviewer.scroll.DefaultScrollHandle
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    bookUri: String,
    bookId: Long,
    onBackClick: () -> Unit,
    viewModel: PdfReaderViewModel = viewModel()
) {

    // Load saved progress when screen opens
    LaunchedEffect(bookId) {
        viewModel.loadProgress(bookId)
    }

    val initialPage by viewModel.initialPage.collectAsState()
    // PDFView state management
    var pdfView: PDFView? by remember { mutableStateOf(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reading PDF") }, // You can pass the actual title later
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize().background(Color.White)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    PDFView(context, null).apply {
                        pdfView = this

                        val uri = Uri.parse(bookUri)

                        // Load the PDF
                        // Note: For content:// URIs (SAF), we use fromUri
                        // For file:// URIs, we use fromFile
                        fromUri(uri)
                            .defaultPage(initialPage) // Jump to saved page
                            .enableSwipe(true)
                            .swipeHorizontal(false) // Vertical scrolling is standard for PDFs
                            .enableDoubletap(true)
                            .scrollHandle(DefaultScrollHandle(context))
                            .spacing(10) // Spacing between pages
                            .onPageChange { page, _ ->
                                viewModel.saveProgress(bookId, page)
                            }
                            .load()
                    }
                },
                // If initialPage changes *after* creation (rare race condition), jump to it
                update = { view ->
                    if (view.currentPage != initialPage && initialPage > 0) {
                        view.jumpTo(initialPage)
                    }
                }
            )
        }
    }
}