package com.mymark.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** A newer release found on GitHub. */
data class UpdateInfo(
    val version: String,
    val tag: String,
    val downloadUrl: String,
    val notes: String,
    val sizeBytes: Long,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: String) : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateState
    data class ReadyToInstall(val info: UpdateInfo, val filePath: String) : UpdateState
    data class Error(val message: String) : UpdateState
}

/**
 * In-app updater backed by GitHub Releases of astanabesta/MyMark.
 * No third-party SDK: it reads the Releases API, downloads the APK with
 * progress, and hands it to the Android package installer.
 */
object AppUpdater {

    private const val LATEST_URL =
        "https://api.github.com/repos/astanabesta/MyMark/releases/latest"
    const val REPO_URL = "https://github.com/astanabesta/MyMark"
    const val RELEASES_URL = "https://github.com/astanabesta/MyMark/releases"

    /** "v1.10.0" vs "1.9.9" style comparison. */
    fun isNewerVersion(latest: String, current: String): Boolean {
        fun parts(v: String): List<Int> =
            v.trim().removePrefix("v").removePrefix("V")
                .split(".", "-", "_")
                .map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(latest)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** Extracts "v1.3.2" from a …/releases/tag/v1.3.2 redirect location. */
    fun latestTagFromLocation(location: String?): String? {
        if (location.isNullOrBlank()) return null
        // github.com uses /releases/tag/<tag>; the REST API uses /releases/tags/<tag>.
        val start = listOf("/releases/tag/", "/releases/tags/")
            .map { location.indexOf(it) to it.length }
            .firstOrNull { it.first >= 0 } ?: return null
        val tag = location.substring(start.first + start.second)
            .substringBefore('/').substringBefore('?').substringBefore('#')
            .trim()
        return tag.ifBlank { null }
    }

    private fun openGet(url: String, followRedirects: Boolean): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = followRedirects
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "MyMark-Android")
            connectTimeout = 15000
            readTimeout = 15000
        }

    /**
     * The latest release Tag, read from the github.com "latest" redirect.
     *
     * This deliberately does NOT use api.github.com as the primary source:
     * the unauthenticated REST API allows only 60 requests/hour per IP, and
     * behind carrier NAT hundreds of phones share one IP — the check then
     * failed with 403 and the app wrongly claimed "you're up to date".
     * The web redirect endpoint is not subject to that API rate limit.
     * Throws on network/HTTP failure so callers can tell "check failed"
     * apart from "genuinely up to date".
     */
    private fun fetchLatestTag(): String {
        val conn = openGet("$RELEASES_URL/latest", followRedirects = false)
        try {
            val location = conn.getHeaderField("Location")
            latestTagFromLocation(location)?.let { return it }
            throw java.io.IOException("Unexpected response ${conn.responseCode} from GitHub")
        } finally {
            conn.disconnect()
        }
    }

    /** Best-effort release details (notes + exact asset) from the REST API. */
    private fun fetchReleaseJson(tag: String): JSONObject? = try {
        val conn = openGet("$LATEST_URL".replace("/latest", "/tags/$tag"), followRedirects = true)
        try {
            if (conn.responseCode != 200) null
            else JSONObject(conn.inputStream.bufferedReader().readText())
        } finally {
            conn.disconnect()
        }
    } catch (e: Exception) {
        null
    }

    /**
     * Latest release if it is newer than [currentVersion], else null.
     * Throws when the check itself fails (offline, HTTP error) — a failed
     * check must never be reported to the user as "up to date".
     */
    suspend fun fetchUpdate(currentVersion: String): UpdateInfo? = withContext(Dispatchers.IO) {
        val tag = fetchLatestTag()
        val version = tag.removePrefix("v")
        if (!isNewerVersion(version, currentVersion)) return@withContext null

        // Prefer the exact asset from the API; if the API is unavailable
        // (e.g. rate-limited), fall back to the release asset URL pattern
        // the release workflow publishes: MyMark-<tag>.apk.
        var apkUrl = "$RELEASES_URL/download/$tag/MyMark-$tag.apk"
        var apkSize = 0L
        var notes = ""
        fetchReleaseJson(tag)?.let { json ->
            notes = json.optString("body").take(1200)
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    if (asset.optString("name").endsWith(".apk")) {
                        apkUrl = asset.optString("browser_download_url").ifBlank { apkUrl }
                        apkSize = asset.optLong("size")
                        break
                    }
                }
            }
        }
        UpdateInfo(version, tag, apkUrl, notes, apkSize)
    }

    /** Downloads the APK into the app cache, reporting 0..1 progress. */
    suspend fun downloadApk(
        context: Context,
        info: UpdateInfo,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, "MyMark-${info.tag}.apk")
        val conn = (URL(info.downloadUrl).openConnection() as HttpURLConnection).apply {
            setRequestProperty("User-Agent", "MyMark-Android")
            connectTimeout = 20000
            readTimeout = 30000
        }
        try {
            val total = if (info.sizeBytes > 0) info.sizeBytes else conn.contentLengthLong
            conn.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var readTotal = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        readTotal += n
                        if (total > 0) onProgress((readTotal.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
        target
    }

    fun canInstallUnknownApps(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun unknownAppsSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Opens the Android installer for a downloaded update APK. */
    fun installIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
