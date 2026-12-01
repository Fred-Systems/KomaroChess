package com.fredsystems.komarochess.audio

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object CommentaryLogStore {
    fun save(context: android.content.Context, gameId: Long, entries: List<CommentaryLogEntry>) {
        val dir = File(context.filesDir, "game-commentary").apply { mkdirs() }
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("ply", e.ply)
                put("san", e.san)
                put("commentatorId", e.commentatorId)
                put("label", e.label)
                put("file", e.clip.file.absolutePath)
                put("key", e.clip.key)
                put("fileName", e.clip.fileName)
                put("fenBefore", e.fenBefore)
                put("fenAfter", e.fenAfter)
            })
        }
        File(dir, "$gameId.json").writeText(JSONObject().put("entries", arr).toString())
    }

    fun load(context: android.content.Context, gameId: Long): List<CommentaryLogEntry> {
        val file = File(File(context.filesDir, "game-commentary"), "$gameId.json")
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONObject(file.readText()).optJSONArray("entries") ?: return emptyList()
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val path = o.optString("file")
                val f = File(path)
                if (!f.exists()) return@mapNotNull null
                val id = o.optString("commentatorId")
                val key = o.optString("key")
                val name = o.optString("fileName")
                CommentaryLogEntry(
                    ply = o.optInt("ply"),
                    san = o.optString("san"),
                    commentatorId = id,
                    label = o.optString("label"),
                    clip = Clip(id, key, name, f, ClipCategorizer.categorize(key)),
                    fenBefore = o.optString("fenBefore"),
                    fenAfter = o.optString("fenAfter")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun delete(context: android.content.Context, gameId: Long) {
        File(File(context.filesDir, "game-commentary"), "$gameId.json").delete()
    }
}
