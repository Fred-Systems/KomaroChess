package com.fredsystems.komarochess.ui.soundboard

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fredsystems.komarochess.audio.Clip
import com.fredsystems.komarochess.audio.ClipCategory
import com.fredsystems.komarochess.audio.CommentaryCoordinator
import com.fredsystems.komarochess.audio.CommentatorCatalog
import com.fredsystems.komarochess.data.ClipPreference
import com.fredsystems.komarochess.data.LibraryRepository
import kotlinx.coroutines.launch

enum class LibraryFilter { ALL, RECENT, POPULAR, FAVORITES }

@Composable
fun SoundboardScreen(
    coordinator: CommentaryCoordinator,
    libraryRepo: LibraryRepository,
    initialCommentator: String? = null
) {
    val libraries by coordinator.libraries.collectAsState()
    val prefs by coordinator.preferences.collectAsState()
    var query by remember { mutableStateOf("") }
    var commentator by remember { mutableStateOf(initialCommentator ?: "all") }
    var category by remember { mutableStateOf<ClipCategory?>(null) }
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }
    val scope = rememberCoroutineScope()

    val allClips = libraries.filter { it.installed }.flatMap { it.clips }
    val filtered = allClips.filter { clip ->
        val p = prefs[clip.prefKey]
        val q = query.trim().lowercase()
        (commentator == "all" || clip.commentatorId == commentator) &&
            (category == null || clip.category == category) &&
            (filter != LibraryFilter.FAVORITES || p?.favorite == true) &&
            (q.isEmpty() || clip.label.lowercase().contains(q) || clip.key.lowercase().contains(q) ||
                clip.category.label.lowercase().contains(q) ||
                CommentatorCatalog.nameOf(clip.commentatorId).lowercase().contains(q))
    }.let { list ->
        when (filter) {
            LibraryFilter.RECENT -> list.sortedByDescending { prefs[it.prefKey]?.lastPlayedAt ?: 0 }
            LibraryFilter.POPULAR -> list.sortedByDescending { prefs[it.prefKey]?.playCount ?: 0 }
            else -> list
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search recordings, phrases, categories…") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LibraryFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = commentator == "all",
                onClick = { commentator = "all" },
                label = { Text("All voices", fontSize = 11.sp) }
            )
            libraries.filter { it.installed }.forEach { lib ->
                FilterChip(
                    selected = commentator == lib.id,
                    onClick = { commentator = lib.id },
                    label = { Text(lib.name, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = category == null,
                onClick = { category = null },
                label = { Text("All", fontSize = 11.sp) }
            )
            ClipCategory.entries.take(8).forEach { c ->
                FilterChip(
                    selected = category == c,
                    onClick = { category = c },
                    label = { Text(c.label, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "${filtered.size} recording${if (filtered.size == 1) "" else "s"}",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(filtered, key = { it.prefKey }) { clip ->
                ClipRow(
                    clip = clip,
                    pref = prefs[clip.prefKey],
                    playing = coordinator.status.value.clipLabel == clip.label && coordinator.status.value.text == "Speaking",
                    onPlay = { coordinator.play(clip) },
                    onPause = { coordinator.queue.pause() },
                    onRate = { scope.launch { libraryRepo.rate(clip.prefKey, it) } },
                    onFavorite = { scope.launch { libraryRepo.favorite(clip.prefKey, it) } }
                )
            }
        }
    }
}

@Composable
private fun ClipRow(
    clip: Clip,
    pref: ClipPreference?,
    playing: Boolean,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onRate: (Int) -> Unit,
    onFavorite: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { if (playing) onPause() else onPlay() }, modifier = Modifier.size(36.dp)) {
            Icon(
                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                "Play",
                Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Column(Modifier.weight(1f)) {
            Text(clip.label, fontSize = 13.sp, maxLines = 1)
            Text(
                "${CommentatorCatalog.nameOf(clip.commentatorId)} · ${clip.category.label}" +
                    if ((pref?.playCount ?: 0) > 0) " · ${pref?.playCount} plays" else "",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        IconButton(onClick = { onRate(if (pref?.rating == 1) 0 else 1) }, Modifier.size(32.dp)) {
            Icon(
                Icons.Filled.ThumbUp, "Thumbs up", Modifier.size(16.dp),
                tint = if (pref?.rating == 1) MaterialTheme.colorScheme.primary else Color.Gray
            )
        }
        IconButton(onClick = { onRate(if (pref?.rating == -1) 0 else -1) }, Modifier.size(32.dp)) {
            Icon(
                Icons.Filled.ThumbDown, "Thumbs down", Modifier.size(16.dp),
                tint = if (pref?.rating == -1) MaterialTheme.colorScheme.error else Color.Gray
            )
        }
        IconButton(onClick = { onFavorite(pref?.favorite != true) }, Modifier.size(32.dp)) {
            Icon(
                Icons.Filled.Favorite, "Favorite", Modifier.size(16.dp),
                tint = if (pref?.favorite == true) MaterialTheme.colorScheme.primary else Color.Gray
            )
        }
    }
}
