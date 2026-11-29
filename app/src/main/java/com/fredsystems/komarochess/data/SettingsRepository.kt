package com.fredsystems.komarochess.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "komaro_settings")

enum class CommentaryMode { SINGLE, RANDOM, ROTATION, SILENT }
enum class ThemeMode { SYSTEM, DARK, LIGHT }

data class AppSettings(
    val pieceSet: String = "cburnett",
    val boardTheme: String = "brown",
    val uiScale: Float = 1.0f,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val selectedEngine: String = "aetheris_classic",
    val stockfishLevel: Int = 4,
    val openingBookEnabled: Boolean = true,
    val bookVariety: Boolean = true,
    val commentaryMode: CommentaryMode = CommentaryMode.SINGLE,
    val selectedCommentator: String = "dmitri",
    val enabledCommentators: Set<String> = setOf("dmitri", "maurice", "yasser", "zugaddict"),
    val commentaryEnabled: Boolean = true,
    val commentaryVolume: Float = 0.85f,
    val moveSoundsEnabled: Boolean = true,
    val moveSoundVolume: Float = 0.7f,
    val playerColor: String = "white",
    val flipped: Boolean = false,
    val showCoordinates: Boolean = true
)

private object Keys {
    val PIECE_SET = stringPreferencesKey("piece_set")
    val BOARD_THEME = stringPreferencesKey("board_theme")
    val UI_SCALE = floatPreferencesKey("ui_scale")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ENGINE = stringPreferencesKey("engine")
    val SF_LEVEL = intPreferencesKey("sf_level")
    val BOOK = booleanPreferencesKey("book")
    val BOOK_VARIETY = booleanPreferencesKey("book_variety")
    val COMMENTARY_MODE = stringPreferencesKey("commentary_mode")
    val COMMENTATOR = stringPreferencesKey("commentator")
    val ENABLED_COMMENTATORS = stringSetPreferencesKey("enabled_commentators")
    val COMMENTARY = booleanPreferencesKey("commentary")
    val COMMENTARY_VOLUME = floatPreferencesKey("commentary_volume")
    val MOVE_SOUNDS = booleanPreferencesKey("move_sounds")
    val MOVE_VOLUME = floatPreferencesKey("move_volume")
    val PLAYER_COLOR = stringPreferencesKey("player_color")
    val FLIPPED = booleanPreferencesKey("flipped")
    val COORDINATES = booleanPreferencesKey("coordinates")
}

class SettingsRepository(private val context: Context) {
    val settings: Flow<AppSettings> = context.settingsStore.data.map { p ->
        AppSettings(
            pieceSet = p[Keys.PIECE_SET] ?: "cburnett",
            boardTheme = p[Keys.BOARD_THEME] ?: "brown",
            uiScale = (p[Keys.UI_SCALE] ?: 1f).coerceIn(0.85f, 1.25f),
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "DARK") }.getOrDefault(ThemeMode.DARK),
            selectedEngine = p[Keys.ENGINE] ?: "aetheris_classic",
            stockfishLevel = (p[Keys.SF_LEVEL] ?: 4).coerceIn(1, 8),
            openingBookEnabled = p[Keys.BOOK] ?: true,
            bookVariety = p[Keys.BOOK_VARIETY] ?: true,
            commentaryMode = runCatching { CommentaryMode.valueOf(p[Keys.COMMENTARY_MODE] ?: "SINGLE") }
                .getOrDefault(CommentaryMode.SINGLE),
            selectedCommentator = p[Keys.COMMENTATOR] ?: "dmitri",
            enabledCommentators = p[Keys.ENABLED_COMMENTATORS] ?: setOf("dmitri", "maurice", "yasser", "zugaddict"),
            commentaryEnabled = p[Keys.COMMENTARY] ?: true,
            commentaryVolume = (p[Keys.COMMENTARY_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            moveSoundsEnabled = p[Keys.MOVE_SOUNDS] ?: true,
            moveSoundVolume = (p[Keys.MOVE_VOLUME] ?: 0.7f).coerceIn(0f, 1f),
            playerColor = p[Keys.PLAYER_COLOR] ?: "white",
            flipped = p[Keys.FLIPPED] ?: false,
            showCoordinates = p[Keys.COORDINATES] ?: true
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsStore.edit { p ->
            val current = AppSettings(
                pieceSet = p[Keys.PIECE_SET] ?: "cburnett",
                boardTheme = p[Keys.BOARD_THEME] ?: "brown",
                uiScale = p[Keys.UI_SCALE] ?: 1f,
                themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "DARK") }.getOrDefault(ThemeMode.DARK),
                selectedEngine = p[Keys.ENGINE] ?: "aetheris_classic",
                stockfishLevel = p[Keys.SF_LEVEL] ?: 4,
                openingBookEnabled = p[Keys.BOOK] ?: true,
                bookVariety = p[Keys.BOOK_VARIETY] ?: true,
                commentaryMode = runCatching { CommentaryMode.valueOf(p[Keys.COMMENTARY_MODE] ?: "SINGLE") }
                    .getOrDefault(CommentaryMode.SINGLE),
                selectedCommentator = p[Keys.COMMENTATOR] ?: "dmitri",
                enabledCommentators = p[Keys.ENABLED_COMMENTATORS] ?: setOf("dmitri", "maurice", "yasser", "zugaddict"),
                commentaryEnabled = p[Keys.COMMENTARY] ?: true,
                commentaryVolume = p[Keys.COMMENTARY_VOLUME] ?: 0.85f,
                moveSoundsEnabled = p[Keys.MOVE_SOUNDS] ?: true,
                moveSoundVolume = p[Keys.MOVE_VOLUME] ?: 0.7f,
                playerColor = p[Keys.PLAYER_COLOR] ?: "white",
                flipped = p[Keys.FLIPPED] ?: false,
                showCoordinates = p[Keys.COORDINATES] ?: true
            )
            val next = transform(current)
            p[Keys.PIECE_SET] = next.pieceSet
            p[Keys.BOARD_THEME] = next.boardTheme
            p[Keys.UI_SCALE] = next.uiScale
            p[Keys.THEME_MODE] = next.themeMode.name
            p[Keys.ENGINE] = next.selectedEngine
            p[Keys.SF_LEVEL] = next.stockfishLevel
            p[Keys.BOOK] = next.openingBookEnabled
            p[Keys.BOOK_VARIETY] = next.bookVariety
            p[Keys.COMMENTARY_MODE] = next.commentaryMode.name
            p[Keys.COMMENTATOR] = next.selectedCommentator
            p[Keys.ENABLED_COMMENTATORS] = next.enabledCommentators
            p[Keys.COMMENTARY] = next.commentaryEnabled
            p[Keys.COMMENTARY_VOLUME] = next.commentaryVolume
            p[Keys.MOVE_SOUNDS] = next.moveSoundsEnabled
            p[Keys.MOVE_VOLUME] = next.moveSoundVolume
            p[Keys.PLAYER_COLOR] = next.playerColor
            p[Keys.FLIPPED] = next.flipped
            p[Keys.COORDINATES] = next.showCoordinates
        }
    }
}
