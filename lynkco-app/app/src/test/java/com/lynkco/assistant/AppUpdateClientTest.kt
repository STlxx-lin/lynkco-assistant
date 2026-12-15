package com.lynkco.assistant

import com.lynkco.assistant.network.AppUpdateClient
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppUpdateClientTest {

    @Test
    fun compareVersionsHandlesSemverAndPreRelease() {
        assertTrue(AppUpdateClient.compareVersions("v1.3.2", "1.3.1") > 0)
        assertTrue(AppUpdateClient.compareVersions("1.10.0", "1.9.9") > 0)
        assertTrue(AppUpdateClient.compareVersions("2.0", "1.9.9") > 0)
        assertEquals(0, AppUpdateClient.compareVersions("v1.3.2", "1.3.2"))
        assertEquals(0, AppUpdateClient.compareVersions("1.3.0", "1.3"))
        assertTrue(AppUpdateClient.compareVersions("1.3.2", "1.3.2-rc1") > 0)
        assertTrue(AppUpdateClient.compareVersions("1.3.2-beta1", "1.3.2") < 0)
        assertTrue(AppUpdateClient.compareVersions("1.3.0", "1.3.1") < 0)
    }

    @Test
    fun parseReleaseJsonSelectsReleaseApkAndSha256() {
        val sampleSha = "098855305CEDC1E688BACF6724702101D73440DDE4C5CF4512F2CDA4C71847A4"
        val json = JSONObject(
            """
            {
              "tag_name": "v1.3.2",
              "name": "v1.3.2 — 领克助手",
              "draft": false,
              "html_url": "https://github.com/STlxx-lin/lynkco-assistant/releases/tag/v1.3.2",
              "published_at": "2026-12-15T01:05:51Z",
              "body": "### 安装与校验\nSHA256 (lynkco-assistant-v1.3.2-release.apk):\n$sampleSha\n",
              "assets": [
                {
                  "name": "SHA256SUMS.txt",
                  "size": 103,
                  "browser_download_url": "https://github.com/STlxx-lin/lynkco-assistant/releases/download/v1.3.2/SHA256SUMS.txt"
                },
                {
                  "name": "app-debug.apk",
                  "size": 1000,
                  "browser_download_url": "https://github.com/STlxx-lin/lynkco-assistant/releases/download/v1.3.2/app-debug.apk"
                },
                {
                  "name": "lynkco-assistant-v1.3.2-release.apk",
                  "size": 17524858,
                  "browser_download_url": "https://github.com/STlxx-lin/lynkco-assistant/releases/download/v1.3.2/lynkco-assistant-v1.3.2-release.apk"
                }
              ]
            }
            """.trimIndent(),
        )

        val info = AppUpdateClient.parseReleaseJson(json)
        assertNotNull(info)
        info!!
        assertEquals("v1.3.2", info.tagName)
        assertEquals("1.3.2", info.versionName)
        assertEquals("lynkco-assistant-v1.3.2-release.apk", info.apkName)
        assertEquals(17524858L, info.apkSizeBytes)
        assertEquals(sampleSha, info.expectedSha256)
        assertTrue(info.sha256AssetUrl.endsWith("SHA256SUMS.txt"))
    }

    @Test
    fun parseReleaseJsonIgnoresDraftOrMissingApk() {
        val draft = JSONObject("""{"tag_name":"v2.0.0","draft":true,"assets":[]}""")
        assertNull(AppUpdateClient.parseReleaseJson(draft))

        val noApk = JSONObject(
            """{"tag_name":"v2.0.0","draft":false,"assets":[{"name":"SHA256SUMS.txt","browser_download_url":"https://example.com/SHA256SUMS.txt"}]}""",
        )
        assertNull(AppUpdateClient.parseReleaseJson(noApk))
    }

    @Test
    fun extractSha256HandlesSumsFileAndBodyBlock() {
        val shaA = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
        val shaB = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
        val sums = """
            $shaA  other.apk
            $shaB  lynkco-assistant-v1.3.2-release.apk
        """.trimIndent()
        assertEquals(
            shaB.uppercase(),
            AppUpdateClient.extractSha256FromText(sums, "lynkco-assistant-v1.3.2-release.apk"),
        )
    }

    @Test
    fun buildCandidateDownloadUrlsIncludesMirrorThenDirectFallback() {
        val direct = "https://github.com/STlxx-lin/lynkco-assistant/releases/download/v1.3.2/app.apk"
        assertEquals(listOf(direct), AppUpdateClient.buildCandidateDownloadUrls(direct, ""))
        assertEquals(
            listOf("https://gh-proxy.com/$direct", direct),
            AppUpdateClient.buildCandidateDownloadUrls(direct, "https://gh-proxy.com"),
        )
        assertEquals(
            listOf("https://gh-proxy.com/$direct", direct),
            AppUpdateClient.buildCandidateDownloadUrls(direct, "https://gh-proxy.com/"),
        )
    }

    @Test
    fun sanitizeApkFileNameAndSha256FileWorkCorrectly() {
        assertEquals(
            "lynkco-assistant-v1.3.2-release.apk",
            AppUpdateClient.sanitizeApkFileName("../../lynkco-assistant-v1.3.2-release.apk", "v1.3.2"),
        )
        assertEquals(
            "lynkco-assistant-v1.3.2.apk",
            AppUpdateClient.sanitizeApkFileName("malicious.sh", "v1.3.2"),
        )

        val tmp = File.createTempFile("lynkco_update_test_", ".apk")
        try {
            tmp.writeText("hello-lynkco")
            // SHA-256("hello-lynkco")
            assertEquals(
                "463C61813EB4489BABF530664013A4C53562630739CDDEA6599BA2C51093170A",
                AppUpdateClient.sha256File(tmp),
            )
        } finally {
            tmp.delete()
        }
    }
}
