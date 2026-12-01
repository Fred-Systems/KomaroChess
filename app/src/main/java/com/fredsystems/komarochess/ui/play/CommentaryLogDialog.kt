package com.fredsystems.komarochess.ui.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.audio.CommentaryCoordinator
import com.fredsystems.komarochess.audio.CommentaryLogEntry
import com.fredsystems.komarochess.audio.CommentatorCatalog
import com.fredsystems.komarochess.ui.theme.CommentatorAvatar
import com.fredsystems.komarochess.viewmodel.GameViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun CommentaryLogDialog(
    coordinator: CommentaryCoordinator,
    vm: GameViewModel,
    onDismiss: () -> Unit
) {
    val entries by coordinator.log.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Commentary log") },
        text = {
            Column {
                Text("${entries.size} commentaries this session", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (entries.isEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Play some moves to build a commentary log.", fontSize = 12.sp)
                } else {
                    LazyColumn(Modifier.weight(1f, fill = false)) {
                        items(entries, key = { it.at }) { entry ->
                            LogRow(entry, context, onPlay = {
                                scope.launch {
                                    vm.navigateTo(entry.ply)
                                    coordinator.playAndWait(entry.clip)
                                }
                            })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        scope.launch {
                            entries.forEach { entry ->
                                vm.navigateTo(entry.ply)
                                coordinator.playAndWait(entry.clip)
                            }
                        }
                    },
                    enabled = entries.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Replay all in order") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun LogRow(entry: CommentaryLogEntry, context: android.content.Context, onPlay: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val portrait = File(context.filesDir, "avatars/${entry.commentatorId}.jpg")
        CommentatorAvatar(entry.commentatorId, 28.dp, imagePath = portrait.takeIf { it.exists() }?.absolutePath)
        Column(Modifier.weight(1f)) {
            Text("${entry.ply}. ${entry.san}", fontSize = 12.sp)
            Text("${CommentatorCatalog.nameOf(entry.commentatorId)} · ${entry.label}", fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onPlay, Modifier.size(32.dp)) {
            Icon(Icons.Filled.PlayArrow, "Replay", Modifier.size(16.dp))
        }
    }
}
