package com.fredsystems.komarochess.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun ImageViewerDialog(
    images: List<ImageBitmap>,
    title: String,
    credits: List<Pair<String, String>>,
    onDismiss: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val safePage = page.coerceIn(0, (images.size - 1).coerceAtLeast(0))
    val credit = credits.getOrNull(safePage) ?: ("Unknown" to "Unknown")

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF08060F)).padding(12.dp)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(0.5f, 6f)
                            offset += pan
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { scale = if (scale > 1f) 1f else 3f })
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (kotlin.math.abs(dragAmount) > 12f && scale <= 1.01f) {
                                if (dragAmount > 0 && page > 0) { page--; scale = 1f; offset = Offset.Zero }
                                if (dragAmount < 0 && page < images.size - 1) { page++; scale = 1f; offset = Offset.Zero }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (images.isNotEmpty()) {
                    Image(
                        bitmap = images[safePage],
                        contentDescription = title,
                        modifier = Modifier.graphicsLayer(
                            scaleX = scale, scaleY = scale,
                            translationX = offset.x, translationY = offset.y
                        )
                    )
                } else {
                    Text("Image unavailable", color = Color.White)
                }
            }
            if (images.size > 1) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
                    TextButton(onClick = { if (page > 0) { page--; scale = 1f; offset = Offset.Zero } }) {
                        Text("‹", color = Color.White, fontSize = 20.sp)
                    }
                    Text("${safePage + 1} / ${images.size}", color = Color.White, fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.CenterVertically))
                    TextButton(onClick = { if (page < images.size - 1) { page++; scale = 1f; offset = Offset.Zero } }) {
                        Text("›", color = Color.White, fontSize = 20.sp)
                    }
                }
            }
            Text("Credit: ${credit.first}", color = Color(0xFFCFC6E8), fontSize = 11.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth())
            Text("Source: ${credit.second}", color = Color(0xFFCFC6E8), fontSize = 11.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth())
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Close", color = Color.White)
            }
        }
    }
}
