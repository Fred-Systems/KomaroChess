package com.fredsystems.komarochess.ui.commentators

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.BitmapFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.audio.CommentaryCoordinator
import com.fredsystems.komarochess.audio.CommentatorCatalog
import com.fredsystems.komarochess.audio.CommentatorLibraryRepository
import com.fredsystems.komarochess.audio.CustomCommentatorRepository
import com.fredsystems.komarochess.audio.CommentatorDefinition
import com.fredsystems.komarochess.audio.ImportProgress
import com.fredsystems.komarochess.data.AppSettings
import com.fredsystems.komarochess.data.CommentaryMode
import com.fredsystems.komarochess.data.SettingsRepository
import com.fredsystems.komarochess.ui.theme.CommentatorArt
import com.fredsystems.komarochess.ui.common.ImageViewerDialog
import com.fredsystems.komarochess.ui.theme.CommentatorAvatar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CommentatorsScreen(
    coordinator: CommentaryCoordinator,
    settingsRepo: SettingsRepository,
    settings: AppSettings,
    onOpenSoundboard: (String) -> Unit,
    onAddCustom: () -> Unit
) {
    val libraries by coordinator.libraries.collectAsState()
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }
    var showImport by remember { mutableStateOf(false) }
    var viewingId by remember { mutableStateOf<String?>(null) }
    var bioFor by remember { mutableStateOf<CommentatorDefinition?>(null) }
    val customRepo = CustomCommentatorRepository(coordinator.context)
    var importState by remember { mutableStateOf<ImportUiState>(ImportUiState.Idle) }
    val libraryRepo = CommentatorLibraryRepository(coordinator.context)
    var pendingAvatarFor by remember { mutableStateOf<String?>(null) }
    val avatarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && pendingAvatarFor != null) {
            val dir = java.io.File(coordinator.context.filesDir, "avatars").apply { mkdirs() }
            val target = java.io.File(dir, "${pendingAvatarFor}.jpg")
            runCatching {
                coordinator.context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { input.copyTo(it) }
                }
                scope.launch { coordinator.refreshLibraries() }
            }
        }
        pendingAvatarFor = null
    }

    fun beginImport(source: com.fredsystems.komarochess.audio.LibrarySource) {
        importState = ImportUiState.Running(
            ImportProgress(phase = "Preparing", message = "Reading the selected library…")
        )
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                libraryRepo.importLibrary(source) { progress ->
                    importState = ImportUiState.Running(progress)
                }
            }
            importState = ImportUiState.Done(result)
            status = result.message
            if (result.success) coordinator.refreshLibraries()
        }
    }

    val zipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) beginImport(libraryRepo.zipSource(uri))
    }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) beginImport(libraryRepo.folderSource(uri))
    }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text("Commentary mode", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CommentaryMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.commentaryMode == mode,
                    onClick = { scope.launch { settingsRepo.update { it.copy(commentaryMode = mode) } } },
                    label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Voices", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(CommentatorCatalog.allDefinitions(), key = { it.id }) { def ->
                val lib = libraries.firstOrNull { it.id == def.id }
                val selected = settings.selectedCommentator == def.id
                val enabled = def.id in settings.enabledCommentators
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.clickable { viewingId = def.id }) {
                                CommentatorAvatar(
                                    def.id, 44.dp,
                                    imagePath = java.io.File(coordinator.context.filesDir, "avatars/${def.id}.jpg")
                                        .takeIf { it.exists() }?.absolutePath,
                                    assetImage = CommentatorArt.imageAsset(def.id)
                                )
                            }
                            Spacer(Modifier.size(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(def.name, style = MaterialTheme.typography.titleSmall)
                                Text(def.title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { on ->
                                    scope.launch {
                                        settingsRepo.update { s ->
                                            val set = s.enabledCommentators.toMutableSet()
                                            if (on) set += def.id else set -= def.id
                                            s.copy(enabledCommentators = set)
                                        }
                                    }
                                }
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(def.blurb, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(def.bio, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (lib?.installed == true) "${lib.count} recordings · ${lib.bytes / 1024 / 1024} MB · offline"
                            else "Library not imported",
                            fontSize = 11.sp,
                            color = if (lib?.installed == true) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = {
                                scope.launch { settingsRepo.update { it.copy(selectedCommentator = def.id, commentaryMode = CommentaryMode.SINGLE) } }
                            }, enabled = lib?.installed == true) {
                                if (selected) Icon(Icons.Filled.Check, null, Modifier.size(14.dp))
                                Text("Use", fontSize = 11.sp)
                            }
                            TextButton(onClick = {
                                val f = java.io.File(coordinator.context.filesDir, "avatars/${def.id}.jpg")
                                if (f.exists()) { f.delete(); scope.launch { coordinator.refreshLibraries() } }
                                else { pendingAvatarFor = def.id; avatarLauncher.launch("image/*") }
                            }) {
                                Text(if (java.io.File(coordinator.context.filesDir, "avatars/${def.id}.jpg").exists()) "Reset image" else "Image", fontSize = 11.sp)
                            }
                            TextButton(onClick = { bioFor = def }) { Text("Bio", fontSize = 11.sp) }
                            if (def.id.startsWith("custom_")) {
                                TextButton(onClick = {
                                    customRepo.remove(def.id)
                                    scope.launch { coordinator.refreshLibraries() }
                                }) { Text("Delete", fontSize = 11.sp) }
                            }
                            TextButton(
                                onClick = { lib?.clips?.randomOrNull()?.let { coordinator.play(it) } },
                                enabled = lib?.installed == true
                            ) { Text("Preview", fontSize = 11.sp) }
                            IconButton(onClick = { onOpenSoundboard(def.id) }, enabled = lib?.installed == true) {
                                Icon(Icons.Filled.PlayArrow, "Soundboard")
                            }
                        }
                    }
                }
            }
        }
        if (status.isNotBlank()) Text(status, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
    }
    FloatingActionButton(
        onClick = { showImport = true },
        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
    ) { Text("Import & Add", fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp)) }
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text("Import & Add") },
            text = {
                Column(
                    Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Import Dmitlichess ZIP", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                    Text("Download the repository ZIP from github.com/vincentsimard/dmitlichess, then pick it here. All four commentator folders are found automatically, even under app/ogg/.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = {
                        showImport = false
                        zipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                    }) { Text("Choose ZIP") }
                    Text("Import extracted folder", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                    Text("Already unzipped? Select the folder that contains the commentator folders (or a single commentator folder).", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = {
                        showImport = false
                        folderLauncher.launch(null)
                    }) { Text("Choose folder") }
                    Text("Add custom commentator", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                    Text("Name your own commentator, add a photo, and record your own clips for each move situation with optional variety.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = { showImport = false; onAddCustom() }) { Text("Start custom commentator") }
                }
            },
            confirmButton = { TextButton(onClick = { showImport = false }) { Text("Close") } }
        )
    }

    viewingId?.let { id ->
        val custom = java.io.File(coordinator.context.filesDir, "avatars/${id}.jpg")
        val gallery = remember(id) {
            if (custom.exists()) {
                listOfNotNull(runCatching { BitmapFactory.decodeFile(custom.absolutePath)?.asImageBitmap() }.getOrNull())
            } else {
                CommentatorArt.gallery(id).mapNotNull { (asset, _) ->
                    runCatching {
                        coordinator.context.assets.open(asset).use { s -> BitmapFactory.decodeStream(s)?.asImageBitmap() }
                    }.getOrNull()
                }
            }
        }
        val credits = if (custom.exists()) listOf("User-provided image" to "On this device")
        else CommentatorArt.gallery(id).map { it.second }
        ImageViewerDialog(
            images = gallery,
            title = CommentatorCatalog.nameOf(id),
            credits = credits,
            onDismiss = { viewingId = null }
        )
    }
    bioFor?.let { def ->
        AlertDialog(
            onDismissRequest = { bioFor = null },
            title = { Text(def.name) },
            text = { Text(def.bio.ifBlank { def.blurb }) },
            confirmButton = { TextButton(onClick = { bioFor = null }) { Text("Close") } }
        )
    }

    ImportLibraryDialog(state = importState, onDismiss = { importState = ImportUiState.Idle })
}
