package com.fredsystems.komarochess.ui.settings

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.chess.BoardThemes
import com.fredsystems.komarochess.chess.PieceSets

@Composable
fun BoardThemePickerDialog(current: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Board theme") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(BoardThemes.all, key = { it.id }) { theme ->
                    TextButton(onClick = { onSelect(theme.id) }, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(theme.label, Modifier.weight(1f), fontSize = 12.sp)
                            Spacer(Modifier.size(8.dp))
                            Row {
                                Spacer(Modifier.size(22.dp).background(theme.light))
                                Spacer(Modifier.size(22.dp).background(theme.dark))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun PieceSetPickerDialog(current: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Piece set") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(PieceSets.all, key = { it.id }) { set ->
                    val knight = remember(set.id) {
                        runCatching {
                            context.assets.open("pieces/${set.id}/wN.png").use {
                                BitmapFactory.decodeStream(it)?.asImageBitmap()
                            }
                        }.getOrNull()
                    }
                    TextButton(onClick = { onSelect(set.id) }, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(set.label, Modifier.weight(1f), fontSize = 12.sp)
                            Spacer(Modifier.size(8.dp))
                            if (knight != null) {
                                Image(knight, contentDescription = null, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
