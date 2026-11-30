package com.fredsystems.komarochess

import com.fredsystems.komarochess.audio.Clip
import com.fredsystems.komarochess.audio.ClipCategory
import com.fredsystems.komarochess.audio.ImportResult
import com.fredsystems.komarochess.audio.LibraryImportEngine
import com.fredsystems.komarochess.audio.LibrarySource
import com.fredsystems.komarochess.audio.ListLibrarySource
import com.fredsystems.komarochess.audio.SourceFile
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class LibraryImportEngineTest {
    @JvmField @Rule val tmp = TemporaryFolder()
    private var counter = 0

    private fun ogg(name: String) = ("OggS-$name-clip-data").toByteArray()

    private fun metaJson(name: String, vararg entries: Pair<String, List<String>>): ByteArray =
        JSONObject().apply {
            put("name", name)
            put("sounds", JSONObject().apply {
                entries.forEach { (key, files) -> put(key, JSONArray(files)) }
            })
        }.toString().toByteArray()

    private fun zipped(files: Map<String, ByteArray>): ByteArray = ByteArrayOutputStream().use { bos ->
        ZipOutputStream(bos).use { zip ->
            files.forEach { (path, bytes) ->
                zip.putNextEntry(ZipEntry(path))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        bos.toByteArray()
    }

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val out = mutableMapOf<String, ByteArray>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) out[entry.name] = zip.readBytes()
                entry = zip.nextEntry
            }
        }
        return out
    }

    private fun source(files: Map<String, ByteArray>) =
        ListLibrarySource("test.zip", files.map { (path, bytes) -> SourceFile(path, bytes) })

    private fun runImport(files: Map<String, ByteArray>, existing: File? = null): Pair<ImportResult, File> {
        val id = counter++
        val staging = File(tmp.root, "staging-$id")
        val installed = existing ?: File(tmp.root, "installed-$id")
        return LibraryImportEngine.import(source(files), staging, installed) to installed
    }

    private fun fullLibrary(prefix: String = "dmitlichess-master/app/ogg/"): Map<String, ByteArray> {
        val out = mutableMapOf<String, ByteArray>()
        LibraryImportEngine.KNOWN_IDS.forEach { id ->
            val base = "$prefix$id/"
            out[base + "meta.json"] = metaJson(
                "Test $id",
                "e4" to listOf("e4_1.ogg", "e4_2.ogg"),
                "check" to listOf("check_1.ogg")
            )
            listOf("e4_1.ogg", "e4_2.ogg", "check_1.ogg").forEach { out[base + it] = ogg(it) }
        }
        return out
    }

    @Test fun originalDmitlichessStructureImportsAllFourCommentators() {
        val archive = zipped(fullLibrary())
        val (result, installed) = runImport(unzip(archive))
        assertTrue(result.success)
        assertEquals(4, result.discovered.size)
        assertEquals(12, result.stats.sumOf { it.copied })
        LibraryImportEngine.KNOWN_IDS.forEach { id ->
            assertTrue(File(installed, "$id/index.json").exists())
        }
    }

    @Test fun nestedPathsAndRootPathsAreBothDetected() {
        val files = mutableMapOf<String, ByteArray>()
        files["dmitri/meta.json"] = metaJson("Dmitri", "e4" to listOf("e4_1.ogg"))
        files["dmitri/e4_1.ogg"] = ogg("e4_1")
        files["a/b/c/maurice/meta.json"] = metaJson("Maurice", "e4" to listOf("e4_1.ogg"))
        files["a/b/c/maurice/e4_1.ogg"] = ogg("e4_1")
        val (result, _) = runImport(files)
        assertTrue(result.success)
        assertEquals(2, result.discovered.size)
        assertEquals(2, result.stats.sumOf { it.copied })
    }

    @Test fun missingCommentatorFoldersAreReported() {
        val files = mutableMapOf<String, ByteArray>()
        listOf("dmitri", "maurice").forEach { id ->
            files["app/ogg/$id/meta.json"] = metaJson(id, "e4" to listOf("e4_1.ogg"))
            files["app/ogg/$id/e4_1.ogg"] = ogg("e4_1")
        }
        val (result, _) = runImport(files)
        assertTrue(result.success)
        assertEquals(2, result.discovered.size)
        assertEquals(2, result.stats.count { it.found })
        assertFalse(result.stats.first { it.id == "yasser" }.found)
    }

    @Test fun malformedMetadataDoesNotAbortOtherCommentators() {
        val files = fullLibrary().toMutableMap()
        files["dmitlichess-master/app/ogg/dmitri/meta.json"] = "{ broken json".toByteArray()
        files["dmitlichess-master/app/ogg/yasser/meta.json"] = JSONObject()
            .put("name", "Yasser")
            .put("sounds", JSONObject().put("e4", 42))
            .toString().toByteArray()
        val (result, _) = runImport(files)
        assertTrue(result.success)
        assertNotNull(result.stats.first { it.id == "dmitri" }.error)
        assertEquals(2, result.stats.filter { it.found && it.error == null }.size)
        assertEquals(6, result.stats.filter { it.found && it.error == null }.sumOf { it.copied })
    }

    @Test fun missingAudioReferencesAndInvalidFilesAreCounted() {
        val files = mutableMapOf<String, ByteArray>()
        files["app/ogg/dmitri/meta.json"] = metaJson(
            "Dmitri", "e4" to listOf("e4_1.ogg", "missing.ogg", "broken.ogg")
        )
        files["app/ogg/dmitri/e4_1.ogg"] = ogg("e4_1")
        files["app/ogg/dmitri/broken.ogg"] = "not an ogg".toByteArray()
        val (result, _) = runImport(files)
        assertTrue(result.success)
        val stats = result.stats.first { it.id == "dmitri" }
        assertEquals(1, stats.missing)
        assertEquals(1, stats.invalid)
        assertEquals(1, stats.copied)
    }

    @Test fun duplicateImportReusesFilesWithoutDuplicating() {
        val files = fullLibrary()
        val (first, installed) = runImport(files)
        assertTrue(first.success)
        val secondStaging = File(tmp.root, "staging-second")
        val second = LibraryImportEngine.import(source(files), secondStaging, installed)
        assertTrue(second.success)
        assertEquals(12, second.stats.sumOf { it.reused })
        val oggCount = installed.listFiles()?.sumOf { dir ->
            dir.listFiles()?.count { it.extension == "ogg" } ?: 0
        } ?: 0
        assertEquals(12, oggCount)
    }

    @Test fun corruptSourceFailsSafelyAndCleansStaging() {
        val broken = object : LibrarySource {
            override val displayName = "corrupt.zip"
            override fun stream(visitor: (path: String, size: Long, data: java.io.InputStream) -> Unit) {
                throw IOException("corrupt zip")
            }
        }
        val staging = File(tmp.root, "staging-broken")
        val result = LibraryImportEngine.import(broken, staging, File(tmp.root, "installed-broken"))
        assertFalse(result.success)
        assertTrue(result.message.contains("corrupt zip"))
        assertFalse(staging.exists())
    }

    @Test fun importedClipsKeepCommentatorAssociationAndArePlayableFiles() {
        val (result, installed) = runImport(fullLibrary())
        assertTrue(result.success)
        LibraryImportEngine.KNOWN_IDS.forEach { id ->
            val dir = File(installed, id)
            val clips = JSONObject(File(dir, "index.json").readText()).getJSONArray("clips")
            assertEquals(3, clips.length())
            val first = clips.getJSONObject(0)
            val clipFile = File(dir, first.getString("file"))
            assertTrue(clipFile.exists())
            assertTrue(LibraryImportEngine.isValidOgg(clipFile))
            val clip = Clip(id, first.getString("key"), first.getString("file"), clipFile, ClipCategory.MOVE)
            assertEquals(id, clip.commentatorId)
            assertEquals("$id|${clip.key}|${clip.fileName}", clip.prefKey)
        }
        assertEquals(
            fullLibrary()["dmitlichess-master/app/ogg/dmitri/meta.json"]!!.decodeToString(),
            File(installed, "dmitri/meta.json").readText()
        )
    }

    @Test fun unreferencedRecordingsAreReportedAndRemoved() {
        val files = fullLibrary().toMutableMap()
        files["dmitlichess-master/app/ogg/dmitri/extra_1.ogg"] = ogg("extra")
        val (result, installed) = runImport(files)
        assertTrue(result.success)
        assertEquals(1, result.stats.first { it.id == "dmitri" }.orphan)
        assertFalse(File(installed, "dmitri/extra_1.ogg").exists())
    }
}
