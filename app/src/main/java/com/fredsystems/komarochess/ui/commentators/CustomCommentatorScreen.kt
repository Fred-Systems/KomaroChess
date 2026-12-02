package com.fredsystems.komarochess.ui.commentators

import android.Manifest
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.audio.Clip
import com.fredsystems.komarochess.audio.ClipCategorizer
import com.fredsystems.komarochess.audio.ClipCategory
import com.fredsystems.komarochess.audio.CommentaryCoordinator
import com.fredsystems.komarochess.audio.CustomCategories
import com.fredsystems.komarochess.audio.CustomCommentatorRepository
import java.io.File

@Composable
fun CustomCommentatorScreen(
    repo: CustomCommentatorRepository,
    coordinator: CommentaryCoordinator,
    onDone: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var id by remember { mutableStateOf<String?>(null) }
    var recordingKey by remember { mutableStateOf<String?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var tick by remember { mutableStateOf(0) }

    val scope = rememberCoroutineScope()
    var permissionGranted by remember {
        mutableStateOf(
            androidx.core.content.ContextCompat.checkSelfPermission(
                repo.context, Manifest.permission.RECORD_AUDIO
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permissionGranted = it
    }
    LaunchedEffect(Unit) { if (!permissionGranted) permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && id != null) { repo.savePortrait(id!!, uri); tick++ }
    }

    fun ensureId(): String {
        if (id == null) id = repo.create(name.ifBlank { "My commentator" })
        return id!!
    }

    fun doStart(key: String) {
        val target = repo.recordingFile(ensureId(), key)
        val r = MediaRecorder(repo.context).apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
            setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
            setOutputFile(target.absolutePath)
            prepare()
            start()
        }
        recorder = r
        recordingKey = key
    }

    fun startRecording(key: String) {
        if (permissionGranted) doStart(key) else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun stopRecording() {
        val key = recordingKey ?: return
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        recordingKey = null
        repo.finishRecording(id!!, key, repo.dir(id!!).listFiles()?.last { it.name.startsWith("${key}_") }
            ?: return)
        tick++
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("Create a commentator", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Name", color = MaterialTheme.colorScheme.onSurface) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { ensureId(); imageLauncher.launch("image/*") }) {
            Text("Choose profile image (optional)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(10.dp))
        Text("Record a clip for each situation. Record more than once to add variety.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CustomCategories.all, key = { it.key }) { cat ->
                val currentId = id
                val variety = currentId?.let { repo.config(it)?.optJSONObject("variety")?.optBoolean(cat.key, true) } ?: true
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(cat.label, Modifier.weight(1f), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                        Switch(checked = variety, onCheckedChange = {
                            val cid = ensureId()
                            repo.setVariety(cid, cat.key, it)
                            tick++
                        })
                    }
                    val files = currentId?.let { dir ->
                        repo.dir(dir).listFiles()?.filter { it.name.startsWith("${cat.key}_") }?.sortedBy { it.name }
                    }?.also { tick } ?: emptyList()
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (recordingKey == cat.key) {
                            Button(onClick = { stopRecording() }) { Text("Stop", fontSize = 11.sp) }
                        } else {
                            OutlinedButton(onClick = { startRecording(cat.key) }) { Text("Record", fontSize = 11.sp) }
                        }
                        files.take(6).forEach { file ->
                            IconButton(onClick = {
                                val clip = Clip(
                                    currentId ?: "custom", cat.key, file.name, file,
                                    ClipCategorizer.categorize(cat.key)
                                )
                                coordinator.play(clip)
                            }, Modifier.size(32.dp)) {
                                Icon(Icons.Filled.PlayArrow, "Play", Modifier.size(16.dp))
                            }
                        }
                        Text("${files.size} clips", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val cid = ensureId()
                if (name.isNotBlank()) {
                    val c = repo.config(cid) ?: return@Button
                    c.put("name", name)
                    File(repo.dir(cid), "config.json").writeText(c.toString())
                }
                repo.reindex(cid)
                scope.launch { coordinator.refreshLibraries() }
                onDone()
            }) { Text("Save") }
            OutlinedButton(onClick = onDone) { Text("Cancel") }
        }
    }
    }
}
