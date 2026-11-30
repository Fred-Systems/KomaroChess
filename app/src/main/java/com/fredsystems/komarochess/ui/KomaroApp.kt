package com.fredsystems.komarochess.ui

import android.app.Application
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fredsystems.komarochess.audio.CommentaryCoordinator
import com.fredsystems.komarochess.audio.MoveSoundPlayer
import com.fredsystems.komarochess.chess.PieceType
import com.fredsystems.komarochess.data.AppSettings
import com.fredsystems.komarochess.data.KomaroDatabase
import com.fredsystems.komarochess.data.LibraryRepository
import com.fredsystems.komarochess.data.SettingsRepository
import com.fredsystems.komarochess.data.ThemeMode
import com.fredsystems.komarochess.engine.StockfishLevel
import com.fredsystems.komarochess.ui.commentators.CommentatorsScreen
import com.fredsystems.komarochess.ui.favorites.FavoritesScreen
import com.fredsystems.komarochess.ui.play.PlayScreen
import com.fredsystems.komarochess.ui.settings.SettingsScreen
import com.fredsystems.komarochess.ui.soundboard.SoundboardScreen
import com.fredsystems.komarochess.ui.theme.KomaroTheme
import com.fredsystems.komarochess.viewmodel.GameViewModel
import java.io.File

private enum class Destination(val label: String) { PLAY("Play"), SOUNDBOARD("Soundboard"), FAVORITES("Favorites"), COMMENTATORS("Voices"), SETTINGS("Settings") }

@Composable
fun KomaroApp() {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val settingsRepo = remember { SettingsRepository(app) }
    val libraryRepo = remember { LibraryRepository(KomaroDatabase.get(app)) }
    val coordinator = remember { CommentaryCoordinator(app, settingsRepo, libraryRepo) }
    val soundPlayer = remember { MoveSoundPlayer(app) }
    val settings by settingsRepo.settings.collectAsState(initial = AppSettings())
    val appScope = rememberCoroutineScope()

    var settingsSnapshot by remember { mutableStateOf(settings) }
    settingsSnapshot = settings
    var showSplash by remember { mutableStateOf(true) }
    var lastCrash by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val report = File(app.filesDir, "crash-report.txt")
        if (report.exists()) lastCrash = runCatching { report.readText().take(3000) }.getOrNull()
    }

    val vm: GameViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
            GameViewModel(
                app, settingsRepo, libraryRepo,
                onMoveEvent = { coordinator.onMove(it) },
                onSound = { event ->
                    if (settingsSnapshot.moveSoundsEnabled) soundPlayer.play(event, settingsSnapshot.moveSoundVolume)
                }
            ) as T
    })

    DisposableEffect(Unit) {
        onDispose { soundPlayer.release(); coordinator.release() }
    }

    val dark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    KomaroTheme(darkTheme = dark) {
        var destination by remember { mutableStateOf(Destination.PLAY) }
        var soundboardFilter by remember { mutableStateOf<String?>(null) }
        var dialog by remember { mutableStateOf<DialogKind?>(null) }
        val crashClipboard = LocalClipboardManager.current

        Scaffold(
            bottomBar = {
                NavigationBar {
                    Destination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = destination == dest,
                            onClick = { destination = dest },
                            icon = {
                                Icon(
                                    when (dest) {
                                        Destination.PLAY -> Icons.Filled.PlayArrow
                                        Destination.SOUNDBOARD -> Icons.Filled.VolumeUp
                                        Destination.FAVORITES -> Icons.Filled.Favorite
                                        Destination.COMMENTATORS -> Icons.Filled.Mic
                                        Destination.SETTINGS -> Icons.Filled.Settings
                                    },
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label, maxLines = 1) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (destination) {
                    Destination.PLAY -> PlayScreen(
                        vm = vm,
                        settings = settings,
                        commentary = coordinator.status.collectAsState().value,
                        onNewGame = { dialog = DialogKind.NEW_GAME },
                        onEnginePicker = { dialog = DialogKind.ENGINE },
                        onLevels = { dialog = DialogKind.LEVELS }
                    )
                    Destination.SOUNDBOARD -> SoundboardScreen(coordinator, libraryRepo, soundboardFilter)
                    Destination.FAVORITES -> FavoritesScreen(coordinator, libraryRepo)
                    Destination.COMMENTATORS -> CommentatorsScreen(
                        coordinator, settingsRepo, settings,
                        onOpenSoundboard = { id -> soundboardFilter = id; destination = Destination.SOUNDBOARD }
                    )
                    Destination.SETTINGS -> SettingsScreen(
                        settingsRepo, settings, libraryRepo, coordinator,
                        onLevels = { dialog = DialogKind.LEVELS }
                    )
                }
            }
        }

        vm.promotionRequest.value?.let { request ->
            AlertDialog(
                onDismissRequest = { vm.cancelPromotion() },
                title = { Text("Promote pawn") },
                text = { Text("Choose the piece your pawn becomes.") },
                confirmButton = {
                    TextButton(onClick = { vm.choosePromotion(PieceType.QUEEN) }) { Text("Queen") }
                },
                dismissButton = {
                    Column {
                        TextButton(onClick = { vm.choosePromotion(PieceType.ROOK) }) { Text("Rook") }
                        TextButton(onClick = { vm.choosePromotion(PieceType.BISHOP) }) { Text("Bishop") }
                        TextButton(onClick = { vm.choosePromotion(PieceType.KNIGHT) }) { Text("Knight") }
                    }
                }
            )
        }

        when (dialog) {
            DialogKind.ENGINE -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("Choose engine") },
                text = {
                    Column {
                        TextButton(onClick = {
                            vm.stopEngine()
                            appScope.launch { settingsRepo.update { it.copy(selectedEngine = "aetheris_classic") } }
                            dialog = null
                        }) { Text("Aetheris Classic (default)") }
                        TextButton(onClick = {
                            vm.stopEngine()
                            appScope.launch { settingsRepo.update { it.copy(selectedEngine = "stockfish") } }
                            dialog = null
                        }) { Text("Stockfish (offline native)") }
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text("Close") } }
            )
            DialogKind.LEVELS -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("Stockfish strength") },
                text = {
                    Column {
                        StockfishLevel.entries.forEach { level ->
                            TextButton(onClick = {
                                appScope.launch { settingsRepo.update { it.copy(stockfishLevel = level.ordinal + 1) } }
                                vm.forceEngineMove()
                                dialog = null
                            }) {
                                Text("${level.label} · ${level.description}")
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text("Close") } }
            )
            DialogKind.NEW_GAME -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("New game") },
                text = {
                    Column {
                        TextButton(onClick = { vm.newGame("white"); dialog = null }) { Text("Play as White") }
                        TextButton(onClick = { vm.newGame("black"); dialog = null }) { Text("Play as Black") }
                        TextButton(onClick = {
                            vm.newGame(if (kotlin.random.Random.nextBoolean()) "white" else "black")
                            dialog = null
                        }) { Text("Random color") }
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text("Cancel") } }
            )
            null -> Unit
        }

        lastCrash?.let { report ->
            AlertDialog(
                onDismissRequest = { lastCrash = null },
                title = { Text("Previous crash report") },
                text = { Text(report, fontSize = 10.sp) },
                confirmButton = {
                    TextButton(onClick = {
                        crashClipboard.setText(AnnotatedString(report))
                    }) { Text("Copy") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        runCatching { File(app.filesDir, "crash-report.txt").delete() }
                        lastCrash = null
                    }) { Text("Dismiss") }
                }
            )
        }

        if (showSplash) SplashScreen(onFinish = { showSplash = false })
    }
}

private enum class DialogKind { ENGINE, LEVELS, NEW_GAME }
