package com.fredsystems.komarochess.ui.settings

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.ui.theme.KomaroPalettes

@Composable
fun ThemePalettePickerDialog(current: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("App color theme") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(KomaroPalettes.all, key = { it.id }) { p ->
                    TextButton(onClick = { onSelect(p.id) }, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.label, Modifier.weight(1f), fontSize = 12.sp)
                            Swatch(p.dark)
                            Spacer(Modifier.size(4.dp))
                            Swatch(p.light)
                            Spacer(Modifier.size(4.dp))
                            Swatch(p.secondaryDark)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun Swatch(color: Color) {
    Spacer(Modifier.size(22.dp).padding(1.dp).background(color, MaterialTheme.shapes.small))
}
