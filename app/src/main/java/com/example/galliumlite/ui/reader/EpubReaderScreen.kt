package com.example.galliumlite.ui.reader

import android.view.ViewTreeObserver
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.galliumlite.data.local.ReaderFont
import com.example.galliumlite.data.local.ReaderSettings
import com.example.galliumlite.data.local.ReaderTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpubReaderScreen(
    bookUri: String,
    bookId: Long,
    onBackClick: () -> Unit,
    viewModel: EpubReaderViewModel = viewModel()
) {
    // Load book when entering screen
    LaunchedEffect(bookUri) {
        viewModel.loadBook(bookUri, bookId)
    }

    val htmlContent by viewModel.currentChapterContent.collectAsState()
    val chapterTitle by viewModel.chapterTitle.collectAsState()
    val isFirst by viewModel.isFirstChapter.collectAsState()
    val isLast by viewModel.isLastChapter.collectAsState()
    val toc by viewModel.toc.collectAsState()
    // Renamed 'settings' to 'readerSettings' to avoid conflict with WebView.settings
    val readerSettings by viewModel.settings.collectAsState()

    // We need to know when to restore the scroll position
    val initialScrollY = viewModel.initialScrollY

    var showSettings by remember { mutableStateOf(false) }
    var showToc by remember { mutableStateOf(false) }
    var webView: WebView? by remember { mutableStateOf(null) }

    // Coroutine scope for scroll delays
    val scope = rememberCoroutineScope()

    // Effect: Apply settings via JS when they change
    LaunchedEffect(readerSettings) {
        webView?.evaluateJavascript("""
            document.body.style.fontSize = '${readerSettings.textSize}%';
            document.body.style.backgroundColor = '${readerSettings.themeMode.bgColor}';
            document.body.style.color = '${readerSettings.themeMode.textColor}';
            document.body.style.fontFamily = '${readerSettings.fontFamily.cssName}';
        """.trimIndent(), null)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = chapterTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // TOC Button
                    IconButton(onClick = { showToc = true }) {
                        Icon(Icons.AutoMirrored.Filled.List, "Table of Contents")
                    }
                    // Settings Button
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(android.graphics.Color.parseColor(readerSettings.themeMode.bgColor)),
                    titleContentColor = Color(android.graphics.Color.parseColor(readerSettings.themeMode.textColor)),
                    navigationIconContentColor = Color(android.graphics.Color.parseColor(readerSettings.themeMode.textColor)),
                    actionIconContentColor = Color(android.graphics.Color.parseColor(readerSettings.themeMode.textColor))
                )
            )
        },
        bottomBar = {
            BottomAppBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                // Previous Chapter Button
                IconButton(
                    onClick = { viewModel.previousChapter() },
                    enabled = !isFirst
                ) {
                    Icon(Icons.Default.ChevronLeft, "Previous Chapter")
                }

                // Spacer to push Next button to the right
                Box(Modifier.weight(1f))

                // Next Chapter Button
                IconButton(
                    onClick = { viewModel.nextChapter() },
                    enabled = !isLast
                ) {
                    Icon(Icons.Default.ChevronRight, "Next Chapter")
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (htmlContent != null) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = false

                            // Important: Disable scrollbars for cleaner look (optional)
                            isVerticalScrollBarEnabled = false

                            // 1. Listen for scroll changes
                            setOnScrollChangeListener { _, _, scrollY, _, _ ->
                                viewModel.onScrollChange(scrollY)
                            }

                            // 2. Set client to detect load finish
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    // Slight delay to ensure rendering is complete before scrolling
                                    // This is a common hack for WebViews
                                    if (initialScrollY > 0) {
                                        scope.launch {
                                            delay(100)
                                            view?.scrollTo(0, initialScrollY)
                                        }
                                    }
                                }
                            }
                        }
                    },
                    update = { view ->
                        webView = view
                        // Inject basic CSS structure so our JS works on all books
                        val css = """
                            <style>
                                body { 
                                    padding: 16px; 
                                    line-height: 1.6;
                                    transition: background-color 0.3s, color 0.3s;
                                }
                                img { max-width: 100%; height: auto; }
                            </style>
                        """.trimIndent()

                        // We inject the user's initial preference immediately so it doesn't flash white
                        val initialStyle = """
                            <style>
                                body {
                                    font-size: ${readerSettings.textSize}%;
                                    background-color: ${readerSettings.themeMode.bgColor};
                                    color: ${readerSettings.themeMode.textColor};
                                    font-family: ${readerSettings.fontFamily.cssName};
                                }
                            </style>
                        """

                        // Only reload if the content string effectively changed (avoids loop)
                        // We attach a listener that waits for the NEW content to have height
                        if (view.url == null || view.originalUrl == null) {
                            view.loadDataWithBaseURL(null, "$css$initialStyle${htmlContent!!}", "text/html", "UTF-8", null)
                        }

                        // ROBUST SCROLL RESTORATION
                        // We wait for the layout to actually have height before scrolling
                        val listener = object : ViewTreeObserver.OnGlobalLayoutListener {
                            override fun onGlobalLayout() {
                                // If the webview has rendered content (height > 0)
                                if (view.contentHeight > 0) {
                                    // Restore the position
                                    if (initialScrollY > 0) {
                                        view.scrollTo(0, initialScrollY)
                                    }
                                    // Remove this listener so we don't force-scroll again if the user scrolls manually later
                                    view.viewTreeObserver.removeOnGlobalLayoutListener(this)
                                }
                            }
                        }
                        view.viewTreeObserver.addOnGlobalLayoutListener(listener)
                    }
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            // Table of Contents Sheet
            if (showToc) {
                ModalBottomSheet(onDismissRequest = { showToc = false }) {
                    Column(modifier = Modifier.fillMaxHeight(0.5f)) {
                        Text(
                            text = "Table of Contents",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(16.dp)
                        )
                        HorizontalDivider()
                        LazyColumn {
                            items(toc) { item ->
                                ListItem(
                                    headlineContent = { Text(item.title) },
                                    modifier = Modifier.clickable {
                                        viewModel.jumpToChapter(item.spineIndex)
                                        showToc = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (showSettings) {
                ModalBottomSheet(onDismissRequest = { showSettings = false }) {
                    SettingsSheet(
                        currentSettings = readerSettings,
                        onTextSizeChanged = viewModel::updateTextSize,
                        onThemeChanged = viewModel::updateTheme,
                        onFontChanged = viewModel::updateFont
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsSheet(
    currentSettings: ReaderSettings,
    onTextSizeChanged: (Int) -> Unit,
    onThemeChanged: (ReaderTheme) -> Unit,
    onFontChanged: (ReaderFont) -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Appearance", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))

        // Themes
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ReaderTheme.entries.forEach { theme ->
                FilterChip(
                    selected = currentSettings.themeMode == theme,
                    onClick = { onThemeChanged(theme) },
                    label = { Text(theme.name) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(Modifier.height(16.dp))

        // Text Size
        Text("Size: ${currentSettings.textSize}%")
        Slider(
            value = currentSettings.textSize.toFloat(),
            onValueChange = { onTextSizeChanged(it.toInt()) },
            valueRange = 50f..250f,
            steps = 19 // Steps of 10%
        )

        // Fonts
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ReaderFont.entries.forEach { font ->
                FilterChip(
                    selected = currentSettings.fontFamily == font,
                    onClick = { onFontChanged(font) },
                    label = { Text(font.name.lowercase().capitalize()) }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}