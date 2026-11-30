package com.fredsystems.komarochess.ui.commentators

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.audio.CommentatorCatalog
import com.fredsystems.komarochess.audio.ImportProgress
import com.fredsystems.komarochess.audio.ImportResult

sealed interface ImportUiState {
    data object Idle : ImportUiState
    data class Running(val progress: ImportProgress) : ImportUiState
    data class Done(val result: ImportResult) : ImportUiState
}

@Composable
fun ImportLibraryDialog(state: ImportUiState, onDismiss: () -> Unit) {
    if (state == ImportUiState.Idle) return
    AlertDialog(
        onDismissRequest = { if (state is ImportUiState.Done) onDismiss() },
        title = {
            Text(
                when (state) {
                    is ImportUiState.Running -> "Importing voice library"
                    is ImportUiState.Done -> if (state.result.success) "Import complete" else "Import failed"
                    else -> "Import"
                }
            )
        },
        text = {
            when (state) {
                is ImportUiState.Running -> {
                    val p = state.progress
                    Column {
                        Text(p.commentatorId?.let { "${CommentatorCatalog.nameOf(it)} · ${p.phase}" } ?: p.phase,
                            fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(8.dp))
                        if (p.total > 0 && p.processed <= p.total) {
                            LinearProgressIndicator(
                                progress = { p.processed.coerceAtMost(p.total).toFloat() / p.total },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Processed: ${p.processed}", fontSize = 12.sp)
                        Text("Successful: ${p.successful}", fontSize = 12.sp)
                        Text("Failed: ${p.failed}", fontSize = 12.sp)
                        Text(p.message, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                is ImportUiState.Done -> {
                    val result = state.result
                    Column {
                        Text(result.message, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        val found = result.stats.filter { it.found }
                        if (found.isNotEmpty()) {
                            LazyColumn(Modifier.height(160.dp)) {
                                items(found, key = { it.id }) { s ->
                                    Column(Modifier.padding(vertical = 3.dp)) {
                                        Text(CommentatorCatalog.nameOf(s.id), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        Text(
                                            "indexed ${s.copied} · reused ${s.reused} · missing ${s.missing} · invalid ${s.invalid} · unreferenced ${s.orphan}",
                                            fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (s.error != null) {
                                            Text(s.error, fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Storage used: ${result.totalBytes / 1024 / 1024} MB", fontSize = 11.sp)
                        if (result.discovered.size < 4) {
                            Text(
                                "Found ${result.discovered.size} of 4 known commentators. " +
                                    "The source archive may be incomplete.",
                                fontSize = 11.sp, color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                else -> Unit
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
