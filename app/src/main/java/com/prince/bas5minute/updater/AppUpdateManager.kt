package com.prince.bas5minute.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class ReleaseInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long = -1L,
    val apkFileName: String = "bas5minute-update.apk"
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateManager {

    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/mrprince0627/Bas-5-Minute/releases/latest"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 12_000
    private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 5
    private const val UPDATES_SUBDIR = "updates"
    private const val BUFFER_SIZE = 16 * 1024

    fun normalizeVersion(raw: String): String {
        return raw.trim().removePrefix("v").removePrefix("V").trim()
    }

    /**
     * Compares two semantic-ish version strings numerically (major.minor.patch).
     * Returns > 0 if [remote] is newer than [current], 0 if equal, < 0 if older.
     */
    fun compareVersions(remote: String, current: String): Int {
        val remoteParts = parseNumericParts(remote)
        val currentParts = parseNumericParts(current)
        val maxLen = maxOf(remoteParts.size, currentParts.size, 3)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    private fun parseNumericParts(raw: String): List<Int> {
        val cleaned = normalizeVersion(raw)
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (cleaned.isEmpty()) return listOf(0)
        return cleaned.split('.').map { segment ->
            segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    suspend fun checkForUpdate(currentVersion: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(LATEST_RELEASE_URL)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = true
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Bas5Minute-Android")
                }

                val code = connection.responseCode
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error(
                        if (code == 404) "No releases found" else "Server returned $code"
                    )
                }

                val bodyText = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val json = JSONObject(bodyText)

                val tagName = json.optString("tag_name", "").trim()
                if (tagName.isEmpty()) {
                    return@withContext UpdateCheckResult.Error("Invalid release info")
                }

                val remoteVersion = normalizeVersion(tagName)
                if (compareVersions(remoteVersion, currentVersion) <= 0) {
                    return@withContext UpdateCheckResult.UpToDate
                }

                val releaseNotes = json.optString("body", "").trim()
                val assets = json.optJSONArray("assets")
                var apkUrl = ""
                var apkSize = -1L
                var apkName = "bas5minute-$remoteVersion.apk"

                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        val downloadUrl = asset.optString("browser_download_url", "")
                        if (downloadUrl.endsWith(".apk", ignoreCase = true) ||
                            name.endsWith(".apk", ignoreCase = true)
                        ) {
                            apkUrl = downloadUrl
                            apkSize = asset.optLong("size", -1L)
                            if (name.isNotBlank()) {
                                apkName = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                            }
                            break
                        }
                    }
                }

                if (apkUrl.isBlank()) {
                    return@withContext UpdateCheckResult.Error("No APK attached to $tagName")
                }

                UpdateCheckResult.UpdateAvailable(
                    ReleaseInfo(
                        versionName = remoteVersion,
                        tagName = tagName,
                        releaseNotes = releaseNotes,
                        apkDownloadUrl = apkUrl,
                        apkSizeBytes = apkSize,
                        apkFileName = apkName
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                UpdateCheckResult.Error("Unable to reach GitHub. Check your internet connection.")
            } finally {
                connection?.disconnect()
            }
        }

    suspend fun downloadApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long, percent: Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val baseDir = context.externalCacheDir ?: context.cacheDir
        val updatesDir = File(baseDir, UPDATES_SUBDIR).apply {
            if (!exists()) mkdirs()
        }

        // Remove older cached APK files to keep storage clean
        updatesDir.listFiles()?.forEach { existing ->
            if (existing.isFile && existing.name.endsWith(".apk", ignoreCase = true)) {
                existing.delete()
            }
        }

        val targetFile = File(updatesDir, release.apkFileName)
        var connection: HttpURLConnection? = null
        try {
            connection = openConnectionFollowingRedirects(release.apkDownloadUrl)
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException("Download failed (HTTP $code)")
                )
            }

            val headerTotal = connection.contentLengthLong
            val totalBytes = when {
                headerTotal > 0L -> headerTotal
                release.apkSizeBytes > 0L -> release.apkSizeBytes
                else -> -1L
            }

            var downloadedBytes = 0L
            var lastPercent = -1
            var lastEmitTime = 0L

            withContext(Dispatchers.Main) {
                onProgress(0L, totalBytes, 0)
            }

            BufferedInputStream(connection.inputStream, BUFFER_SIZE).use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read

                        val percent = if (totalBytes > 0L) {
                            ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                        } else {
                            -1
                        }
                        val now = System.currentTimeMillis()
                        if (percent != lastPercent || now - lastEmitTime >= 100L) {
                            lastPercent = percent
                            lastEmitTime = now
                            val snapBytes = downloadedBytes
                            val snapPercent = percent
                            withContext(Dispatchers.Main) {
                                onProgress(snapBytes, totalBytes, snapPercent)
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (!targetFile.exists() || targetFile.length() == 0L) {
                targetFile.delete()
                return@withContext Result.failure(IllegalStateException("Downloaded APK is empty"))
            }

            val finalTotal = if (totalBytes > 0L) totalBytes else targetFile.length()
            withContext(Dispatchers.Main) {
                onProgress(targetFile.length(), finalTotal, 100)
            }
            Result.success(targetFile)
        } catch (e: CancellationException) {
            if (targetFile.exists()) targetFile.delete()
            throw e
        } catch (e: Exception) {
            if (targetFile.exists()) targetFile.delete()
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    private fun openConnectionFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects <= MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("User-Agent", "Bas5Minute-Android")
            }
            val code = conn.responseCode
            if (code in listOf(
                    HttpURLConnection.HTTP_MOVED_PERM,
                    HttpURLConnection.HTTP_MOVED_TEMP,
                    HttpURLConnection.HTTP_SEE_OTHER,
                    307,
                    308
                )
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect missing location header")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects += 1
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects")
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildInstallPermissionIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )
    }

    fun buildInstallApkIntent(context: Context, apkFile: File): Intent {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun formatMb(bytes: Long): String {
        val mb = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }
}
