package com.fredsystems.komarochess.audio

import android.content.Context
import com.fredsystems.komarochess.data.AppSettings
import com.fredsystems.komarochess.data.ClipPreference
import com.fredsystems.komarochess.data.LibraryRepository
import com.fredsystems.komarochess.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class CommentaryStatus(val text: String = "Silent", val commentator: String = "", val clipLabel: String = "")

class CommentaryCoordinator(
    val context: Context,
    private val settingsRepo: SettingsRepository,
    private val libraryRepo: LibraryRepository
) {
    val libraries = MutableStateFlow<List<CommentatorLibrary>>(emptyList())
    val preferences = MutableStateFlow<Map<String, ClipPreference>>(emptyMap())
    val settings = MutableStateFlow(AppSettings())
    val status = MutableStateFlow(CommentaryStatus())
    val queue = AudioQueueController(context) { key ->
        if (key != null) scope.launch(Dispatchers.IO) { libraryRepo.markPlayed(key) }
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val recent = ArrayDeque<String>()
    private var rotation = 0

    init {
        scope.launch {
            settingsRepo.settings.collect { settings.value = it }
        }
        scope.launch {
            libraryRepo.preferences.collect { list -> preferences.value = list.associateBy { it.clipKey } }
        }
        scope.launch { refreshLibraries() }
    }

    suspend fun refreshLibraries() {
        val list = kotlinx.coroutines.withContext(Dispatchers.IO) {
            CommentatorLibraryRepository(context).scan()
        }
        libraries.value = list
    }

    fun onMove(ctx: MoveContext) {
        val s = settings.value
        if (!s.commentaryEnabled || s.commentaryMode == com.fredsystems.komarochess.data.CommentaryMode.SILENT) return
        val libs = libraries.value.filter { it.installed }
        if (libs.isEmpty()) return
        val enabledIds = libs.map { it.id }
        val id = CommentarySelector.chooseCommentator(s, enabledIds, rotation) ?: return
        if (s.commentaryMode == com.fredsystems.komarochess.data.CommentaryMode.ROTATION) rotation++
        val lib = libs.firstOrNull { it.id == id } ?: return
        val selector = CommentarySelector(preferences.value)
        val clip = selector.choose(lib, ctx, recent.toList()) ?: return
        play(clip)
    }

    fun play(clip: Clip) {
        queue.playNow(QueueItem(clip.file, settings.value.commentaryVolume, clip.prefKey))
        recent.addLast(clip.key)
        while (recent.size > 6) recent.removeFirst()
        scope.launch(Dispatchers.IO) { libraryRepo.markPlayed(clip.prefKey) }
        status.value = CommentaryStatus("Speaking", clip.commentatorId, clip.label)
    }

    fun enqueue(clip: Clip) {
        queue.enqueue(QueueItem(clip.file, settings.value.commentaryVolume, clip.prefKey))
        status.value = CommentaryStatus("Queued", clip.commentatorId, clip.label)
    }

    fun stop() {
        queue.stop()
        status.value = CommentaryStatus("Silent")
    }

    fun release() = queue.release()
}
