package com.example.galliumlite.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "reader_settings")

class ReaderPreferences(private val context: Context) {

    companion object {
        val KEY_TEXT_SIZE = intPreferencesKey("text_size") // Percentage (e.g. 100, 120)
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode") // "LIGHT", "DARK", "SEPIA"
        val KEY_FONT_FAMILY = stringPreferencesKey("font_family") // "SERIF", "SANS"
    }

    // Default values
    val readerSettings: Flow<ReaderSettings> = context.dataStore.data
        .map { preferences ->
            ReaderSettings(
                textSize = preferences[KEY_TEXT_SIZE] ?: 100,
                themeMode = ReaderTheme.valueOf(preferences[KEY_THEME_MODE] ?: "LIGHT"),
                fontFamily = ReaderFont.valueOf(preferences[KEY_FONT_FAMILY] ?: "SERIF")
            )
        }

    suspend fun updateTextSize(percentage: Int) {
        context.dataStore.edit { it[KEY_TEXT_SIZE] = percentage }
    }

    suspend fun updateTheme(theme: ReaderTheme) {
        context.dataStore.edit { it[KEY_THEME_MODE] = theme.name }
    }

    suspend fun updateFont(font: ReaderFont) {
        context.dataStore.edit { it[KEY_FONT_FAMILY] = font.name }
    }
}

data class ReaderSettings(
    val textSize: Int,
    val themeMode: ReaderTheme,
    val fontFamily: ReaderFont
)

enum class ReaderTheme(val bgColor: String, val textColor: String) {
    LIGHT("#FFFFFF", "#000000"),
    DARK("#121212", "#E0E0E0"),
    SEPIA("#F4ECD8", "#5B4636")
}

enum class ReaderFont(val cssName: String) {
    SERIF("serif"),
    SANS("sans-serif"),
    MONOSPACE("monospace")
}