package com.fredsystems.komarochess.ui.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.engine.MatchConfig
import com.fredsystems.komarochess.engine.MatchSideConfig
import com.fredsystems.komarochess.engine.Personalities
import com.fredsystems.komarochess.engine.StockfishLevel

@Composable
fun MatchSetupDialog(
    active: Boolean,
    onStart: (MatchConfig) -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    var white by remember { mutableStateOf(MatchSideConfig()) }
    var black by remember { mutableStateOf(MatchSideConfig(engine = "stockfish", personalityId = "kasparov", level = 8)) }
    var editing by remember { mutableStateOf("white") }
    val side = if (editing == "white") white else black
    fun update(next: MatchSideConfig) {
        if (editing == "white") white = next else black = next
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Engine match") },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = editing == "white", onClick = { editing = "white" }, label = { Text("White") })
                    FilterChip(selected = editing == "black", onClick = { editing = "black" }, label = { Text("Black") })
                }
                Text("Engine", fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("aetheris_classic" to "Aetheris Classic", "stockfish" to "Stockfish").forEach { (id, label) ->
                        FilterChip(selected = side.engine == id, onClick = {
                            update(side.copy(engine = id))
                        }, label = { Text(label, fontSize = 10.sp) })
                    }
                }
                Text("Personality", fontSize = 12.sp)
                LazyColumn(Modifier.heightIn(max = 180.dp).fillMaxWidth()) {
                    items(Personalities.all, key = { it.id }) { p ->
                        FilterChip(
                            selected = side.personalityId == p.id,
                            onClick = { update(side.copy(personalityId = p.id)) },
                            label = { Text(p.name, fontSize = 10.sp) }
                        )
                    }
                }
                Text("Stockfish level: ${StockfishLevel.of(side.level).label}", fontSize = 12.sp)
                LazyColumn(Modifier.heightIn(max = 140.dp).fillMaxWidth()) {
                    items(StockfishLevel.entries) { lvl ->
                        FilterChip(
                            selected = side.level == lvl.ordinal + 1,
                            onClick = { update(side.copy(level = lvl.ordinal + 1)) },
                            label = { Text(lvl.label, fontSize = 10.sp) }
                        )
                    }
                }
                Text("Commentary waits for each recording before the next engine move.",
                    fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(onClick = { onStart(MatchConfig(white, black)); onDismiss() }) { Text("Start match") }
        },
        dismissButton = {
            Row {
                if (active) OutlinedButton(onClick = { onStop(); onDismiss() }) { Text("Stop") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
