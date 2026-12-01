package com.fredsystems.komarochess.ui.commentators

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.audio.CommentaryCoordinator
import com.fredsystems.komarochess.audio.CommentatorCatalog
import com.fredsystems.komarochess.audio.CommentatorLibraryRepository
import com.fredsystems.komarochess.audio.ImportProgress
import com.fredsystems.komarochess.data.AppSettings
import com.fredsystems.komarochess.data.CommentaryMode
import com.fredsystems.komarochess.data.SettingsRepository
import com.fredsystems.komarochess.ui.theme.CommentatorArt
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
                            CommentatorAvatar(
                                def.id, 44.dp,
                                imagePath = java.io.File(coordinator.context.filesDir, "avatars/${def.id}.jpg")
                                    .takeIf { it.exists() }?.absolutePath,
                                assetImage = CommentatorArt.imageAsset(def.id)
                            )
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
                            TextButton(onClick = { pendingAvatarFor = def.id; avatarLauncher.launch("image/*") }) {
                                Text("Image", fontSize = 11.sp)
                            }
                            TextButton(
                                onClick = { lib?.clips?.firstOrNull()?.let { coordinator.play(it) } },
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
        Spacer(Modifier.height(8.dp))
        Text("Import voice library", style = MaterialTheme.typography.titleSmall)
        Text(
            "Select the original Dmitlichess repository ZIP. All four commentators are detected automatically, even under app/ogg/. Alternatively select an extracted folder.",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onAddCustom) { Text("Add commentator", fontSize = 11.sp) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { zipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) }) {
                Icon(Icons.Filled.Download, null, Modifier.size(14.dp))
                Text(" Import library (ZIP)", fontSize = 11.sp)
            }
            OutlinedButton(onClick = { folderLauncher.launch(null) }) {
                Icon(Icons.Filled.Download, null, Modifier.size(14.dp))
                Text(" Folder", fontSize = 11.sp)
            }
        }
        if (status.isNotBlank()) Text(status, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
    }

    ImportLibraryDialog(state = importState, onDismiss = { importState = ImportUiState.Idle })
}
