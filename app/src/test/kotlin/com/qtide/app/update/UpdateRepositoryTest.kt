package com.qtide.app.update

import com.qtide.core.net.HttpClient
import com.qtide.core.net.HttpResult
import com.qtide.core.net.StreamCall
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UpdateRepositoryTest {
    private class FakeHttp(private val status: Int, private val body: String) : HttpClient {
        var lastUrl: String? = null
        var lastHeaders: Map<String, String>? = null

        override fun get(url: String, headers: Map<String, String>, maxBytes: Long): HttpResult {
            lastUrl = url
            lastHeaders = headers
            return HttpResult(status, emptyMap(), body.toByteArray(Charsets.UTF_8))
        }

        override fun openStream(url: String, method: String, headers: Map<String, String>): StreamCall =
            throw UnsupportedOperationException()
    }

    private val sha = "ab".repeat(32)
    private val releaseJson = """
        {
          "tag_name": "v1.4.0",
          "name": "Qtide 1.4.0",
          "body": "## New\n- Streaming updates",
          "html_url": "https://github.com/ggottes/qtide/releases/tag/v1.4.0",
          "draft": false,
          "prerelease": false,
          "assets": [
            {"name": "checksums.txt", "browser_download_url": "https://example.invalid/checksums.txt", "size": 64},
            {"name": "app-release.apk", "browser_download_url": "https://github.com/ggottes/qtide/releases/download/v1.4.0/app-release.apk", "size": 26000000, "digest": "sha256:$sha"}
          ]
        }
    """.trimIndent()

    @Test
    fun latestParsesReleaseAndPicksTheApkAsset() {
        val http = FakeHttp(200, releaseJson)
        val result = UpdateRepository(http).latest()
        assertEquals("https://api.github.com/repos/ggottes/qtide/releases/latest", http.lastUrl)
        assertEquals("application/vnd.github+json", http.lastHeaders?.get("Accept"))

        val info = (result as LatestRelease.Found).info
        assertEquals("1.4.0", info.version)
        assertEquals("v1.4.0", info.tagName)
        assertEquals("## New\n- Streaming updates", info.notes)
        assertEquals("https://github.com/ggottes/qtide/releases/tag/v1.4.0", info.htmlUrl)
        val apk = info.apk
        assertEquals("app-release.apk", apk?.name)
        assertEquals(26_000_000L, apk?.size)
        assertEquals(sha, apk?.sha256)
        assertTrue(apk?.url?.endsWith("app-release.apk") == true)
    }

    @Test
    fun universalAssetIsPreferredOverAbiSplits() {
        val json = """
            {
              "tag_name": "v1.3.2",
              "body": "## Notes",
              "draft": false,
              "prerelease": false,
              "assets": [
                {"name": "qtide_arm64-v8a.apk", "browser_download_url": "https://github.com/ggottes/qtide/releases/download/v1.3.2/qtide_arm64-v8a.apk", "size": 17000000, "digest": "sha256:$sha"},
                {"name": "qtide_universal.apk", "browser_download_url": "https://github.com/ggottes/qtide/releases/download/v1.3.2/qtide_universal.apk", "size": 18000000, "digest": "sha256:$sha"}
              ]
            }
        """.trimIndent()
        val info = (UpdateRepository(FakeHttp(200, json)).latest() as LatestRelease.Found).info
        assertEquals("1.3.2", info.version)
        assertEquals("qtide_universal.apk", info.apk?.name)
        assertEquals(18_000_000L, info.apk?.size)
        assertEquals(sha, info.apk?.sha256)
        assertTrue(info.apk?.url?.endsWith("qtide_universal.apk") == true)

        // Without a universal asset the first APK asset is still used.
        val armOnly = UpdateRepository.parseRelease(
            json.replace(
                Regex(""",\s*\{"name": "qtide_universal\.apk"[^}]*\}"""),
                "",
            ),
        )
        assertEquals("qtide_arm64-v8a.apk", armOnly?.apk?.name)
    }

    @Test
    fun notFoundIsReportedSeparatelyFromErrors() {
        assertEquals(LatestRelease.NotFound, UpdateRepository(FakeHttp(404, "{}")).latest())
        assertThrows(IOException::class.java) { UpdateRepository(FakeHttp(500, "oops")).latest() }
        assertThrows(IOException::class.java) { UpdateRepository(FakeHttp(403, "{}")).latest() }
    }

    @Test
    fun draftsAndPrereleasesAreIgnored() {
        assertNull(UpdateRepository.parseRelease(releaseJson.replace("\"draft\": false", "\"draft\": true")))
        assertNull(UpdateRepository.parseRelease(releaseJson.replace("\"prerelease\": false", "\"prerelease\": true")))
        assertNull(UpdateRepository.parseRelease("not json"))
        assertNull(UpdateRepository.parseRelease("{\"tag_name\":\"nightly\",\"assets\":[]}"))
    }

    @Test
    fun missingApkOrDigestIsTolerated() {
        val noDigest = UpdateRepository.parseRelease(releaseJson.replace(",\n              \"digest\": \"sha256:$sha\"", "")
            .replace("{\"name\": \"app-release.apk\", \"browser_download_url\": \"https://github.com/ggottes/qtide/releases/download/v1.4.0/app-release.apk\", \"size\": 26000000, \"digest\": \"sha256:$sha\"}",
                "{\"name\": \"app-release.apk\", \"browser_download_url\": \"https://github.com/ggottes/qtide/releases/download/v1.4.0/app-release.apk\", \"size\": 26000000}"))
        assertEquals("1.4.0", noDigest?.version)
        assertNull(noDigest?.apk?.sha256)

        val noApk = UpdateRepository.parseRelease(
            "{\"tag_name\":\"1.4.0\",\"body\":\"\",\"assets\":[{\"name\":\"notes.txt\",\"browser_download_url\":\"https://example.invalid/notes.txt\"}]}",
        )
        assertEquals("1.4.0", noApk?.version)
        assertNull(noApk?.apk)
        assertEquals("https://github.com/ggottes/qtide/releases/tag/1.4.0", noApk?.htmlUrl)

        val badDigest = UpdateRepository.parseRelease(
            "{\"tag_name\":\"1.4.0\",\"assets\":[{\"name\":\"app.apk\",\"browser_download_url\":\"https://example.invalid/app.apk\",\"size\":10,\"digest\":\"md5:1234\"}]}",
        )
        assertNull(badDigest?.apk?.sha256)
    }

    @Test
    fun versionsAreNormalizedAndComparedNumerically() {
        assertEquals("1.4.0", UpdateRepository.normalizeVersion("v1.4.0"))
        assertEquals("1.4.0", UpdateRepository.normalizeVersion(" 1.4.0 "))
        assertEquals("2.0", UpdateRepository.normalizeVersion("V2.0-beta"))
        assertNull(UpdateRepository.normalizeVersion("latest"))
        assertNull(UpdateRepository.normalizeVersion(""))

        assertTrue(UpdateRepository.isNewer("1.4.0", "1.3.0"))
        assertTrue(UpdateRepository.isNewer("1.10.0", "1.9.9"))
        assertTrue(UpdateRepository.isNewer("2.0", "1.9.9"))
        assertFalse(UpdateRepository.isNewer("1.3.0", "1.3.0"))
        assertFalse(UpdateRepository.isNewer("1.2.9", "1.3.0"))
        assertEquals(0, UpdateRepository.compareVersions("1.3", "1.3.0"))
    }
}
