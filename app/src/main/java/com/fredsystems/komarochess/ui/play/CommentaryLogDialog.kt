package com.fredsystems.komarochess.ui.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.audio.CommentaryCoordinator
import com.fredsystems.komarochess.audio.CommentaryLogEntry
import com.fredsystems.komarochess.audio.CommentatorCatalog
import com.fredsystems.komarochess.ui.theme.CommentatorAvatar
import java.io.File

@Composable
fun CommentaryLogDialog(
    coordinator: CommentaryCoordinator,
    onDismiss: () -> Unit,
    onPlayEntry: (CommentaryLogEntry) -> Unit,
    onReplayAll: (List<CommentaryLogEntry>) -> Unit,
    favoriteKeys: Set<String>,
    onFavorite: (CommentaryLogEntry) -> Unit
) {
    val entries by coordinator.log.collectAsState()
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Commentary log") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("${entries.size} commentaries this session", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (entries.isEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Play some moves to build a commentary log.", fontSize = 12.sp)
                } else {
                    entries.forEach { entry ->
                        LogRow(entry, context, entry.clip.prefKey in favoriteKeys, onPlay = { onPlayEntry(entry) }, onFavorite = { onFavorite(entry) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onReplayAll(entries) },
                    enabled = entries.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Replay all from start") }
                OutlinedButton(
                    onClick = { coordinator.clearLog() },
                    enabled = entries.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Clear log") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun LogRow(
    entry: CommentaryLogEntry,
    context: android.content.Context,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onFavorite: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val portrait = File(context.filesDir, "avatars/${entry.commentatorId}.jpg")
        val bundled = CommentatorArtAsset.forId(entry.commentatorId)
        CommentatorAvatar(
            entry.commentatorId, 28.dp,
            imagePath = portrait.takeIf { it.exists() }?.absolutePath,
            assetImage = bundled
        )
        Column(Modifier.weight(1f)) {
            Text("${entry.ply}. ${entry.san}", fontSize = 12.sp)
            Text("${CommentatorCatalog.nameOf(entry.commentatorId)} · ${entry.label}", fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onPlay, Modifier.size(32.dp)) {
            Icon(Icons.Filled.PlayArrow, "Replay", Modifier.size(16.dp))
        }
        IconButton(onClick = onFavorite, Modifier.size(32.dp)) {
            Icon(Icons.Filled.Favorite, "Favorite", Modifier.size(16.dp),
                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private object CommentatorArtAsset {
    fun forId(id: String) = when (id) {
        "dmitri" -> "images/komarov.jpg"
        "maurice" -> "images/ashley.jpg"
        "yasser" -> "images/seirawan.jpg"
        else -> null
    }
}
