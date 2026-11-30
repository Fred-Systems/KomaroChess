package com.fredsystems.komarochess.updater

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tag: String,
    val version: String,
    val notes: String,
    val apkUrl: String?,
    val sizeBytes: Long
)

object UpdateChecker {
    const val LATEST_URL = "https://api.github.com/repos/Fred-Systems/KomaroChess/releases/latest"

    fun fetchLatest(): ReleaseInfo {
        val connection = URL(LATEST_URL).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 15_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "KomaroChess-Android")
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                error("Update server returned ${connection.responseCode}")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return parse(body)
        } finally {
            connection.disconnect()
        }
    }

    fun parse(json: String): ReleaseInfo {
        val obj = JSONObject(json)
        val tag = obj.optString("tag_name").ifBlank { error("Release has no tag") }
        val assets = obj.optJSONArray("assets")
        var url: String? = null
        var size = 0L
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name")
                if (name.endsWith(".apk", true)) {
                    url = asset.optString("browser_download_url").takeIf { it.isNotBlank() }
                    size = asset.optLong("size")
                    break
                }
            }
        }
        return ReleaseInfo(
            tag = tag,
            version = tag.trimStart('v', 'V'),
            notes = obj.optString("body").ifBlank { "No release notes provided." },
            apkUrl = url,
            sizeBytes = size
        )
    }

    fun isNewer(current: String, latest: String): Boolean {
        val a = parts(current)
        val b = parts(latest)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (y > x) return true
            if (y < x) return false
        }
        return false
    }

    private fun parts(version: String): List<Int> = Regex("\\d+")
        .findAll(version.trimStart('v', 'V').substringBefore('-'))
        .map { it.value.toIntOrNull() ?: 0 }
        .toList()
}

object UpdateInstaller {
    fun download(url: String, target: File, onProgress: (Float) -> Unit): File {
        target.parentFile?.mkdirs()
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 20_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("User-Agent", "KomaroChess-Android")
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                error("Download failed with HTTP ${connection.responseCode}")
            }
            val total = connection.contentLengthLong
            val buffer = ByteArray(64 * 1024)
            var received = 0L
            connection.inputStream.use { input ->
                target.outputStream().use { out ->
                    var n: Int
                    while (input.read(buffer).also { n = it } > 0) {
                        out.write(buffer, 0, n)
                        received += n
                        if (total > 0) onProgress((received.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
            if (target.length() < 1024) error("Downloaded file is too small to be an APK")
            return target
        } catch (e: Exception) {
            target.delete()
            throw e
        } finally {
            connection.disconnect()
        }
    }

    fun installIntent(context: Context, apk: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
