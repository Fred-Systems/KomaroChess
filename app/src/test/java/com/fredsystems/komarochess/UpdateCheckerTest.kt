package com.fredsystems.komarochess

import com.fredsystems.komarochess.updater.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    private val releaseJson = """
        {
          "tag_name": "v1.1.2",
          "body": "Bug fixes",
          "assets": [
            { "name": "source.tar.gz", "browser_download_url": "https://example.com/source.tar.gz", "size": 10 },
            { "name": "KomaroChess-v1.1.2.apk", "browser_download_url": "https://example.com/app.apk", "size": 12345 }
          ]
        }
    """.trimIndent()

    @Test fun parsesLatestRelease() {
        val info = UpdateChecker.parse(releaseJson)
        assertEquals("v1.1.2", info.tag)
        assertEquals("1.1.2", info.version)
        assertEquals("Bug fixes", info.notes)
        assertEquals("https://example.com/app.apk", info.apkUrl)
        assertEquals(12345L, info.sizeBytes)
    }

    @Test fun handlesReleaseWithoutApk() {
        val info = UpdateChecker.parse("""{"tag_name":"v2.0.0","body":"","assets":[]}""")
        assertEquals(null, info.apkUrl)
    }

    @Test fun comparesVersionsNumerically() {
        assertFalse(UpdateChecker.isNewer("1.1.1", "1.1.1"))
        assertTrue(UpdateChecker.isNewer("1.1.1", "1.1.2"))
        assertTrue(UpdateChecker.isNewer("1.1.1", "1.2.0"))
        assertTrue(UpdateChecker.isNewer("1.9.9", "2.0.0"))
        assertFalse(UpdateChecker.isNewer("1.1.1", "1.1.0"))
        assertTrue(UpdateChecker.isNewer("v1.1.1", "v1.1.10"))
    }
}
