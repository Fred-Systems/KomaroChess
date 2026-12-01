package com.fredsystems.komarochess.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.data.SettingsRepository
import com.fredsystems.komarochess.engine.Personalities
import com.fredsystems.komarochess.engine.Personality
import com.fredsystems.komarochess.ui.theme.CommentatorAvatar
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun PersonaChooserDialog(settingsRepo: SettingsRepository, currentId: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingImageFor by remember { mutableStateOf<String?>(null) }
    var revision by remember { mutableStateOf(0) }
    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && pendingImageFor != null) {
            val dir = File(context.filesDir, "personas").apply { mkdirs() }
            val target = File(dir, "${pendingImageFor}.jpg")
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { input.copyTo(it) }
                }
            }
            revision++
        }
        pendingImageFor = null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose a playing personality") },
        text = {
            LazyColumn(Modifier.fillMaxWidth()) {
                items(Personalities.all, key = { it.id }) { p ->
                    val custom = File(context.filesDir, "personas/${p.id}.jpg")
                    PersonaRow(
                        p,
                        selected = p.id == currentId,
                        customImage = custom.takeIf { it.exists() && revision >= 0 }?.absolutePath,
                        onSelect = { scope.launch { settingsRepo.update { it.copy(personalityId = p.id) } }; onDismiss() },
                        onImage = { pendingImageFor = p.id; imageLauncher.launch("image/*") }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun PersonaRow(
    p: Personality,
    selected: Boolean,
    customImage: String?,
    onSelect: () -> Unit,
    onImage: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        CommentatorAvatar(p.id, 36.dp, imagePath = customImage, assetImage = p.imageAsset)
        Column(Modifier.weight(1f)) {
            Text(p.name, fontSize = 13.sp)
            Text("${p.title} · ${p.elo} · ${p.style}", fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
        OutlinedButton(onClick = onImage) { Text("Image", fontSize = 10.sp) }
    }
}
