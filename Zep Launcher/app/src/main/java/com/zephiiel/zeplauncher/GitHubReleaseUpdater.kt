package com.zephiiel.zeplauncher

import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class GitHubReleaseUpdater(private val context: Context) {
    companion object {
        private const val TAG = "ZepUpdater"
        private const val RELEASE_API_URL =
            "https://api.github.com/repos/zephiiel/ZepLauncher/releases/latest"
        private const val MAX_APK_SIZE_BYTES = 120L * 1024L * 1024L
    }

    data class Release(
        val tag: String,
        val pageUrl: String,
        val notes: String,
        val apkUrl: String?
    )

    sealed class CheckResult {
        object NoPublishedRelease : CheckResult()
        data class UpToDate(val latestTag: String) : CheckResult()
        data class UpdateAvailable(val release: Release) : CheckResult()
        data class Failed(val message: String) : CheckResult()
    }

    fun checkForLatestRelease(): CheckResult {
        val connection = URL(RELEASE_API_URL).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 12_000
        connection.readTimeout = 18_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "ZepLauncher-Android")
        return try {
            when (val responseCode = connection.responseCode) {
                HttpURLConnection.HTTP_NOT_FOUND -> CheckResult.NoPublishedRelease
                in 200..299 -> {
                    val jsonText = connection.inputStream.bufferedReader(Charsets.UTF_8).use {
                        it.readText()
                    }
                    parseRelease(jsonText)
                }
                else -> CheckResult.Failed("GitHub returned HTTP $responseCode.")
            }
        } catch (error: IOException) {
            Log.w(TAG, "Could not check GitHub releases.", error)
            CheckResult.Failed("Could not reach GitHub. Check the internet connection.")
        } catch (error: JSONException) {
            Log.e(TAG, "GitHub returned an invalid release response.", error)
            CheckResult.Failed("GitHub returned an invalid release response.")
        } finally {
            connection.disconnect()
        }
    }

    @Throws(JSONException::class, IOException::class)
    private fun parseRelease(jsonText: String): CheckResult {
        val releaseJson = JSONObject(jsonText)
        val tag = releaseJson.optString("tag_name").trim()
        if (tag.isBlank()) return CheckResult.Failed("The latest release has no version tag.")
        val pageUrl = releaseJson.optString("html_url")
        val notes = releaseJson.optString("body")
        val assets = releaseJson.optJSONArray("assets")
        var apkUrl: String? = null
        if (assets != null) {
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                if (name.endsWith(".apk", ignoreCase = true) &&
                    url.startsWith("https://", ignoreCase = true)
                ) {
                    apkUrl = url
                    break
                }
            }
        }
        val release = Release(tag, pageUrl, notes, apkUrl)
        val currentVersion = context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionName.orEmpty()
        return if (compareVersions(tag, currentVersion) > 0) {
            CheckResult.UpdateAvailable(release)
        } else {
            CheckResult.UpToDate(tag)
        }
    }

    private fun compareVersions(remote: String, current: String): Int {
        val remoteParts = Regex("\\d+").findAll(remote)
            .mapNotNull { it.value.toLongOrNull() }
            .toList()
        val currentParts = Regex("\\d+").findAll(current)
            .mapNotNull { it.value.toLongOrNull() }
            .toList()
        if (remoteParts.isEmpty() || currentParts.isEmpty()) {
            return remote.compareTo(current, ignoreCase = true)
        }
        val partCount = maxOf(remoteParts.size, currentParts.size)
        for (index in 0 until partCount) {
            val remotePart = remoteParts.getOrElse(index) { 0L }
            val currentPart = currentParts.getOrElse(index) { 0L }
            if (remotePart != currentPart) return remotePart.compareTo(currentPart)
        }
        return 0
    }

    @Throws(IOException::class)
    fun downloadApk(release: Release): File {
        val assetUrl = release.apkUrl
            ?: throw IOException("The release does not include an APK file.")
        val connection = URL(assetUrl).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "ZepLauncher-Android")
        val target = File(context.cacheDir, "zep-launcher-update.apk")
        return try {
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IOException("The APK download returned HTTP $responseCode.")
            }
            var totalBytes = 0L
            connection.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        totalBytes += read
                        if (totalBytes > MAX_APK_SIZE_BYTES) {
                            throw IOException("The APK exceeds the 120 MB download limit.")
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }
            if (totalBytes == 0L) throw IOException("The downloaded APK is empty.")
            target
        } catch (error: IOException) {
            target.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    @Throws(IOException::class, PackageManager.NameNotFoundException::class)
    fun installApk(apk: File) {
        val archiveInfo = context.packageManager.getPackageArchiveInfo(apk.absolutePath, 0)
            ?: throw IOException("The downloaded file is not a valid APK.")
        if (archiveInfo.packageName != context.packageName) {
            throw IOException("This APK is not a Zep Launcher update.")
        }
        val installedInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        if (archiveInfo.versionCode <= installedInfo.versionCode) {
            throw IOException("The APK version is not newer than the installed app.")
        }

        val installer = context.packageManager.packageInstaller
        val sessionId = installer.createSession(
            PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        )
        val session = installer.openSession(sessionId)
        var committed = false
        try {
            apk.inputStream().use { input ->
                session.openWrite("zep-launcher-update.apk", 0, apk.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            val callbackIntent = android.content.Intent(context, UpdateInstallReceiver::class.java)
                .setAction(UpdateInstallReceiver.ACTION_INSTALL_STATUS)
            val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE
            } else {
                0
            }
            val statusPendingIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                callbackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
            )
            session.commit(statusPendingIntent.intentSender)
            committed = true
        } finally {
            session.close()
            if (!committed) installer.abandonSession(sessionId)
        }
    }
}
