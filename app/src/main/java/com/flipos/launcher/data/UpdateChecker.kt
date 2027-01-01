package com.flipos.launcher.data

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** A newer published release, as read from the GitHub Releases API. */
data class UpdateRelease(
    val versionName: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
)

/**
 * Self-update from the repo's GitHub Releases (published by the Release
 * workflow - see CONTRIBUTING.md). Most phones read `releases/latest`, which
 * skips drafts and pre-releases. The Kyocera Cadence needs its own APK, so its
 * build reads the newest `vX.Y.Z-cadence` pre-release instead.
 *
 * [fetchLatest] and [download] do network I/O and must run off the main thread.
 */
object UpdateChecker {

    private const val RELEASES_URL =
        "https://api.github.com/repos/SimFone/flip-launcher/releases"

    /** How often the launcher checks on its own (see util/WeeklyUpdateCheck.kt). */
    const val CHECK_INTERVAL_MS = 7L * 24 * 60 * 60 * 1000

    /** After a failed automatic check (offline, rate-limited...), retry about a day later. */
    const val RETRY_AFTER_FAILURE_MS = 24L * 60 * 60 * 1000

    private const val TIMEOUT_MS = 15_000

    /** The package published in GitHub's latest release. */
    private const val PUBLISHED_PACKAGE = "com.flipos.launcher"

    /** The package published in the Cadence pre-releases. */
    private const val CADENCE_PACKAGE = "com.android.cts.flipos.launcher"
    private const val CADENCE_TAG_SUFFIX = "-cadence"

    /** False for a build under a package name we don't publish: it can't install either APK. */
    fun canSelfUpdate(context: Context): Boolean =
        context.packageName == PUBLISHED_PACKAGE || context.packageName == CADENCE_PACKAGE

    /**
     * The latest release if it's newer than the installed version and has an
     * APK attached, else null. Throws on network/parse errors.
     */
    fun fetchLatest(context: Context): UpdateRelease? {
        if (!canSelfUpdate(context)) return null
        val json = if (context.packageName == CADENCE_PACKAGE) {
            latestCadenceRelease() ?: return null
        } else {
            JSONObject(readApi("$RELEASES_URL/latest"))
        }

        val version = json.getString("tag_name")
            .removePrefix("v").removePrefix("V").removeSuffix(CADENCE_TAG_SUFFIX)
        if (!isNewer(version, installedVersion(context))) return null

        val assets = json.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                return UpdateRelease(
                    versionName = version,
                    apkUrl = asset.getString("browser_download_url"),
                    apkSizeBytes = asset.optLong("size"),
                )
            }
        }
        return null
    }

    // The newest releases come first, and each version has two, so one page is plenty.
    private fun latestCadenceRelease(): JSONObject? {
        val array = JSONArray(readApi("$RELEASES_URL?per_page=20"))
        val releases = (0 until array.length()).map { array.getJSONObject(it) }
        val tag = newestCadenceTag(releases.map { it.getString("tag_name") })
        return releases.firstOrNull { it.getString("tag_name") == tag }
    }

    /** The highest `vX.Y.Z-cadence` tag in [tags], or null if there is none. */
    fun newestCadenceTag(tags: List<String>): String? =
        tags.filter { it.endsWith(CADENCE_TAG_SUFFIX) }
            .reduceOrNull { best, tag ->
                if (isNewer(tag.removePrefix("v"), best.removePrefix("v"))) tag else best
            }

    private fun readApi(url: String): String {
        val conn = open(url).apply {
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                throw java.io.IOException("HTTP ${conn.responseCode}")
            }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    fun installedVersion(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0"

    /** True if dotted version [candidate] (e.g. "1.10.2") is higher than [current]. */
    fun isNewer(candidate: String, current: String): Boolean {
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    // "1.2-beta" -> [1, 2]: anything after the first non-numeric part is ignored.
    private fun parts(version: String): List<Int> =
        version.split('.').map { it.takeWhile(Char::isDigit) }
            .takeWhile { it.isNotEmpty() }
            .map { it.toInt() }

    /** Downloads [release]'s APK, replacing any earlier download, and returns the file. */
    fun download(context: Context, release: UpdateRelease): File {
        val file = File(downloadDir(context), "update.apk")
        file.parentFile?.mkdirs()
        // github.com download links redirect (https -> https) to a CDN host,
        // which HttpURLConnection follows on its own.
        val conn = open(release.apkUrl)
        try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                throw java.io.IOException("HTTP ${conn.responseCode}")
            }
            conn.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } }
        } catch (e: Exception) {
            file.delete()
            throw e
        } finally {
            conn.disconnect()
        }
        return file
    }

    /**
     * Hands [apk] to the system package installer. On Android 8+ the installer
     * itself asks the user to allow "Install unknown apps" for this launcher
     * the first time, then carries on with the install.
     */
    fun installIntent(context: Context, apk: File): Intent {
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        } else {
            Uri.fromFile(apk)
        }
        @Suppress("DEPRECATION")
        return Intent(Intent.ACTION_INSTALL_PACKAGE)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    // Below Android 7 there's no content:// install support, and the installer
    // (a separate app) can't read our private cacheDir - external cache it can.
    private fun downloadDir(context: Context): File =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            File(context.externalCacheDir ?: context.cacheDir, "updates")
        } else {
            File(context.cacheDir, "updates")
        }

    fun isOnWifi(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            cm.getNetworkCapabilities(cm.activeNetwork)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        } else {
            @Suppress("DEPRECATION")
            cm.activeNetworkInfo?.type == ConnectivityManager.TYPE_WIFI
        }
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            // GitHub's API rejects requests without a User-Agent.
            setRequestProperty("User-Agent", "flip-launcher")
        }
}
