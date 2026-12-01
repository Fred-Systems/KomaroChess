package com.fredsystems.komarochess.audio

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import org.json.JSONObject
import java.io.File
import java.io.IOException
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
    val blurb: String,
    val bio: String
)

object CommentatorCatalog {
    val definitions = listOf(
        CommentatorDefinition(
            "dmitri", "Dmitri Komarov", "Grandmaster", "The legendary voice of Lichess commentary.",
            "A Bulgarian grandmaster and trainer whose warm, rapid-fire commentary made him a favourite of online chess audiences. His quick reactions and dry humour define the classic Komarov calling style."
        ),
        CommentatorDefinition(
            "maurice", "Maurice Ashley", "Grandmaster", "Energetic commentary from the chess world stage.",
            "The first Black player to earn the grandmaster title, Maurice brings decades of tournament and broadcasting experience. Expect energetic, articulate explanations and genuine excitement at decisive moments."
        ),
        CommentatorDefinition(
            "yasser", "Yasser Seirawan", "Grandmaster", "Thoughtful, witty and deeply instructive.",
            "A four-time US champion known for thoughtful, witty and deeply instructive commentary. Yasser explains plans and ideas rather than just moves, making him ideal for learning while you play."
        ),
        CommentatorDefinition(
            "zugaddict", "John Chernoff", "National Master", "ZugAddict's enthusiastic streams.",
            "A national master and streamer whose uninhibited reactions became a beloved part of online chess culture. His clips add spontaneous, humorous energy to any game."
        )
    )
    private val extras = mutableMapOf<String, CommentatorDefinition>()
    fun registerExtra(def: CommentatorDefinition) { extras[def.id] = def }
    fun clearExtras() = extras.clear()
    fun allDefinitions(): List<CommentatorDefinition> = definitions + extras.values.sortedBy { it.name }
    fun nameOf(id: String) = (definitions + extras.values).firstOrNull { it.id == id }?.name
        ?: id.replaceFirstChar { it.uppercase() }
}

data class Clip(
    val commentatorId: String,
    val key: String,
    val fileName: String,
    val file: File,
    val category: ClipCategory,
    val phrase: String? = null,
    val singleOnly: Boolean = false
) {
    val prefKey: String get() = "$commentatorId|$key|$fileName"
    val label: String get() = key.replace('_', ' ').trim().ifEmpty { fileName }
    val searchText: String get() = listOf(label, key, fileName, phrase.orEmpty(), category.label).joinToString(" ")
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
    val clipsByKey: Map<String, List<Clip>> = clips.groupBy { it.key }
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

class ZipLibrarySource(private val context: Context, private val uri: Uri) : LibrarySource {
    override val displayName: String = "ZIP archive"

    override fun stream(visitor: (path: String, size: Long, data: java.io.InputStream) -> Unit) {
        val raw = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open the selected ZIP")
        ZipInputStream(raw).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) visitor(entry.name, entry.size, zip)
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    }
}

class FolderLibrarySource(private val context: Context, private val uri: Uri) : LibrarySource {
    override val displayName: String = "Folder"

    override fun stream(visitor: (path: String, size: Long, data: java.io.InputStream) -> Unit) {
        val root = DocumentFile.fromTreeUri(context, uri) ?: throw IOException("Cannot open the selected folder")
        fun walk(doc: DocumentFile, prefix: String) {
            if (doc.isDirectory) {
                val next = if (prefix.isEmpty()) doc.name.orEmpty() else "$prefix/${doc.name.orEmpty()}"
                doc.listFiles().forEach { walk(it, next) }
            } else {
                val name = doc.name ?: return
                context.contentResolver.openInputStream(doc.uri)?.use { input ->
                    visitor(if (prefix.isEmpty()) name else "$prefix/$name", doc.length(), input)
                }
            }
        }
        root.listFiles().forEach { walk(it, "") }
    }
}

class CommentatorLibraryRepository(private val context: Context) {
    private val root = File(context.filesDir, "commentators").apply { mkdirs() }

    fun libraryDir(id: String) = File(root, id)

    fun scan(): List<CommentatorLibrary> {
        val customRepo = CustomCommentatorRepository(context)
        CommentatorCatalog.clearExtras()
        customRepo.customIds().forEach { id ->
            val name = customRepo.config(id)?.optString("name").takeUnless { it.isNullOrBlank() } ?: "Custom commentator"
            CommentatorCatalog.registerExtra(
                CommentatorDefinition(id, name, "Custom", "Your own recorded commentary", "")
            )
        }
        val ids = (LibraryImportEngine.KNOWN_IDS + customRepo.customIds() + root.listFiles()
            ?.filter { it.isDirectory }?.map { it.name }.orEmpty()).distinct()
        return ids.map { id ->
            val dir = libraryDir(id)
            val customName = customRepo.config(id)?.optString("name")?.takeIf { it.isNotBlank() }
            val clips = mutableListOf<Clip>()
            var bytes = 0L
            val index = File(dir, "index.json")
            if (index.exists()) {
                runCatching {
                    val obj = JSONObject(index.readText())
                    val arr = obj.optJSONArray("clips") ?: return@runCatching
                    for (i in 0 until arr.length()) {
                        val c = arr.optJSONObject(i) ?: continue
                        val fileName = c.optString("file")
                        val file = File(dir, fileName)
                        if (fileName.isBlank() || !file.exists()) continue
                        val key = c.optString("key")
                        val category = runCatching { ClipCategory.valueOf(c.optString("category")) }
                            .getOrDefault(ClipCategorizer.categorize(key))
                        clips += Clip(
                            id, key, fileName, file, category,
                            phrase = c.optString("phrase").takeIf { it.isNotBlank() },
                            singleOnly = c.optBoolean("single", false)
                        )
                        bytes += file.length()
                    }
                }
            }
            if (clips.isEmpty()) {
                val meta = File(dir, "meta.json")
                if (meta.exists()) {
                    runCatching {
                        val obj = JSONObject(meta.readText())
                        val sounds = obj.optJSONObject("sounds") ?: JSONObject()
                        sounds.keys().forEach { key ->
                            val arr = sounds.optJSONArray(key) ?: return@forEach
                            for (i in 0 until arr.length()) {
                                val name = arr.optString(i)
                                val file = File(dir, name)
                                if (name.isBlank() || !file.exists()) return@forEach
                                bytes += file.length()
                                clips += Clip(id, key, name, file, ClipCategorizer.categorize(key))
                            }
                        }
                    }
                }
            }
            CommentatorLibrary(
                id = id,
                name = customName ?: CommentatorCatalog.nameOf(id),
                clips = clips.sortedBy { it.key },
                installed = dir.exists() && clips.isNotEmpty(),
                bytes = bytes
            )
        }
    }

    fun totalBytes() = scan().sumOf { it.bytes }

    fun removeLibrary(id: String) {
        libraryDir(id).deleteRecursively()
    }

    fun cleanupStaleImports() {
        context.filesDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("commentators-staging-") || file.name.startsWith("commentators-backup-")) {
                file.deleteRecursively()
            }
        }
    }

    fun zipSource(uri: Uri) = ZipLibrarySource(context, uri)

    fun folderSource(uri: Uri) = FolderLibrarySource(context, uri)

    fun importLibrary(source: LibrarySource, onProgress: (ImportProgress) -> Unit = {}): ImportResult {
        cleanupStaleImports()
        val staging = File(context.filesDir, "commentators-staging-${System.currentTimeMillis()}")
        return LibraryImportEngine.import(source, staging, root, onProgress)
    }

    fun importZip(uri: Uri, onProgress: (String) -> Unit = {}): Int {
        val result = importLibrary(zipSource(uri)) { onProgress(it.message) }
        return if (result.success) result.stats.sumOf { it.copied } else 0
    }

    fun importFolder(uri: Uri, onProgress: (String) -> Unit = {}): Int {
        val result = importLibrary(folderSource(uri)) { onProgress(it.message) }
        return if (result.success) result.stats.sumOf { it.copied } else 0
    }
}
