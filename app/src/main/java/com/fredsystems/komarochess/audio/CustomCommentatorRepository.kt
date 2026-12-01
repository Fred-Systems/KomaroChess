package com.fredsystems.komarochess.audio

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class CustomCategory(val key: String, val label: String)

object CustomCategories {
    val all = listOf(
        CustomCategory("move", "Ordinary move"),
        CustomCategory("excellent", "Excellent move"),
        CustomCategory("mistake", "Mistake"),
        CustomCategory("blunder", "Blunder"),
        CustomCategory("brilliant", "Brilliant move"),
        CustomCategory("x", "Capture"),
        CustomCategory("exchange", "Exchange"),
        CustomCategory("check", "Check"),
        CustomCategory("checkmate", "Checkmate"),
        CustomCategory("O-O", "Castling"),
        CustomCategory("opening", "Opening"),
        CustomCategory("defense", "Defensive move"),
        CustomCategory("endgame", "Endgame"),
        CustomCategory("funny", "Funny or unusual"),
        CustomCategory("misc", "Random filler")
    )
}

class CustomCommentatorRepository(val context: Context) {
    private val root = File(context.filesDir, "commentators").apply { mkdirs() }

    fun create(name: String): String {
        val id = "custom_${System.currentTimeMillis()}"
        File(root, id).mkdirs()
        val config = JSONObject().apply {
            put("name", name)
            put("custom", true)
            put("portrait", "")
            val cats = JSONObject()
            CustomCategories.all.forEach { cats.put(it.key, true) }
            put("variety", cats)
        }
        File(File(root, id), "config.json").writeText(config.toString())
        File(File(root, id), "meta.json").writeText(JSONObject().put("sounds", JSONObject()).toString())
        return id
    }

    fun dir(id: String) = File(root, id)

    fun config(id: String): JSONObject? = runCatching {
        JSONObject(File(dir(id), "config.json").readText())
    }.getOrNull()

    fun savePortrait(id: String, uri: Uri) {
        val target = File(dir(id), "portrait.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { input.copyTo(it) }
        }
        runCatching {
            val c = config(id) ?: return@runCatching
            c.put("portrait", "portrait.jpg")
            File(dir(id), "config.json").writeText(c.toString())
        }
    }

    fun recordingFile(id: String, key: String): File {
        val dir = dir(id)
        dir.mkdirs()
        var n = 1
        while (File(dir, "${key}_${n}.3gp").exists()) n++
        return File(dir, "${key}_${n}.3gp")
    }

    fun finishRecording(id: String, key: String, file: File) {
        val metaFile = File(dir(id), "meta.json")
        val meta = runCatching { JSONObject(metaFile.readText()) }.getOrDefault(JSONObject())
        val sounds = meta.optJSONObject("sounds") ?: JSONObject()
        val arr = sounds.optJSONArray(key) ?: JSONArray()
        arr.put(file.name)
        sounds.put(key, arr)
        meta.put("sounds", sounds)
        metaFile.writeText(meta.toString())
        reindex(id)
    }

    fun setVariety(id: String, key: String, enabled: Boolean) {
        val c = config(id) ?: return
        val variety = c.optJSONObject("variety") ?: JSONObject().apply { c.put("variety", this) }
        variety.put(key, enabled)
        File(dir(id), "config.json").writeText(c.toString())
        reindex(id)
    }

    fun deleteClip(id: String, key: String, fileName: String) {
        File(dir(id), fileName).delete()
        val metaFile = File(dir(id), "meta.json")
        val meta = runCatching { JSONObject(metaFile.readText()) }.getOrDefault(JSONObject())
        val sounds = meta.optJSONObject("sounds") ?: return
        val arr = sounds.optJSONArray(key) ?: return
        val updated = JSONArray()
        for (i in 0 until arr.length()) {
            val name = arr.optString(i)
            if (name != fileName) updated.put(name)
        }
        if (updated.length() == 0) sounds.remove(key) else sounds.put(key, updated)
        meta.put("sounds", sounds)
        metaFile.writeText(meta.toString())
        reindex(id)
    }

    fun reindex(id: String) {
        val dir = dir(id)
        val meta = runCatching { JSONObject(File(dir, "meta.json").readText()) }.getOrNull() ?: return
        val config = config(id)
        val sounds = meta.optJSONObject("sounds") ?: JSONObject()
        val clips = JSONArray()
        sounds.keys().forEach { key ->
            val arr = sounds.optJSONArray(key) ?: return@forEach
            val single = config?.optJSONObject("variety")?.optBoolean(key, true) == false
            for (i in 0 until arr.length()) {
                val name = arr.optString(i)
                val file = File(dir, name)
                if (!file.exists()) continue
                clips.put(JSONObject().apply {
                    put("key", key)
                    put("file", name)
                    put("single", single)
                })
            }
        }
        JSONObject().apply {
            put("id", id)
            put("name", config?.optString("name").orEmpty())
            put("clips", clips)
        }.let { File(dir, "index.json").writeText(it.toString()) }
    }

    fun customIds() = root.listFiles()?.filter {
        it.isDirectory && File(it, "config.json").exists()
    }?.map { it.name }.orEmpty()

    fun remove(id: String) = dir(id).deleteRecursively()
}
