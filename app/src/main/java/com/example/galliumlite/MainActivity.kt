package com.example.galliumlite

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.galliumlite.ui.library.LibraryScreen
import com.example.galliumlite.ui.reader.EpubReaderScreen
import com.example.galliumlite.ui.reader.PdfReaderScreen
import com.example.galliumlite.ui.theme.GalliumLiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GalliumLiteTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current

    NavHost(navController = navController, startDestination = "library") {

        //  Library Screen
        composable("library") {
            LibraryScreen(
                onBookClick = { book ->
                    // Helper to encode the URI so it passes safely through the Navigation URL
                    val encodedUri = Uri.encode(book.fileUri)

                    if (book.mimeType.contains("pdf")) {
                        navController.navigate("pdf_reader/$encodedUri/${book.id}")
                    }
                    // FIX: Ensure this condition exists and is correct
                    else if (book.mimeType.contains("epub") || book.mimeType.contains("application/epub")) {
                        navController.navigate("epub_reader/$encodedUri/${book.id}")
                    }
                    else {
                        Toast.makeText(context, "Unsupported format: ${book.mimeType}", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        //  PDF Reader Screen
        composable(
            route = "pdf_reader/{bookUri}/{bookId}",
            arguments = listOf(navArgument("bookUri") { type = NavType.StringType },
                navArgument("bookId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val bookUri = backStackEntry.arguments?.getString("bookUri") ?: ""
            val bookId = backStackEntry.arguments?.getLong("bookId") ?: 0L

            PdfReaderScreen(
                bookUri = bookUri,
                bookId = bookId,
                onBackClick = { navController.popBackStack() }
            )
        }

        //  EPUB Reader Route
        composable(
            route = "epub_reader/{bookUri}/{bookId}",
            arguments = listOf(
                navArgument("bookUri") { type = NavType.StringType },
                navArgument("bookId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val bookUri = backStackEntry.arguments?.getString("bookUri") ?: ""
            val bookId = backStackEntry.arguments?.getLong("bookId") ?: 0L

            EpubReaderScreen(
                bookUri = bookUri,
                bookId = bookId,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    GalliumLiteTheme {

    }
}