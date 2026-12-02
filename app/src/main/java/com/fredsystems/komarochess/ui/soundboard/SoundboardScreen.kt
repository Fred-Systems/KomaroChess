package com.fredsystems.komarochess.ui.soundboard

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.fredsystems.komarochess.audio.SoundboardSearch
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
    val status by coordinator.status.collectAsState()
    var query by remember { mutableStateOf("") }
    var commentator by remember { mutableStateOf(initialCommentator ?: "all") }
    var category by remember { mutableStateOf<ClipCategory?>(null) }
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }
    var sortMode by remember { mutableStateOf("Commentator") }
    var showFilters by remember { mutableStateOf(false) }
    var suggestionsVisible by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { coordinator.refreshLibraries() }
    val installedIds = libraries.filter { it.installed }.map { it.id }
    LaunchedEffect(installedIds) {
        if (commentator != "all" && commentator !in installedIds) commentator = "all"
    }

    val allClips = remember(libraries) { libraries.filter { it.installed }.flatMap { it.clips } }
    val searchIndex = remember(allClips) {
        allClips.map { it.searchText.lowercase() + " " + CommentatorCatalog.nameOf(it.commentatorId).lowercase() }
    }
    val searched = SoundboardSearch.filterClips(
        clips = allClips,
        preferences = prefs,
        query = query,
        commentator = commentator,
        category = category,
        filter = filter.name
    )
    val filtered = when (sortMode) {
        "Name" -> searched.sortedBy { it.key }
        "Category" -> searched.sortedWith(compareBy({ it.category.label }, { it.commentatorId }, { it.key }))
        "Recent" -> searched.sortedByDescending { prefs[it.prefKey]?.lastPlayedAt ?: 0 }
        "Popular" -> searched.sortedByDescending { prefs[it.prefKey]?.playCount ?: 0 }
        else -> searched.sortedWith(compareBy({ it.commentatorId }, { it.key }))
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it; suggestionsVisible = true },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search recordings, phrases, categories…") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { suggestionsVisible = false })
        )
        Spacer(Modifier.height(6.dp))
        if (query.isNotBlank() && suggestionsVisible) {
            val suggestions = remember(query, allClips, searchIndex) {
                val q = query.trim().lowercase()
                val words = mutableSetOf<String>()
                searchIndex.forEachIndexed { i, text ->
                    if (text.contains(q)) {
                        words += allClips[i].key
                        words += CommentatorCatalog.nameOf(allClips[i].commentatorId)
                    }
                }
                words.take(8).toList()
            }
            if (suggestions.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(6.dp)) {
                        Text("Suggestions", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        suggestions.forEach { suggestion ->
                            TextButton(onClick = { query = suggestion; suggestionsVisible = false }) {
                                Text(suggestion, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        OutlinedButton(onClick = { showFilters = !showFilters }) {
            Text(if (showFilters) "Hide filters" else "Show filters", fontSize = 11.sp)
        }
        if (showFilters) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LibraryFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = category == null,
                onClick = { category = null },
                label = { Text("All", fontSize = 11.sp) }
            )
            ClipCategory.entries.forEach { c ->
                FilterChip(
                    selected = category == c,
                    onClick = { category = c },
                    label = { Text(c.label, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Commentator", "Name", "Category", "Recent", "Popular").forEach { mode ->
                FilterChip(
                    selected = sortMode == mode,
                    onClick = { sortMode = mode },
                    label = { Text(mode, fontSize = 10.sp) }
                )
            }
        }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "${filtered.size} recording${if (filtered.size == 1) "" else "s"}",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (filtered.isEmpty()) {
            Text(
                if (libraries.none { it.installed })
                    "No voice library imported yet. Open the Voices tab and use Import & Add to import the Dmitlichess ZIP."
                else "No recordings match these filters. Try clearing the search or choosing a different commentator.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { scope.launch { coordinator.refreshLibraries() } }) {
                Text("Refresh library", fontSize = 11.sp)
            }
            OutlinedButton(onClick = {
                query = ""; commentator = "all"; category = null; filter = LibraryFilter.ALL
            }) { Text("Show all", fontSize = 11.sp) }
        }
        Spacer(Modifier.height(4.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(filtered, key = { it.prefKey }) { clip ->
                ClipRow(
                    clip = clip,
                    pref = prefs[clip.prefKey],
                    playing = status.playing && status.clipPath == clip.file.absolutePath,
                    onPlay = {
                        if (status.playing && status.clipPath == clip.file.absolutePath) coordinator.queue.pause()
                        else coordinator.play(clip)
                    },
                    onPause = {
                        if (coordinator.queue.isPlaying.value) coordinator.queue.pause()
                        else coordinator.queue.resume()
                    },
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
