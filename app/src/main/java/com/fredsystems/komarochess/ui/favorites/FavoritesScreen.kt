package com.fredsystems.komarochess.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.audio.Clip
import com.fredsystems.komarochess.audio.CommentaryCoordinator
import com.fredsystems.komarochess.audio.CommentatorCatalog
import com.fredsystems.komarochess.data.LibraryRepository
import kotlinx.coroutines.launch

@Composable
fun FavoritesScreen(coordinator: CommentaryCoordinator, libraryRepo: LibraryRepository) {
    val libraries by coordinator.libraries.collectAsState()
    val prefs by coordinator.preferences.collectAsState()
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val favorites = libraries.filter { it.installed }.flatMap { it.clips }
        .filter { prefs[it.prefKey]?.favorite == true }
        .filter { query.isBlank() || it.label.contains(query, true) || it.key.contains(query, true) }

    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search favorites") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(
                onClick = { favorites.forEach { coordinator.enqueue(it) } },
                enabled = favorites.isNotEmpty()
            ) {
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(16.dp))
                Text(" Play all", fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("${favorites.size} favorites", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        if (favorites.isEmpty()) {
            Text(
                "Star recordings in the Soundboard to see them here.\nNo voice library imported yet? Open Commentators to import one.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp)
            )
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(favorites, key = { it.prefKey }) { clip ->
                FavoriteRow(
                    clip = clip,
                    onPlay = { coordinator.play(clip) },
                    onRemove = { scope.launch { libraryRepo.favorite(clip.prefKey, false) } }
                )
            }
        }
    }
}

@Composable
private fun FavoriteRow(clip: Clip, onPlay: () -> Unit, onRemove: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPlay, Modifier.size(34.dp)) {
            Icon(Icons.Filled.PlayArrow, "Play", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f)) {
            Text(clip.label, fontSize = 13.sp, maxLines = 1)
            Text(
                "${CommentatorCatalog.nameOf(clip.commentatorId)} · ${clip.category.label}",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRemove, Modifier.size(34.dp)) {
            Icon(Icons.Filled.Favorite, "Remove favorite", Modifier.size(16.dp), tint = Color.Gray)
        }
    }
}
