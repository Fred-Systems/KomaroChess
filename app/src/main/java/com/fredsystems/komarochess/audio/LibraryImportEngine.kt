package com.fredsystems.komarochess.audio

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import kotlin.math.max

/**
 * A source of library files. Implementations stream one entry at a time so the
 * audio library is never loaded into memory as a whole.
 */
interface LibrarySource {
    val displayName: String
    fun stream(visitor: (path: String, size: Long, data: InputStream) -> Unit)
}

class ListLibrarySource(
    override val displayName: String,
    private val files: List<SourceFile>
) : LibrarySource {
    override fun stream(visitor: (path: String, size: Long, data: InputStream) -> Unit) {
        files.forEach { visitor(it.path, it.bytes.size.toLong(), it.bytes.inputStream()) }
    }
}

data class SourceFile(val path: String, val bytes: ByteArray)

data class CommentatorImportStats(
    val id: String,
    val found: Boolean = false,
    val metadataEntries: Int = 0,
    val copied: Int = 0,
    val reused: Int = 0,
    val missing: Int = 0,
    val invalid: Int = 0,
    val orphan: Int = 0,
    val bytes: Long = 0L,
    val error: String? = null
)

data class ImportProgress(
    val phase: String = "",
    val commentatorId: String? = null,
    val processed: Int = 0,
    val successful: Int = 0,
    val failed: Int = 0,
    val total: Int = 0,
    val message: String = ""
)

data class ImportResult(
    val success: Boolean,
    val stats: List<CommentatorImportStats>,
    val message: String,
    val totalBytes: Long = 0L,
    val discovered: List<String> = emptyList()
)

data class ParsedClip(val key: String, val fileName: String, val phrase: String? = null)

/**
 * Platform-independent importer. Files are written to [staging] first; the
 * currently installed library at [installed] is only replaced after the new
 * library has been validated.
 */
object LibraryImportEngine {
    val KNOWN_IDS = listOf("dmitri", "maurice", "yasser", "zugaddict")

    private val nameHints = listOf(
        "dmitri" to listOf("komarov", "dimitri", "dmitri"),
        "maurice" to listOf("ashley"),
        "yasser" to listOf("seirawan"),
        "zugaddict" to listOf("chernoff", "zugaddict")
    )

    fun inferIdFromMetaName(name: String): String? {
        val lower = name.lowercase()
        return nameHints.firstOrNull { (_, hints) -> hints.any { lower.contains(it) } }?.first
    }

    private fun safeSegment(value: String): String = File(value.replace('\\', '/')).name

    private fun detectId(path: String): String? {
        val parts = path.split('/').map { safeSegment(it) }.filter { it.isNotBlank() }
        return parts.firstOrNull { it.lowercase() in KNOWN_IDS }
    }

    fun import(
        source: LibrarySource,
        staging: File,
        installed: File,
        onProgress: (ImportProgress) -> Unit = {}
    ): ImportResult {
        if (staging.exists()) staging.deleteRecursively()
        if (!staging.mkdirs()) return ImportResult(false, emptyList(), "Cannot create staging directory")

        val written = mutableMapOf<String, MutableSet<String>>()
        val reusedByCommentator = mutableMapOf<String, Int>()
        val invalidFiles = mutableSetOf<String>()
        val discovered = mutableSetOf<String>()
        var totalBytes = 0L
        var processed = 0
        var failures = 0

        try {
            source.stream { path, size, data ->
                val id = detectId(path)
                if (id == null) return@stream
                val fileName = safeSegment(path)
                if (fileName != "meta.json" && !fileName.endsWith(".ogg", true)) return@stream
                discovered += id
                if (totalBytes + size > staging.usableSpace * 0.9) {
                    throw java.io.IOException("Not enough free storage space to import the library")
                }
                val dir = File(staging, id).apply { mkdirs() }
                val existing = File(File(installed, id), fileName)

                if (fileName.endsWith(".ogg", true) && existing.exists() &&
                    existing.length() == size && isValidOgg(existing)
                ) {
                    val target = File(dir, fileName)
                    if (hardLink(existing, target) || runCatching { existing.copyTo(target, true); true }.getOrDefault(false)) {
                        written.getOrPut(id) { mutableSetOf() } += fileName
                        reusedByCommentator[id] = (reusedByCommentator[id] ?: 0) + 1
                        totalBytes += size
                        processed++
                        onProgress(ImportProgress("Reusing", id, processed, processed, failures, 0, fileName))
                        return@stream
                    }
                }

                val target = File(dir, fileName)
                val header = ByteArray(4)
                var read = 0
                target.outputStream().use { out ->
                    val buffer = ByteArray(32 * 1024)
                    var n: Int
                    while (data.read(buffer).also { n = it } > 0) {
                        if (read < 4) {
                            val take = minOf(4 - read, n)
                            System.arraycopy(buffer, 0, header, read, take)
                            read += take
                        }
                        out.write(buffer, 0, n)
                    }
                }

                val valid = if (fileName == "meta.json") {
                    runCatching { JSONObject(target.readText()); true }.getOrDefault(false)
                } else {
                    read >= 4 && header.copyOf(4).contentEquals(byteArrayOf(0x4f, 0x67, 0x67, 0x53))
                }
                if (!valid) {
                    target.delete()
                    invalidFiles += fileName
                    failures++
                    onProgress(ImportProgress("Invalid file", id, processed + 1, processed, failures, 0, fileName))
                    return@stream
                }

                written.getOrPut(id) { mutableSetOf() } += fileName
                totalBytes += target.length()
                processed++
                if (processed % 100 == 0) {
                    onProgress(ImportProgress("Importing", id, processed, processed - failures, failures, 0, fileName))
                }
            }
        } catch (e: Exception) {
            staging.deleteRecursively()
            return ImportResult(false, emptyList(), "Import failed: ${e.message ?: e.javaClass.simpleName}")
        }

        val ids = (KNOWN_IDS + (discovered - KNOWN_IDS).sorted()).distinct()
        val stats = mutableListOf<CommentatorImportStats>()
        var anyValid = false

        ids.forEach { id ->
            val dir = File(staging, id)
            if (!dir.exists()) {
                stats += CommentatorImportStats(id)
                return@forEach
            }
            val metaFile = File(dir, "meta.json")
            val parsed = parseMeta(metaFile)
            if (parsed.error != null) {
                stats += CommentatorImportStats(
                    id = id, found = true, metadataEntries = 0, copied = processed,
                    error = parsed.error
                )
                return@forEach
            }

            val refs = parsed.clips.distinctBy { it.key to it.fileName }
            val available = written[id].orEmpty()
            var missing = 0
            var invalid = 0
            val indexed = mutableListOf<ParsedClip>()
            refs.forEach { clip ->
                val file = File(dir, safeSegment(clip.fileName))
                if (clip.fileName !in available || !file.exists()) {
                    if (clip.fileName in invalidFiles) invalid++ else missing++
                } else if (!isValidOgg(file)) {
                    invalid++
                    file.delete()
                } else {
                    indexed += clip
                }
            }
            val referenced = refs.map { safeSegment(it.fileName) }.toSet()
            val orphans = (available - referenced).filter { it.endsWith(".ogg", true) }
            orphans.forEach { File(dir, it).delete() }
            if (indexed.isNotEmpty()) anyValid = true

            val index = JSONObject().apply {
                put("id", id)
                put("name", parsed.name.orEmpty())
                put("metadataEntries", refs.size)
                val arr = JSONArray()
                indexed.forEach { c ->
                    arr.put(JSONObject().apply {
                        put("key", c.key)
                        put("file", c.fileName)
                        if (c.phrase != null) put("phrase", c.phrase)
                        put("category", ClipCategorizer.categorize(c.key).name)
                    })
                }
                put("clips", arr)
            }
            File(dir, "index.json").writeText(index.toString())
            stats += CommentatorImportStats(
                id = id,
                found = true,
                metadataEntries = refs.size,
                copied = indexed.size,
                reused = reusedByCommentator[id] ?: 0,
                missing = missing,
                invalid = invalid,
                orphan = orphans.size,
                bytes = dir.listFiles()?.sumOf { it.length() } ?: 0L
            )
            onProgress(ImportProgress("Indexed", id, indexed.size, indexed.size, missing + invalid, refs.size))
        }

        if (!anyValid) {
            staging.deleteRecursively()
            return ImportResult(false, stats, "No playable recordings found in the selected library", 0L,
                stats.filter { it.found }.map { it.id })
        }

        val ok = activate(staging, installed)
        val message = if (ok) {
            "Imported ${stats.sumOf { it.copied }} recordings across ${stats.count { it.found }} commentators"
        } else {
            staging.deleteRecursively()
            "Could not activate the imported library; the previous library was kept"
        }
        return ImportResult(ok, stats, message, totalBytes, stats.filter { it.found }.map { it.id })
    }

    private fun hardLink(source: File, target: File): Boolean = runCatching {
        java.nio.file.Files.createLink(target.toPath(), source.toPath())
        true
    }.getOrDefault(false)

    fun isValidOgg(file: File): Boolean {
        if (!file.exists() || file.length() < 8) return false
        file.inputStream().use { input -> return input.read() == 0x4f && input.read() == 0x67 && input.read() == 0x67 && input.read() == 0x53 }
    }

    private data class MetaParse(val name: String?, val clips: List<ParsedClip>, val error: String?)

    private fun parseMeta(file: File): MetaParse {
        if (!file.exists()) return MetaParse(null, emptyList(), "meta.json is missing")
        val obj = runCatching { JSONObject(file.readText()) }
            .getOrElse { return MetaParse(null, emptyList(), "Malformed meta.json: ${it.message ?: "invalid JSON"}") }
        val name = obj.optString("name").takeIf { it.isNotBlank() }
        val sounds = obj.opt("sounds") ?: return MetaParse(name, emptyList(), "meta.json has no sounds map")
        val clips = mutableListOf<ParsedClip>()

        fun addValue(key: String, value: Any?) {
            when (value) {
                is String -> if (value.isNotBlank()) clips += ParsedClip(key, value)
                is JSONArray -> for (i in 0 until value.length()) addValue(key, value.opt(i))
                is JSONObject -> {
                    val fileName = listOf("file", "filename", "name", "path")
                        .firstNotNullOfOrNull { value.optString(it).takeIf { s -> s.isNotBlank() } }
                    if (fileName != null) {
                        val phrase = listOf("phrase", "transcription", "text", "label")
                            .firstNotNullOfOrNull { value.optString(it).takeIf { s -> s.isNotBlank() } }
                        clips += ParsedClip(key, fileName, phrase)
                    }
                }
            }
        }

        when (sounds) {
            is JSONObject -> sounds.keys().forEach { key -> addValue(key, sounds.opt(key)) }
            is JSONArray -> for (i in 0 until sounds.length()) {
                val entry = sounds.opt(i)
                if (entry is JSONObject) {
                    val key = listOf("key", "name", "notation").firstNotNullOfOrNull {
                        entry.optString(it).takeIf { s -> s.isNotBlank() }
                    }
                    if (key != null) addValue(key, entry.opt("files") ?: entry.opt("file") ?: entry.opt("clips"))
                }
            }
            else -> return MetaParse(name, emptyList(), "Unsupported sounds format")
        }
        if (clips.isEmpty()) return MetaParse(name, emptyList(), "No clip references in meta.json")
        return MetaParse(name, clips, null)
    }

    /**
     * Swaps a validated staging library into place. The old library is kept as
     * a backup until the rename succeeds, so a failed swap never loses data.
     */
    fun activate(staging: File, installed: File): Boolean {
        val parent = installed.parentFile ?: return false
        val backup = File(parent, "commentators-backup-${System.currentTimeMillis()}")
        if (installed.exists() && !installed.renameTo(backup)) return false
        if (!staging.renameTo(installed)) {
            if (backup.exists()) backup.renameTo(installed)
            return false
        }
        if (backup.exists()) backup.deleteRecursively()
        return true
    }

    fun freeSpaceNeeded(source: LibrarySource): Long {
        var bytes = 0L
        source.stream { _, size, _ -> bytes += maxOf(0L, size) }
        return bytes
    }
}
