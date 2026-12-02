package com.fredsystems.komarochess.ui.settings

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.engine.Personalities
import com.fredsystems.komarochess.engine.Personality
import com.fredsystems.komarochess.ui.common.ImageViewerDialog
import com.fredsystems.komarochess.ui.theme.CommentatorArt
import com.fredsystems.komarochess.ui.theme.CommentatorAvatar
import java.io.File

@Composable
fun PersonaChooserDialog(
    currentId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var pendingImageFor by remember { mutableStateOf<String?>(null) }
    var revision by remember { mutableStateOf(0) }
    var viewing by remember { mutableStateOf<Personality?>(null) }
    var bioFor by remember { mutableStateOf<Personality?>(null) }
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

    viewing?.let { p ->
        val custom = File(context.filesDir, "personas/${p.id}.jpg")
        val gallery = remember(p.id, revision) {
            if (custom.exists()) {
                listOfNotNull(runCatching { BitmapFactory.decodeFile(custom.absolutePath)?.asImageBitmap() }.getOrNull())
            } else {
                CommentatorArt.gallery(p.id).mapNotNull { (asset, _) ->
                    runCatching {
                        context.assets.open(asset).use { s -> BitmapFactory.decodeStream(s)?.asImageBitmap() }
                    }.getOrNull()
                }
            }
        }
        val credits = if (custom.exists()) listOf("User-provided image" to "On this device")
        else CommentatorArt.gallery(p.id).map { it.second }
        ImageViewerDialog(
            images = gallery,
            title = p.name,
            credits = credits,
            onDismiss = { viewing = null }
        )
    }
    bioFor?.let { p ->
        AlertDialog(
            onDismissRequest = { bioFor = null },
            title = { Text(p.name) },
            text = { Text(p.bio.ifBlank { p.style }) },
            confirmButton = { TextButton(onClick = { bioFor = null }) { Text("Close") } }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose a playing personality") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(Personalities.all, key = { it.id }) { p ->
                    val custom = File(context.filesDir, "personas/${p.id}.jpg")
                    PersonaRow(
                        p,
                        selected = p.id == currentId,
                        customImage = custom.takeIf { it.exists() }?.absolutePath,
                        onSelect = { onSelect(p.id); onDismiss() },
                        onImage = { pendingImageFor = p.id; imageLauncher.launch("image/*") },
                        onRemoveImage = {
                            custom.delete()
                            revision++
                        },
                        onView = { viewing = p },
                        onBio = { bioFor = p },
                        hasCustom = custom.exists()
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
    onImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onView: () -> Unit,
    onBio: () -> Unit,
    hasCustom: Boolean
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Column(Modifier.clickable { onView() }) {
            CommentatorAvatar(p.id, 36.dp, imagePath = customImage, assetImage = p.imageAsset)
        }
        Column(Modifier.weight(1f).clickable { onBio() }) {
            Text(p.name, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text("${p.title} · ${p.elo}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onBio) { Text("Bio", fontSize = 10.sp) }
        TextButton(onClick = if (hasCustom) onRemoveImage else onImage) {
            Text(if (hasCustom) "Reset" else "Image", fontSize = 10.sp)
        }
    }
}
