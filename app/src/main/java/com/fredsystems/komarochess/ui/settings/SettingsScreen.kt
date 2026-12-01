package com.fredsystems.komarochess.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.audio.CommentaryCoordinator
import com.fredsystems.komarochess.audio.SoundPacks
import com.fredsystems.komarochess.audio.SoundPackRepository
import com.fredsystems.komarochess.chess.BoardThemes
import com.fredsystems.komarochess.chess.PieceSets
import com.fredsystems.komarochess.data.AppSettings
import com.fredsystems.komarochess.data.AudioMode
import com.fredsystems.komarochess.data.CommentaryQueueMode
import com.fredsystems.komarochess.data.LibraryRepository
import com.fredsystems.komarochess.data.SettingsRepository
import com.fredsystems.komarochess.data.ThemeMode
import com.fredsystems.komarochess.engine.StockfishLevel
import com.fredsystems.komarochess.engine.Personalities
import com.fredsystems.komarochess.updater.ReleaseInfo
import com.fredsystems.komarochess.updater.UpdateChecker
import com.fredsystems.komarochess.updater.UpdateInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SettingsScreen(
    settingsRepo: SettingsRepository,
    settings: AppSettings,
    libraryRepo: LibraryRepository,
    coordinator: CommentaryCoordinator,
    onLevels: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val games by libraryRepo.games.collectAsState(initial = emptyList())
    val libs by coordinator.libraries.collectAsState()
    val scroll = rememberScrollState()
    var boardMenu by remember { mutableStateOf(false) }
    var pieceMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var checking by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf("") }
    var availableUpdate by remember { mutableStateOf<ReleaseInfo?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0f) }
    var showPersonas by remember { mutableStateOf(false) }
    var soundImportStatus by remember { mutableStateOf("") }
    val soundPackRepo = remember { SoundPackRepository(context) }
    val soundFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) soundImportStatus = "Imported ${soundPackRepo.importFolder(uri)} sound files"
    }

    fun checkForUpdate() {
        checking = true
        updateStatus = "Checking GitHub for a newer release…"
        availableUpdate = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { UpdateChecker.fetchLatest() }
            }
            checking = false
            result.onSuccess { release ->
                if (UpdateChecker.isNewer(com.fredsystems.komarochess.BuildConfig.VERSION_NAME, release.version) &&
                    release.apkUrl != null
                ) {
                    availableUpdate = release
                    updateStatus = "Update available: ${release.version}"
                } else {
                    updateStatus = "You are up to date (${com.fredsystems.komarochess.BuildConfig.VERSION_NAME})."
                }
            }.onFailure { error ->
                updateStatus = "Could not check for updates: ${error.message ?: "no network"}"
            }
        }
    }

    fun downloadAndInstall(release: ReleaseInfo) {
        val url = release.apkUrl ?: return
        availableUpdate = null
        downloading = true
        downloadProgress = 0f
        updateStatus = "Downloading ${release.version}…"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val target = File(context.filesDir, "updates/KomaroChess-${release.version}.apk")
                    UpdateInstaller.download(url, target) { progress ->
                        scope.launch(Dispatchers.Main) { downloadProgress = progress }
                    }
                    target
                }
            }
            downloading = false
            result.onSuccess { apk ->
                updateStatus = "Installer opening…"
                runCatching { context.startActivity(UpdateInstaller.installIntent(context, apk)) }
                    .onFailure { updateStatus = "Could not open installer: ${it.message}" }
            }.onFailure { error ->
                updateStatus = "Download failed: ${error.message ?: "unknown error"}"
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Section("Appearance") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeMode.entries.forEach { m ->
                    FilterChip(
                        selected = settings.themeMode == m,
                        onClick = { scope.launch { settingsRepo.update { it.copy(themeMode = m) } } },
                        label = { Text(m.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                    )
                }
            }
            Text("Board theme", fontSize = 12.sp)
            OutlinedButton(onClick = { boardMenu = true }, modifier = Modifier.fillMaxWidth()) {
                Text(BoardThemes.byId(settings.boardTheme).label)
            }
            DropdownMenu(expanded = boardMenu, onDismissRequest = { boardMenu = false }) {
                BoardThemes.all.forEach { t ->
                    DropdownMenuItem(text = { Text(t.label) }, onClick = {
                        scope.launch { settingsRepo.update { it.copy(boardTheme = t.id) } }
                        boardMenu = false
                    })
                }
            }
            Text("Piece set", fontSize = 12.sp)
            OutlinedButton(onClick = { pieceMenu = true }, modifier = Modifier.fillMaxWidth()) {
                Text(PieceSets.byId(settings.pieceSet).label)
            }
            DropdownMenu(expanded = pieceMenu, onDismissRequest = { pieceMenu = false }) {
                PieceSets.all.forEach { s ->
                    DropdownMenuItem(text = { Text(s.label) }, onClick = {
                        scope.launch { settingsRepo.update { it.copy(pieceSet = s.id) } }
                        pieceMenu = false
                    })
                }
            }
            SwitchRow("Show coordinates", settings.showCoordinates) {
                scope.launch { settingsRepo.update { s -> s.copy(showCoordinates = it) } }
            }
        }

        Section("Engine") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = settings.selectedEngine == "aetheris_classic",
                    onClick = { scope.launch { settingsRepo.update { it.copy(selectedEngine = "aetheris_classic") } } },
                    label = { Text("Aetheris Classic", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = settings.selectedEngine == "stockfish",
                    onClick = { scope.launch { settingsRepo.update { it.copy(selectedEngine = "stockfish") } } },
                    label = { Text("Stockfish", fontSize = 11.sp) }
                )
            }
            OutlinedButton(onClick = onLevels, modifier = Modifier.fillMaxWidth()) {
                Text("Stockfish level: ${StockfishLevel.of(settings.stockfishLevel).label}")
            }
            Text(
                "The level applies only to Stockfish. Aetheris Classic always uses its own classical search profile.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = { showPersonas = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Personality: ${Personalities.byId(settings.personalityId).name}")
            }
            Text(
                "Personalities set the engine's style and strength; they affect both engines.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Section("Opening book") {
            SwitchRow("Use opening book", settings.openingBookEnabled) {
                scope.launch { settingsRepo.update { s -> s.copy(openingBookEnabled = it) } }
            }
            SwitchRow("Variety between games", settings.bookVariety) {
                scope.launch { settingsRepo.update { s -> s.copy(bookVariety = it) } }
            }
            Text(
                "CC0 Lichess opening names by ECO code, indexed into an offline move tree.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Section("Audio & commentary") {
            Text("Audio mode", fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AudioMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.audioMode == mode,
                        onClick = { scope.launch { settingsRepo.update { it.copy(audioMode = mode) } } },
                        label = { Text(mode.name.replace('_', ' ').lowercase().replaceFirstChar { c -> c.uppercase() }, fontSize = 10.sp) }
                    )
                }
            }
            SwitchRow("Voice commentary", settings.commentaryEnabled) {
                scope.launch { settingsRepo.update { s -> s.copy(commentaryEnabled = it) } }
            }
            LabeledSlider("Commentary volume", settings.commentaryVolume) {
                scope.launch { settingsRepo.update { s -> s.copy(commentaryVolume = it) } }
            }
            Text("When a move happens while commenting", fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CommentaryQueueMode.entries.forEach { mode ->
                    val label = when (mode) {
                        CommentaryQueueMode.WAIT -> "Wait"
                        CommentaryQueueMode.CATCHUP -> "Catch up"
                        CommentaryQueueMode.LATEST -> "Current move"
                    }
                    FilterChip(
                        selected = settings.commentaryQueueMode == mode,
                        onClick = { scope.launch { settingsRepo.update { it.copy(commentaryQueueMode = mode) } } },
                        label = { Text(label, fontSize = 10.sp) }
                    )
                }
            }
            Text(
                "Wait: finish each comment before the next. Catch up: queue every move. Current move: skip old comments and speak about the latest move.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SwitchRow("Move sounds", settings.moveSoundsEnabled) {
                scope.launch { settingsRepo.update { s -> s.copy(moveSoundsEnabled = it) } }
            }
            LabeledSlider("Move sound volume", settings.moveSoundVolume) {
                scope.launch { settingsRepo.update { s -> s.copy(moveSoundVolume = it) } }
            }
            Text("Move sound set: ${SoundPacks.label(settings.soundPack)}", fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SoundPacks.all.forEach { pack ->
                    FilterChip(
                        selected = settings.soundPack == pack.id,
                        onClick = { scope.launch { settingsRepo.update { it.copy(soundPack = pack.id) } } },
                        label = { Text(pack.label, fontSize = 10.sp) }
                    )
                }
            }
            OutlinedButton(onClick = { soundFolderLauncher.launch(null) }) {
                Text("Import Lichess sounds (legally obtained)", fontSize = 11.sp)
            }
            if (soundImportStatus.isNotBlank()) Text(soundImportStatus, fontSize = 10.sp)
            Text(
                "Lichess's standard sounds are copyrighted by SoundDogs and are not bundled. Import your own licensed copy or choose an original pack.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Section("Storage & library") {
            val bytes = libs.sumOf { it.bytes }
            Text("Imported voice data: ${bytes / 1024 / 1024} MB across ${libs.count { it.installed }} commentators", fontSize = 12.sp)
            Text("Saved games: ${games.size}", fontSize = 12.sp)
            games.take(5).forEach { game ->
                Text(
                    "${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(game.playedAt))} · ${game.result}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(game.pgn.take(90), fontSize = 10.sp, maxLines = 1)
            }
            Text(
                "Voice recordings are not bundled. Import legally obtained libraries from the Commentators tab.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Section("Updates") {
            OutlinedButton(onClick = { checkForUpdate() }, enabled = !checking && !downloading) {
                Text(if (checking) "Checking…" else "Check for updates", fontSize = 12.sp)
            }
            if (updateStatus.isNotBlank()) {
                Text(updateStatus, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (downloading) {
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
            }
            Text(
                "Update checking and installation use GitHub releases; normal gameplay stays fully offline.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Section("About") {
            Text("KomaroChess · developed by Fred-Systems", fontSize = 12.sp)
            Text("Version ${com.fredsystems.komarochess.BuildConfig.VERSION_NAME} · GPLv3", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Includes Aetheris Classic (GPLv3), Stockfish sf_19 (GPLv3), Lichess openings (CC0) and Lichess cburnett pieces (GPLv2+/CC BY-SA 3.0).",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(20.dp))
    }

    if (showPersonas) {
        PersonaChooserDialog(settingsRepo, settings.personalityId, onDismiss = { showPersonas = false })
    }

    availableUpdate?.let { release ->
        AlertDialog(
            onDismissRequest = { availableUpdate = null },
            title = { Text("Update available") },
            text = {
                Column {
                    Text("KomaroChess ${release.version} is available (you have ${com.fredsystems.komarochess.BuildConfig.VERSION_NAME}).", fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(release.notes.take(600), fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { downloadAndInstall(release) }) { Text("Download & install") }
            },
            dismissButton = {
                TextButton(onClick = { availableUpdate = null }) { Text("Later") }
            }
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        content()
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 12.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun LabeledSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text("$label: ${(value * 100).toInt()}%", fontSize = 12.sp)
        Slider(value = value, onValueChange = onChange, modifier = Modifier.fillMaxWidth())
    }
}
