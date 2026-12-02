package com.fredsystems.komarochess.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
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
enum class AudioMode { BOTH, MOVES_ONLY, COMMENTARY_ONLY, SILENT }
enum class CommentaryQueueMode { WAIT, CATCHUP, LATEST, INTERRUPT }

data class AppSettings(
    val pieceSet: String = "cburnett",
    val boardTheme: String = "green",
    val uiScale: Float = 1.0f,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val themePalette: String = "violet",
    val selectedEngine: String = "aetheris_classic",
    val stockfishLevel: Int = 4,
    val personalityId: String = "default",
    val openingBookEnabled: Boolean = true,
    val bookVariety: Boolean = true,
    val bookRandomness: Float = 0.5f,
    val commentaryMode: CommentaryMode = CommentaryMode.SINGLE,
    val selectedCommentator: String = "dmitri",
    val enabledCommentators: Set<String> = setOf("dmitri", "maurice", "yasser", "zugaddict"),
    val commentaryEnabled: Boolean = true,
    val commentaryVolume: Float = 0.85f,
    val commentaryQueueMode: CommentaryQueueMode = CommentaryQueueMode.WAIT,
    val audioMode: AudioMode = AudioMode.COMMENTARY_ONLY,
    val soundPack: String = "classic",
    val moveSoundsEnabled: Boolean = true,
    val moveSoundVolume: Float = 0.7f,
    val playerColor: String = "white",
    val flipped: Boolean = false,
    val showCoordinates: Boolean = true,
    val clockEnabled: Boolean = false,
    val clockPreset: String = "5+0",
    val clockInitialMinutes: Int = 5,
    val clockIncrementSeconds: Int = 0,
    val clockDelaySeconds: Int = 0,
    val clockTimePerMoveSeconds: Int = 0
)

private object Keys {
    val PIECE_SET = stringPreferencesKey("piece_set")
    val BOARD_THEME = stringPreferencesKey("board_theme")
    val UI_SCALE = floatPreferencesKey("ui_scale")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val THEME_PALETTE = stringPreferencesKey("theme_palette")
    val ENGINE = stringPreferencesKey("engine")
    val SF_LEVEL = intPreferencesKey("sf_level")
    val PERSONALITY = stringPreferencesKey("personality")
    val BOOK = booleanPreferencesKey("book")
    val BOOK_VARIETY = booleanPreferencesKey("book_variety")
    val BOOK_RANDOMNESS = floatPreferencesKey("book_randomness")
    val COMMENTARY_MODE = stringPreferencesKey("commentary_mode")
    val COMMENTATOR = stringPreferencesKey("commentator")
    val ENABLED_COMMENTATORS = stringSetPreferencesKey("enabled_commentators")
    val COMMENTARY = booleanPreferencesKey("commentary")
    val COMMENTARY_VOLUME = floatPreferencesKey("commentary_volume")
    val QUEUE_MODE = stringPreferencesKey("queue_mode")
    val AUDIO_MODE = stringPreferencesKey("audio_mode")
    val SOUND_PACK = stringPreferencesKey("sound_pack")
    val MOVE_SOUNDS = booleanPreferencesKey("move_sounds")
    val MOVE_VOLUME = floatPreferencesKey("move_volume")
    val PLAYER_COLOR = stringPreferencesKey("player_color")
    val FLIPPED = booleanPreferencesKey("flipped")
    val COORDINATES = booleanPreferencesKey("coordinates")
    val CLOCK_ENABLED = booleanPreferencesKey("clock_enabled")
    val CLOCK_PRESET = stringPreferencesKey("clock_preset")
    val CLOCK_MINUTES = intPreferencesKey("clock_minutes")
    val CLOCK_INCREMENT = intPreferencesKey("clock_increment")
    val CLOCK_DELAY = intPreferencesKey("clock_delay")
    val CLOCK_PER_MOVE = intPreferencesKey("clock_per_move")
}

private fun read(p: Preferences) = AppSettings(
    pieceSet = p[Keys.PIECE_SET] ?: "cburnett",
    boardTheme = p[Keys.BOARD_THEME] ?: "green",
    uiScale = (p[Keys.UI_SCALE] ?: 1f).coerceIn(0.75f, 1.5f),
    themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "DARK") }.getOrDefault(ThemeMode.DARK),
    themePalette = p[Keys.THEME_PALETTE] ?: "violet",
    selectedEngine = p[Keys.ENGINE] ?: "aetheris_classic",
    stockfishLevel = (p[Keys.SF_LEVEL] ?: 4).coerceIn(1, 12),
    personalityId = p[Keys.PERSONALITY] ?: "default",
    openingBookEnabled = p[Keys.BOOK] ?: true,
    bookVariety = p[Keys.BOOK_VARIETY] ?: true,
    bookRandomness = (p[Keys.BOOK_RANDOMNESS] ?: 0.5f).coerceIn(0f, 1f),
    commentaryMode = runCatching { CommentaryMode.valueOf(p[Keys.COMMENTARY_MODE] ?: "SINGLE") }
        .getOrDefault(CommentaryMode.SINGLE),
    selectedCommentator = p[Keys.COMMENTATOR] ?: "dmitri",
    enabledCommentators = p[Keys.ENABLED_COMMENTATORS] ?: setOf("dmitri", "maurice", "yasser", "zugaddict"),
    commentaryEnabled = p[Keys.COMMENTARY] ?: true,
    commentaryVolume = (p[Keys.COMMENTARY_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
    commentaryQueueMode = runCatching { CommentaryQueueMode.valueOf(p[Keys.QUEUE_MODE] ?: "WAIT") }
        .getOrDefault(CommentaryQueueMode.WAIT),
    audioMode = runCatching { AudioMode.valueOf(p[Keys.AUDIO_MODE] ?: "COMMENTARY_ONLY") }.getOrDefault(AudioMode.COMMENTARY_ONLY),
    soundPack = p[Keys.SOUND_PACK] ?: "classic",
    moveSoundsEnabled = p[Keys.MOVE_SOUNDS] ?: true,
    moveSoundVolume = (p[Keys.MOVE_VOLUME] ?: 0.7f).coerceIn(0f, 1f),
    playerColor = p[Keys.PLAYER_COLOR] ?: "white",
    flipped = p[Keys.FLIPPED] ?: false,
    showCoordinates = p[Keys.COORDINATES] ?: true,
    clockEnabled = p[Keys.CLOCK_ENABLED] ?: false,
    clockPreset = p[Keys.CLOCK_PRESET] ?: "5+0",
    clockInitialMinutes = p[Keys.CLOCK_MINUTES] ?: 5,
    clockIncrementSeconds = p[Keys.CLOCK_INCREMENT] ?: 0,
    clockDelaySeconds = p[Keys.CLOCK_DELAY] ?: 0,
    clockTimePerMoveSeconds = p[Keys.CLOCK_PER_MOVE] ?: 0
)

private fun save(p: MutablePreferences, s: AppSettings) {
    p[Keys.PIECE_SET] = s.pieceSet
    p[Keys.BOARD_THEME] = s.boardTheme
    p[Keys.UI_SCALE] = s.uiScale
    p[Keys.THEME_MODE] = s.themeMode.name
    p[Keys.THEME_PALETTE] = s.themePalette
    p[Keys.ENGINE] = s.selectedEngine
    p[Keys.SF_LEVEL] = s.stockfishLevel
    p[Keys.PERSONALITY] = s.personalityId
    p[Keys.BOOK] = s.openingBookEnabled
    p[Keys.BOOK_VARIETY] = s.bookVariety
    p[Keys.BOOK_RANDOMNESS] = s.bookRandomness
    p[Keys.COMMENTARY_MODE] = s.commentaryMode.name
    p[Keys.COMMENTATOR] = s.selectedCommentator
    p[Keys.ENABLED_COMMENTATORS] = s.enabledCommentators
    p[Keys.COMMENTARY] = s.commentaryEnabled
    p[Keys.COMMENTARY_VOLUME] = s.commentaryVolume
    p[Keys.QUEUE_MODE] = s.commentaryQueueMode.name
    p[Keys.AUDIO_MODE] = s.audioMode.name
    p[Keys.SOUND_PACK] = s.soundPack
    p[Keys.MOVE_SOUNDS] = s.moveSoundsEnabled
    p[Keys.MOVE_VOLUME] = s.moveSoundVolume
    p[Keys.PLAYER_COLOR] = s.playerColor
    p[Keys.FLIPPED] = s.flipped
    p[Keys.COORDINATES] = s.showCoordinates
    p[Keys.CLOCK_ENABLED] = s.clockEnabled
    p[Keys.CLOCK_PRESET] = s.clockPreset
    p[Keys.CLOCK_MINUTES] = s.clockInitialMinutes
    p[Keys.CLOCK_INCREMENT] = s.clockIncrementSeconds
    p[Keys.CLOCK_DELAY] = s.clockDelaySeconds
    p[Keys.CLOCK_PER_MOVE] = s.clockTimePerMoveSeconds
}

class SettingsRepository(private val context: Context) {
    val settings: Flow<AppSettings> = context.settingsStore.data.map { read(it) }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsStore.edit { save(it, transform(read(it))) }
    }
}
