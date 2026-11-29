package com.fredsystems.komarochess.audio

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipInputStream

enum class ClipCategory(val label: String) {
    OPENING("Opening"), MOVE("Move"), CAPTURE("Capture"), CHECK("Check"),
    CHECKMATE("Checkmate"), CASTLING("Castling"), TACTICS("Tactics"),
    DEFENSE("Defense"), ENDGAME("Endgame"), AMBIENCE("Ambience"),
    GAME_EVENT("Game events"), OTHER("Other")
}

data class CommentatorDefinition(
    val id: String,
    val name: String,
    val title: String,
    val blurb: String
)

object CommentatorCatalog {
    val definitions = listOf(
        CommentatorDefinition("dmitri", "Dmitri Komarov", "Grandmaster", "The legendary voice of Lichess commentary."),
        CommentatorDefinition("maurice", "Maurice Ashley", "Grandmaster", "Energetic commentary from the chess world stage."),
        CommentatorDefinition("yasser", "Yasser Seirawan", "Grandmaster", "Thoughtful, witty and deeply instructive."),
        CommentatorDefinition("zugaddict", "John Chernoff", "National Master", "ZugAddict's enthusiastic streams.")
    )
    fun nameOf(id: String) = definitions.firstOrNull { it.id == id }?.name ?: id.replaceFirstChar { it.uppercase() }
}

data class Clip(
    val commentatorId: String,
    val key: String,
    val fileName: String,
    val file: File,
    val category: ClipCategory
) {
    val prefKey: String get() = "$commentatorId|$key|$fileName"
    val label: String get() = key.replace('_', ' ').trim().ifEmpty { fileName }
}

data class CommentatorLibrary(
    val id: String,
    val name: String,
    val clips: List<Clip>,
    val installed: Boolean,
    val bytes: Long
) {
    val count get() = clips.size
    val categories get() = clips.map { it.category }.distinct().sortedBy { it.ordinal }
}

object ClipCategorizer {
    fun categorize(key: String): ClipCategory = when {
        key == "checkmate" -> ClipCategory.CHECKMATE
        key == "check" -> ClipCategory.CHECK
        key == "O-O" || key == "O-O-O" -> ClipCategory.CASTLING
        key in setOf("start", "signoff", "resign", "draw", "stalemate", "flag") -> ClipCategory.GAME_EVENT
        key in setOf("fill", "misc", "long", "name", "x") -> ClipCategory.AMBIENCE
        key == "bad" || key == "shitty" -> ClipCategory.TACTICS
        key.contains('x') -> ClipCategory.CAPTURE
        key.matches(Regex("[KQRBN]?[a-h][1-8]")) -> ClipCategory.MOVE
        key.length == 1 && key[0] in 'a'..'h' -> ClipCategory.MOVE
        else -> ClipCategory.OTHER
    }
}

class CommentatorLibraryRepository(private val context: Context) {
    private val root = File(context.filesDir, "commentators").apply { mkdirs() }

    fun libraryDir(id: String) = File(root, id)

    fun scan(): List<CommentatorLibrary> {
        val ids = (listOf("dmitri", "maurice", "yasser", "zugaddict") + root.listFiles()
            ?.filter { it.isDirectory }?.map { it.name }.orEmpty()).distinct()
        return ids.map { id ->
            val dir = libraryDir(id)
            val meta = File(dir, "meta.json")
            val clips = mutableListOf<Clip>()
            var bytes = 0L
            if (meta.exists()) {
                runCatching {
                    val obj = JSONObject(meta.readText())
                    val sounds = obj.optJSONObject("sounds") ?: JSONObject()
                    sounds.keys().forEach { key ->
                        val arr = sounds.optJSONArray(key) ?: return@forEach
                        for (i in 0 until arr.length()) {
                            val name = arr.optString(i)
                            val file = File(dir, name)
                            if (file.exists()) {
                                bytes += file.length()
                                clips += Clip(id, key, name, file, ClipCategorizer.categorize(key))
                            }
                        }
                    }
                }
            }
            if (dir.exists() && !meta.exists()) {
                dir.listFiles()?.filter { it.extension == "ogg" }?.forEach {
                    bytes += it.length()
                    clips += Clip(id, it.nameWithoutExtension, it.name, it, ClipCategorizer.categorize(it.nameWithoutExtension))
                }
            }
            CommentatorLibrary(
                id = id,
                name = CommentatorCatalog.nameOf(id),
                clips = clips.sortedBy { it.key },
                installed = clips.isNotEmpty(),
                bytes = bytes
            )
        }
    }

    fun totalBytes() = scan().sumOf { it.bytes }

    fun removeLibrary(id: String) {
        libraryDir(id).deleteRecursively()
    }

    fun importZip(uri: Uri, onProgress: (String) -> Unit = {}): Int {
        var count = 0
        val buffer = ByteArray(64 * 1024)
        context.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(raw).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val parts = entry.name.split('/').filter { it.isNotBlank() }
                        if (parts.size >= 2 && (parts.last().endsWith(".ogg") || parts.last() == "meta.json")) {
                            val safe = parts.map { File(it).name }
                            val dir = libraryDir(safe[0])
                            dir.mkdirs()
                            val out = File(dir, safe.last())
                            out.outputStream().use { o ->
                                var n: Int
                                while (zip.read(buffer).also { n = it } > 0) o.write(buffer, 0, n)
                            }
                            count++
                            if (count % 100 == 0) onProgress("Imported $count files")
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }
        return count
    }

    fun importFolder(uri: Uri, onProgress: (String) -> Unit = {}): Int {
        val rootDoc = DocumentFile.fromTreeUri(context, uri) ?: return 0
        var count = 0
        fun walk(doc: DocumentFile, id: String?) {
            if (doc.isDirectory) {
                val nextId = id ?: doc.name
                doc.listFiles().forEach { walk(it, nextId) }
            } else if ((doc.name?.endsWith(".ogg") == true || doc.name == "meta.json") && id != null) {
                val dir = libraryDir(File(id).name)
                dir.mkdirs()
                val out = File(dir, File(doc.name ?: "clip.ogg").name)
                context.contentResolver.openInputStream(doc.uri)?.use { input ->
                    out.outputStream().use { input.copyTo(it) }
                }
                count++
                if (count % 100 == 0) onProgress("Imported $count files")
            }
        }
        rootDoc.listFiles().forEach { walk(it, null) }
        return count
    }
}
