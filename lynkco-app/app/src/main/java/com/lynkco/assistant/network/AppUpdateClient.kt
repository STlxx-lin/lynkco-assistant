package com.lynkco.assistant.network

import android.content.Context
import com.lynkco.assistant.BuildConfig
import com.lynkco.assistant.data.AppReleaseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class UpdateCheckResult(
    val hasUpdate: Boolean,
    val currentVersion: String,
    val latestRelease: AppReleaseInfo?,
    val message: String,
)

class AppUpdateClient {
    private val apiHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val downloadHttp = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun checkLatestRelease(
        repo: String = BuildConfig.UPDATE_REPO,
        currentVersionName: String = BuildConfig.VERSION_NAME,
        mirrorPrefix: String = "",
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val normalizedRepo = GitHubSecretsClient.normalizeRepo(repo).ifBlank { BuildConfig.UPDATE_REPO }
        val apiUrl = "https://api.github.com/repos/$normalizedRepo/releases/latest"

        val bodyText = fetchTextWithFallback(apiUrl, mirrorPrefix, isGitHubApi = true)
        val json = JSONObject(bodyText)
        val parsed = parseReleaseJson(json)
            ?: throw IOException("最新 Release 中未找到可安装的 APK 附件")

        val resolvedSha = if (parsed.expectedSha256.isNotBlank()) {
            parsed.expectedSha256
        } else if (parsed.sha256AssetUrl.isNotBlank()) {
            runCatching {
                val sumsText = fetchTextWithFallback(parsed.sha256AssetUrl, mirrorPrefix, isGitHubApi = false)
                extractSha256FromText(sumsText, parsed.apkName)
            }.getOrDefault("")
        } else {
            ""
        }

        val release = parsed.copy(expectedSha256 = resolvedSha)
        val hasUpdate = compareVersions(release.versionName, currentVersionName) > 0
        val message = if (hasUpdate) {
            "发现新版本 ${release.tagName}（当前 v$currentVersionName）"
        } else {
            "当前已是最新版本（v$currentVersionName）"
        }
        UpdateCheckResult(
            hasUpdate = hasUpdate,
            currentVersion = currentVersionName,
            latestRelease = release,
            message = message,
        )
    }

    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        mirrorPrefix: String = "",
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
        val safeName = sanitizeApkFileName(release.apkName, release.tagName)
        val targetFile = File(updatesDir, safeName)

        // Reuse already downloaded & verified APK if present
        if (targetFile.isFile && targetFile.length() > 0L) {
            val existingOk = if (release.expectedSha256.isNotBlank()) {
                sha256File(targetFile).equals(release.expectedSha256, ignoreCase = true)
            } else if (release.apkSizeBytes > 0L) {
                targetFile.length() == release.apkSizeBytes
            } else {
                false
            }
            if (existingOk) {
                val total = targetFile.length()
                onProgress(total, total)
                return@withContext targetFile
            } else {
                targetFile.delete()
            }
        }

        // Remove stale APK/part files before downloading a new release
        updatesDir.listFiles()?.forEach { f ->
            if (f.isFile && f.name != safeName) {
                f.delete()
            }
        }

        val partFile = File(updatesDir, "$safeName.part")
        if (partFile.exists()) partFile.delete()

        val urlsToTry = buildCandidateDownloadUrls(release.apkDownloadUrl, mirrorPrefix)
        var lastError: Throwable? = null
        var computedSha = ""

        for (url in urlsToTry) {
            coroutineContext.ensureActive()
            try {
                computedSha = streamToFile(url, partFile, release.apkSizeBytes, onProgress)
                lastError = null
                break
            } catch (t: Throwable) {
                partFile.delete()
                if (t is kotlinx.coroutines.CancellationException) throw t
                lastError = t
            }
        }

        if (lastError != null) {
            throw IOException("下载安装包失败：${lastError.message ?: "网络连接异常"}", lastError)
        }

        // Verify SHA-256 integrity if expected hash is available
        val expectedSha = if (release.expectedSha256.isNotBlank()) {
            release.expectedSha256
        } else if (release.sha256AssetUrl.isNotBlank()) {
            runCatching {
                val sumsText = fetchTextWithFallback(release.sha256AssetUrl, mirrorPrefix, isGitHubApi = false)
                extractSha256FromText(sumsText, release.apkName)
            }.getOrDefault("")
        } else {
            ""
        }

        if (expectedSha.isNotBlank() && !computedSha.equals(expectedSha, ignoreCase = true)) {
            partFile.delete()
            throw IOException("安装包 SHA-256 校验失败，文件可能已损坏或被篡改，请重试")
        }

        if (targetFile.exists()) targetFile.delete()
        if (!partFile.renameTo(targetFile)) {
            partFile.copyTo(targetFile, overwrite = true)
            partFile.delete()
        }
        targetFile
    }

    private suspend fun streamToFile(
        url: String,
        dest: File,
        fallbackTotalBytes: Long,
        onProgress: (Long, Long) -> Unit,
    ): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "LynkCo-Android-Assistant/${BuildConfig.VERSION_NAME}")
            .get()
            .build()

        downloadHttp.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IOException("空响应体")
            val contentLength = body.contentLength().takeIf { it > 0L } ?: fallbackTotalBytes
            val md = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastReportMs = 0L

            body.byteStream().use { input ->
                FileOutputStream(dest).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        md.update(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReportMs >= 100L || (contentLength > 0L && downloaded >= contentLength)) {
                            lastReportMs = now
                            onProgress(downloaded, contentLength)
                        }
                    }
                    output.flush()
                }
            }
            onProgress(downloaded, if (contentLength > 0L) contentLength else downloaded)
            return md.digest().joinToString("") { "%02X".format(it) }
        }
    }

    private fun fetchTextWithFallback(
        directUrl: String,
        mirrorPrefix: String,
        isGitHubApi: Boolean,
    ): String {
        val urls = if (isGitHubApi) {
            listOf(directUrl)
        } else {
            buildCandidateDownloadUrls(directUrl, mirrorPrefix)
        }
        var lastErr: Throwable? = null
        for (url in urls) {
            try {
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("User-Agent", "LynkCo-Android-Assistant/${BuildConfig.VERSION_NAME}")
                    .get()
                if (isGitHubApi) {
                    reqBuilder
                        .header("Accept", "application/vnd.github+json")
                        .header("X-GitHub-Api-Version", "2022-11-28")
                }
                apiHttp.newCall(reqBuilder.build()).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val hint = if (resp.code == 403 && body.contains("rate limit", ignoreCase = true)) {
                            "GitHub API 匿名请求已达频次上限，请稍后再试或使用浏览器打开"
                        } else if (resp.code == 404) {
                            "暂未找到已发布的 Release 版本"
                        } else {
                            "HTTP ${resp.code}"
                        }
                        throw IOException(hint)
                    }
                    return body
                }
            } catch (t: Throwable) {
                lastErr = t
            }
        }
        throw IOException(lastErr?.message ?: "网络请求失败", lastErr)
    }

    companion object {
        const val UPDATES_SUBDIR = "updates"
        private val SHA256_LINE_REGEX = Regex("([0-9a-fA-F]{64})")

        internal fun parseReleaseJson(json: JSONObject): AppReleaseInfo? {
            if (json.optBoolean("draft", false)) return null
            val tagName = json.optString("tag_name").trim()
            if (tagName.isBlank()) return null

            val versionName = normalizeVersion(tagName)
            val title = json.optString("name").trim().ifBlank { tagName }
            val body = json.optString("body").trim()
            val htmlUrl = json.optString("html_url").trim()
            val publishedAt = json.optString("published_at").trim()

            val assets = json.optJSONArray("assets") ?: return null
            var bestApk: JSONObject? = null
            var shaAssetUrl = ""

            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").trim()
                val downloadUrl = asset.optString("browser_download_url").trim()
                if (name.isBlank() || downloadUrl.isBlank()) continue

                if (name.equals("SHA256SUMS.txt", ignoreCase = true) ||
                    name.lowercase().endsWith("sha256sums.txt")
                ) {
                    shaAssetUrl = downloadUrl
                } else if (name.lowercase().endsWith(".apk")) {
                    if (bestApk == null) {
                        bestApk = asset
                    } else if (name.lowercase().contains("release") &&
                        !bestApk.optString("name").lowercase().contains("release")
                    ) {
                        bestApk = asset
                    }
                }
            }

            val apk = bestApk ?: return null
            val apkName = apk.optString("name").trim()
            val apkUrl = apk.optString("browser_download_url").trim()
            val apkSize = apk.optLong("size", 0L)
            val bodySha = extractSha256FromText(body, apkName)

            return AppReleaseInfo(
                tagName = tagName,
                versionName = versionName,
                title = title,
                notes = body,
                htmlUrl = htmlUrl,
                publishedAt = publishedAt,
                apkName = apkName,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSize,
                sha256AssetUrl = shaAssetUrl,
                expectedSha256 = bodySha,
            )
        }

        internal fun normalizeVersion(raw: String): String {
            return raw.trim().removePrefix("v").removePrefix("V").trim()
        }

        /**
         * Semantic version comparator:
         * returns > 0 if remote > local, 0 if equal, < 0 if remote < local.
         */
        internal fun compareVersions(remote: String, local: String): Int {
            val (rCore, rPre) = splitVersion(remote)
            val (lCore, lPre) = splitVersion(local)
            val maxLen = maxOf(rCore.size, lCore.size)
            for (i in 0 until maxLen) {
                val rv = rCore.getOrElse(i) { 0 }
                val lv = lCore.getOrElse(i) { 0 }
                if (rv != lv) return rv.compareTo(lv)
            }
            return when {
                rPre.isEmpty() && lPre.isEmpty() -> 0
                rPre.isEmpty() -> 1 // stable > pre-release
                lPre.isEmpty() -> -1
                else -> rPre.compareTo(lPre)
            }
        }

        private fun splitVersion(raw: String): Pair<List<Int>, String> {
            val cleaned = normalizeVersion(raw).substringBefore('+')
            val dashIdx = cleaned.indexOf('-')
            val corePart = if (dashIdx >= 0) cleaned.substring(0, dashIdx) else cleaned
            val prePart = if (dashIdx >= 0) cleaned.substring(dashIdx + 1) else ""
            val nums = corePart.split('.').map { seg ->
                seg.takeWhile(Char::isDigit).toIntOrNull() ?: 0
            }
            return nums to prePart
        }

        internal fun extractSha256FromText(text: String, apkName: String): String {
            if (text.isBlank()) return ""
            val lines = text.lines()
            if (apkName.isNotBlank()) {
                // 1) Prefer line explicitly mentioning apkName (e.g. SHA256SUMS.txt format)
                lines.firstOrNull { it.contains(apkName, ignoreCase = true) }?.let { line ->
                    SHA256_LINE_REGEX.find(line)?.groupValues?.get(1)?.let { return it.uppercase() }
                }
                // 2) Or line immediately following "SHA256 (<apkName>):"
                for (i in lines.indices) {
                    if (lines[i].contains(apkName, ignoreCase = true) && i + 1 < lines.size) {
                        SHA256_LINE_REGEX.find(lines[i + 1])?.groupValues?.get(1)?.let { return it.uppercase() }
                    }
                }
            }
            // 3) Fallback: single standalone 64-hex token
            val matches = SHA256_LINE_REGEX.findAll(text).map { it.groupValues[1].uppercase() }.distinct().toList()
            return if (matches.size == 1) matches[0] else ""
        }

        internal fun buildCandidateDownloadUrls(directUrl: String, mirrorPrefix: String): List<String> {
            val trimmedPrefix = mirrorPrefix.trim()
            if (trimmedPrefix.isBlank()) return listOf(directUrl)
            val normalizedPrefix = if (trimmedPrefix.endsWith("/")) trimmedPrefix else "$trimmedPrefix/"
            val mirrored = if (directUrl.startsWith(normalizedPrefix, ignoreCase = true)) {
                directUrl
            } else {
                normalizedPrefix + directUrl
            }
            return listOf(mirrored, directUrl).distinct()
        }

        internal fun sanitizeApkFileName(apkName: String, tagName: String): String {
            val base = File(apkName).name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            if (base.isNotBlank() && base.lowercase().endsWith(".apk")) return base
            val safeTag = tagName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            return "lynkco-assistant-${safeTag.ifBlank { "latest" }}.apk"
        }

        internal fun sha256File(file: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val r = input.read(buf)
                    if (r < 0) break
                    md.update(buf, 0, r)
                }
            }
            return md.digest().joinToString("") { "%02X".format(it) }
        }
    }
}
