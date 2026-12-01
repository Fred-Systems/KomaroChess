package com.fredsystems.komarochess.ui.play

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ClockSetupDialog(
    enabled: Boolean,
    preset: String,
    minutes: Int,
    increment: Int,
    delay: Int,
    perMove: Int,
    onChange: (Boolean, String, Int, Int, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var minText by remember { mutableStateOf(minutes.toString()) }
    var incText by remember { mutableStateOf(increment.toString()) }
    var delayText by remember { mutableStateOf(delay.toString()) }
    var moveText by remember { mutableStateOf(perMove.toString()) }

    fun apply(p: String, m: Int, i: Int, d: Int, mv: Int) =
        onChange(enabled, p, m, i, d, mv)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chess clock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable clock", Modifier.weight(1f), fontSize = 12.sp)
                    Switch(checked = enabled, onCheckedChange = { on ->
                        onChange(on, preset, minutes, increment, delay, perMove)
                    })
                }
                Text("Presets", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1+0", "3+0", "5+0", "10+0", "3+2", "5+3", "15+10").forEach { p ->
                        FilterChip(selected = preset == p, onClick = {
                            val parts = p.split("+")
                            apply(p, parts[0].toInt(), parts[1].toInt(), 0, 0)
                        }, label = { Text(p, fontSize = 10.sp) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClockField("Min", minText, Modifier.weight(1f)) { minText = it; apply("Custom", it.toIntOrNull() ?: minutes, increment, delay, perMove) }
                    ClockField("Inc", incText, Modifier.weight(1f)) { incText = it; apply("Custom", minutes, it.toIntOrNull() ?: increment, delay, perMove) }
                    ClockField("Delay", delayText, Modifier.weight(1f)) { delayText = it; apply("Custom", minutes, increment, it.toIntOrNull() ?: delay, perMove) }
                    ClockField("Move", moveText, Modifier.weight(1f)) { moveText = it; apply("Custom", minutes, increment, delay, it.toIntOrNull() ?: perMove) }
                }
                Text("Min = minutes per side, Inc = increment after each move, Delay = seconds before the clock starts, Move = fixed seconds per move.",
                    fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
private fun ClockField(label: String, value: String, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 10.sp) },
        singleLine = true,
        modifier = modifier
    )
}
