package com.example.galliumlite.domain.util

import android.content.Context
import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object CoverUtils {

    /**
     * Saves a bitmap to the app's internal cache directory and returns the absolute path.
     */
    fun saveCover(context: Context, bitmap: Bitmap): String? {
        return try {
            val coversDir = File(context.filesDir, "covers")
            if (!coversDir.exists()) coversDir.mkdirs()

            val fileName = "cover_${UUID.randomUUID()}.jpg"
            val file = File(coversDir, fileName)

            FileOutputStream(file).use { out ->
                // Compress nicely to save space
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Saves raw bytes (from EPUB) to disk.
     */
    fun saveCoverBytes(context: Context, bytes: ByteArray): String? {
        return try {
            val coversDir = File(context.filesDir, "covers")
            if (!coversDir.exists()) coversDir.mkdirs()

            val fileName = "cover_${UUID.randomUUID()}.jpg"
            val file = File(coversDir, fileName)

            FileOutputStream(file).use { out ->
                out.write(bytes)
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}