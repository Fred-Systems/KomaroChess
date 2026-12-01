package com.fredsystems.komarochess.audio

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File

data class SoundPack(val id: String, val label: String, val note: String)

object SoundPacks {
    val all = listOf(
        SoundPack("classic", "Classic", "Original KomaroChess clicks"),
        SoundPack("aetheris", "Aetheris-style", "Bright, quick Aetheris-like clicks"),
        SoundPack("wood", "Wood", "Deep wooden piece knocks"),
        SoundPack("digital", "Digital", "Crisp electronic tones"),
        SoundPack("soft", "Soft", "Quiet, subtle taps"),
        SoundPack("lichess_user", "Lichess standard (imported)", "Use your legally obtained Lichess sounds")
    )
    fun label(id: String) = all.firstOrNull { it.id == id }?.label ?: id
}

class SoundPackRepository(private val context: Context) {
    val userDir = File(context.filesDir, "soundpacks/lichess-standard").apply { mkdirs() }

    fun isUserPackInstalled(): Boolean =
        File(userDir, "Move.mp3").exists() && File(userDir, "Capture.mp3").exists()

    fun importFolder(uri: Uri): Int {
        val root = DocumentFile.fromTreeUri(context, uri) ?: return 0
        var count = 0
        fun walk(doc: DocumentFile) {
            if (doc.isDirectory) doc.listFiles().forEach { walk(it) }
            else {
                val name = doc.name ?: return
                if (name.equals("Move.mp3", true) || name.equals("Capture.mp3", true) ||
                    name.equals("Check.mp3", true) || name.equals("move.wav", true) ||
                    name.equals("capture.wav", true) || name.equals("check.wav", true)
                ) {
                    val target = File(userDir, name.lowercase())
                    context.contentResolver.openInputStream(doc.uri)?.use { input ->
                        target.outputStream().use { input.copyTo(it) }
                    }
                    count++
                }
            }
        }
        root.listFiles().forEach { walk(it) }
        return count
    }

    fun removeUserPack() = userDir.deleteRecursively()
}
