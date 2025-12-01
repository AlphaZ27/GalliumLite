package com.example.galliumlite.domain.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.galliumlite.data.local.entities.Book
import nl.siegmann.epublib.epub.EpubReader
import java.io.File
import java.io.FileOutputStream

object MetadataParser {

    data class ParsedInfo(
        val title: String,
        val author: String?,
        val coverPath: String?
    )

    fun parseBook(context: Context, uri: Uri, mimeType: String): Book {
        // 1. Basic fallback info (filename)
        var displayName = "Unknown Title"
        var fileSize = 0L

        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
                if (sizeIdx >= 0) fileSize = cursor.getLong(sizeIdx)
            }
        }

        // 2. Attempt Deep Parsing
        val parsedInfo = try {
            when {
                mimeType.contains("epub") -> parseEpub(context, uri)
                mimeType.contains("pdf") -> parsePdf(context, uri)
                else -> null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }

        // 3. Merge results
        // Use parsed title if available, otherwise cleanup filename
        val finalTitle = parsedInfo?.title?.ifBlank { null }
            ?: displayName.substringBeforeLast(".").replace("_", " ")

        val finalAuthor = parsedInfo?.author?.ifBlank { null } ?: "Unknown Author"

        return Book(
            title = finalTitle,
            author = finalAuthor,
            description = null,
            coverUri = parsedInfo?.coverPath,
            fileUri = uri.toString(),
            mimeType = mimeType,
            addedAt = System.currentTimeMillis(),
            fileSize = fileSize
        )
    }

    private fun parseEpub(context: Context, uri: Uri): ParsedInfo {
        val inputStream = context.contentResolver.openInputStream(uri)
        val book = EpubReader().readEpub(inputStream)

        val title = book.metadata.titles.firstOrNull() ?: ""
        val author = book.metadata.authors.firstOrNull()?.let { "${it.firstname} ${it.lastname}" } ?: ""

        // Extract Cover
        var coverPath: String? = null
        val coverResource = book.coverImage
        if (coverResource != null) {
            coverPath = CoverUtils.saveCoverBytes(context, coverResource.data)
        }

        inputStream?.close()
        return ParsedInfo(title, author, coverPath)
    }

    private fun parsePdf(context: Context, uri: Uri): ParsedInfo {
        // For PDF, we just use filename as title usually, but we CAN generate a cover
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return ParsedInfo("", null, null)

        var coverPath: String? = null
        try {
            val renderer = PdfRenderer(pfd)
            if (renderer.pageCount > 0) {
                val page = renderer.openPage(0)

                // Render at a decent thumbnail resolution (e.g. width 300px)
                val width = 300
                val height = (width * page.height) / page.width
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                coverPath = CoverUtils.saveCover(context, bitmap)

                page.close()
            }
            renderer.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        pfd.close()
        return ParsedInfo("", null, coverPath)
    }

    fun getMimeType(fileName: String): String {
        return when {
            fileName.endsWith(".epub", true) -> "application/epub+zip"
            fileName.endsWith(".pdf", true) -> "application/pdf"
            fileName.endsWith(".mobi", true) -> "application/x-mobipocket-ebook"
            fileName.endsWith(".azw3", true) -> "application/vnd.amazon.ebook"
            else -> "application/octet-stream"
        }
    }
}