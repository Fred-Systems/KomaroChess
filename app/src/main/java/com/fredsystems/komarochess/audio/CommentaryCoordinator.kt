package com.fredsystems.komarochess.audio

import android.content.Context
import com.fredsystems.komarochess.data.AppSettings
import com.fredsystems.komarochess.data.ClipPreference
import com.fredsystems.komarochess.data.CommentaryQueueMode
import com.fredsystems.komarochess.data.LibraryRepository
import com.fredsystems.komarochess.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.launch
import kotlin.coroutines.resume

data class CommentaryStatus(
    val text: String = "Silent",
    val commentator: String = "",
    val clipLabel: String = "",
    val clipPath: String = "",
    val playing: Boolean = false
)

class CommentaryCoordinator(
    val context: Context,
    private val settingsRepo: SettingsRepository,
    private val libraryRepo: LibraryRepository
) {
    val libraries = MutableStateFlow<List<CommentatorLibrary>>(emptyList())
    val preferences = MutableStateFlow<Map<String, ClipPreference>>(emptyMap())
    val settings = MutableStateFlow(AppSettings())
    val status = MutableStateFlow(CommentaryStatus())
    val log = MutableStateFlow<List<CommentaryLogEntry>>(emptyList())
    val queue = AudioQueueController(context) { key ->
        status.value = CommentaryStatus()
        if (key != null) scope.launch(Dispatchers.IO) { libraryRepo.markPlayed(key) }
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val recent = ArrayDeque<String>()
    private var rotation = 0

    init {
        scope.launch { settingsRepo.settings.collect { settings.value = it; queue.mode = it.commentaryQueueMode } }
        scope.launch { libraryRepo.preferences.collect { list -> preferences.value = list.associateBy { it.clipKey } } }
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
        if (!s.commentaryEnabled || s.commentaryMode == com.fredsystems.komarochess.data.CommentaryMode.SILENT ||
            s.audioMode == com.fredsystems.komarochess.data.AudioMode.MOVES_ONLY ||
            s.audioMode == com.fredsystems.komarochess.data.AudioMode.SILENT
        ) return
        val libs = libraries.value.filter { it.installed }
        if (libs.isEmpty()) return
        val enabledIds = libs.map { it.id }
        val id = CommentarySelector.chooseCommentator(s, enabledIds, rotation) ?: return
        if (s.commentaryMode == com.fredsystems.komarochess.data.CommentaryMode.ROTATION) rotation++
        val lib = libs.firstOrNull { it.id == id } ?: return
        val clip = CommentarySelector(preferences.value).choose(lib, ctx, recent.toList()) ?: return
        log.value = log.value + CommentaryLogEntry(
            ply = ctx.ply, san = ctx.san, commentatorId = clip.commentatorId,
            label = clip.label, clip = clip, fenBefore = ctx.fenBefore, fenAfter = ctx.fenAfter
        )
        enqueue(clip)
    }

    fun play(clip: Clip) {
        queue.playNow(QueueItem(clip.file, settings.value.commentaryVolume, clip.prefKey))
        remember(clip)
        status.value = CommentaryStatus("Speaking", clip.commentatorId, clip.label, clip.file.absolutePath, true)
    }

    fun enqueue(clip: Clip) {
        queue.enqueue(QueueItem(clip.file, settings.value.commentaryVolume, clip.prefKey))
        remember(clip)
        status.value = CommentaryStatus("Queued", clip.commentatorId, clip.label, clip.file.absolutePath, false)
    }

    private fun remember(clip: Clip) {
        recent.addLast(clip.key)
        while (recent.size > 6) recent.removeFirst()
        scope.launch(Dispatchers.IO) { libraryRepo.markPlayed(clip.prefKey) }
    }

    suspend fun playAndWait(clip: Clip) = suspendCancellableCoroutine<Unit> { cont ->
        queue.playNow(QueueItem(clip.file, settings.value.commentaryVolume, clip.prefKey)) {
            if (cont.isActive) cont.resume(Unit)
        }
        status.value = CommentaryStatus("Speaking", clip.commentatorId, clip.label, clip.file.absolutePath, true)
    }

    fun clearLog() { log.value = emptyList() }

    fun stop() {
        queue.stop()
        status.value = CommentaryStatus()
    }

    fun release() = queue.release()
}
