package com.example.galliumlite.ui.library

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.galliumlite.data.local.entities.Book
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel = viewModel(),
    onBookClick: (Book) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val folderTree by viewModel.folderTree.collectAsState() // Use Tree!
    val foldersFlat by viewModel.folders.collectAsState()   // Use Flat for Dialogs!
    val currentTitle by viewModel.currentFolderName.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val selectedIds by viewModel.selectedBookIds.collectAsState()

    // UI State for Drawer and Dialogs
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showAddToFolderDialog by remember { mutableStateOf(false) }

    // Folder Picker Launcher
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let { viewModel.scanFolder(it) }
    }

    // Back Button handles clearing selection first
    BackHandler(enabled = isSelectionMode) {
        viewModel.clearSelection()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(12.dp))
                Text("Library", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
                HorizontalDivider()

                // "All Books" Item
                NavigationDrawerItem(
                    label = { Text("All Books") },
                    icon = { Icon(Icons.AutoMirrored.Filled.LibraryBooks, null) },
                    selected = currentTitle == "All Books",
                    onClick = {
                        viewModel.selectFolder(null)
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Folders", modifier = Modifier.padding(start = 16.dp, bottom = 8.dp), style = MaterialTheme.typography.labelSmall)

                // Recursive Folder Tree
                LazyColumn {
                    items(folderTree) { node ->
                        FolderTreeItem(
                            node = node,
                            currentTitle = currentTitle,
                            onFolderClick = { id ->
                                viewModel.selectFolder(id)
                                scope.launch { drawerState.close() }
                            }
                        )
                    }
                    // "Create New Folder" Button in Drawer
                    item {
                        NavigationDrawerItem(
                            label = { Text("Create New Folder...") },
                            icon = { Icon(Icons.Default.CreateNewFolder, null) },
                            selected = false,
                            onClick = {
                                showCreateFolderDialog = true
                                // Don't close drawer yet, or do, depending on preference
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }
                }
            }
        }
    ) {
        // Main Screen Content
        Scaffold(
            topBar = {
                if (isSelectionMode) {
                    // Contextual Action Bar
                    TopAppBar(
                        title = { Text("${selectedIds.size} Selected") },
                        navigationIcon = {
                            IconButton(onClick = { viewModel.clearSelection() }) {
                                Icon(Icons.Default.Close, "Clear Selection")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        actions = {
                            // The "Plus" Icon to Add to Folder
                            IconButton(onClick = { showAddToFolderDialog = true }) {
                                Icon(Icons.Default.Add, "Add to Folder")
                            }
                        }
                    )
                } else {
                    // Standard Top Bar
                    TopAppBar(
                        title = { Text(currentTitle) },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, "Menu")
                            }
                        },
                        actions = {
                            IconButton(onClick = { launcher.launch(null) }) {
                                Icon(Icons.Default.Add, "Scan Folder")
                            }
                        }
                    )
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Dialogs
                if (showCreateFolderDialog) {
                    CreateFolderDialog(
                        onDismiss = { showCreateFolderDialog = false },
                        onConfirm = { name ->
                            viewModel.createFolder(name)
                            showCreateFolderDialog = false
                        }
                    )
                }
                if (showAddToFolderDialog) {
                    AddToFolderDialog(
                        folders = foldersFlat,
                        onDismiss = { showAddToFolderDialog = false },
                        onFolderSelected = { folder ->
                            viewModel.addSelectedBooksToFolder(folder.id)
                            showAddToFolderDialog = false
                        }
                    )
                }

                // Grid Content
                when (val state = uiState) {
                    is LibraryUiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    is LibraryUiState.Empty -> EmptyLibraryView(onAddClick = { launcher.launch(null) })
                    is LibraryUiState.Success -> {
                        BookGrid(
                            books = state.books,
                            selectedIds = selectedIds,
                            inSelectionMode = isSelectionMode,
                            onBookClick = { book ->
                                if (isSelectionMode) viewModel.toggleSelection(book.id)
                                else onBookClick(book)
                            },
                            onBookLongClick = { book ->
                                viewModel.toggleSelection(book.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

// Recursive Component for Tree
@Composable
fun FolderTreeItem(
    node: FolderNode,
    currentTitle: String,
    onFolderClick: (Long) -> Unit,
    level: Int = 0
) {
    var expanded by remember { mutableStateOf(false) }
    val hasChildren = node.children.isNotEmpty()
    val paddingStart = 12.dp + (16.dp * level)

    Column {
        NavigationDrawerItem(
            label = { Text(node.folder.name) },
            icon = {
                // Show chevron if children exist, otherwise standard folder icon
                if (hasChildren) {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            if (expanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Expand"
                        )
                    }
                } else {
                    Icon(Icons.Default.Folder, null)
                }
            },
            selected = currentTitle == node.folder.name,
            onClick = { onFolderClick(node.folder.id) },
            modifier = Modifier.padding(start = paddingStart, end = 12.dp, top = 4.dp, bottom = 4.dp)
        )

        // Recursive call for children
        AnimatedVisibility(visible = expanded) {
            Column {
                node.children.forEach { childNode ->
                    FolderTreeItem(
                        node = childNode,
                        currentTitle = currentTitle,
                        onFolderClick = onFolderClick,
                        level = level + 1
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyLibraryView(onAddClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Book,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text("No books found yet", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = onAddClick) {
            Text("Select Folder to Scan")
        }
    }
}

@Composable
fun BookGrid(
    books: List<Book>,
    selectedIds: Set<Long>,
    inSelectionMode: Boolean,
    onBookClick: (Book) -> Unit,
    onBookLongClick: (Book) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 120.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(books, key = { it.id }) { book ->
            val isSelected = selectedIds.contains(book.id)
            BookCard(
                book = book,
                isSelected = isSelected,
                onClick = { onBookClick(book) },
                onLongClick = { onBookLongClick(book) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookCard(
    book: Book,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    val borderWidth = if (isSelected) 3.dp else 0.dp

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.65f)
                    .padding(4.dp)
            ) {
                if (book.coverUri != null) {
                    AsyncImage(
                        model = book.coverUri,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = book.title.take(1).uppercase(),
                            style = MaterialTheme.typography.displayMedium
                        )
                    }
                }

                // Selection Checkmark Overlay
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(8.dp)) {
                Text(book.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(book.author ?: "Unknown", style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
    }
}