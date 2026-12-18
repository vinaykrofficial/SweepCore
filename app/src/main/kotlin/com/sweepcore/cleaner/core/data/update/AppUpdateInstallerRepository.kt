package com.sweepcore.cleaner.core.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.core.content.FileProvider
import com.sweepcore.cleaner.BuildConfig
import com.sweepcore.cleaner.core.data.shizuku.ShizukuBridge
import com.sweepcore.cleaner.core.model.AppUpdateInfo
import com.sweepcore.cleaner.core.model.GitHubReleaseDto
import com.sweepcore.cleaner.core.model.LocalApkInfo
import com.sweepcore.cleaner.core.model.ShizukuState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

enum class ApkInstallOutcome {
    LAUNCHED_SYSTEM_INSTALLER,
    INSTALLED_VIA_SHIZUKU,
    INSTALL_PERMISSION_REQUIRED,
    FAILED
}

data class ApkInstallResult(
    val outcome: ApkInstallOutcome,
    val message: String
)

class AppUpdateInstallerRepository(
    private val context: Context,
    private val shizuku: ShizukuBridge
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val updatesDir: File
        get() = File(context.filesDir, "sweep_updates").apply { mkdirs() }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownSourcesSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    suspend fun deleteLocalApk(path: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            if (!file.exists()) return@runCatching true
            file.delete()
        }.getOrDefault(false)
    }

    suspend fun checkForUpdate(includePreReleases: Boolean): Result<AppUpdateInfo?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(GITHUB_RELEASES_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "SweepCore-Android/${BuildConfig.VERSION_NAME}")
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("GitHub API returned HTTP $code")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()

                val releases = json.decodeFromString<List<GitHubReleaseDto>>(body)
                    .filter { !it.draft && (includePreReleases || !it.prerelease) }

                val candidate = releases.firstOrNull { rel ->
                    rel.assets.any { it.name.endsWith(".apk", ignoreCase = true) }
                } ?: return@runCatching null

                val apkAsset = candidate.assets.first { it.name.endsWith(".apk", ignoreCase = true) }
                val newer = isRemoteTagNewer(candidate.tag_name, BuildConfig.VERSION_NAME)

                AppUpdateInfo(
                    tagName = candidate.tag_name,
                    title = candidate.name.ifBlank { candidate.tag_name },
                    releaseNotes = candidate.body.ifBlank { "No release notes provided." },
                    isPreRelease = candidate.prerelease,
                    publishedAt = candidate.published_at.take(10),
                    apkAssetName = apkAsset.name,
                    apkDownloadUrl = apkAsset.browser_download_url,
                    apkSizeBytes = apkAsset.size,
                    isNewerThanInstalled = newer,
                    htmlUrl = candidate.html_url
                )
            }
        }

    suspend fun downloadUpdateApk(
        update: AppUpdateInfo,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = update.apkAssetName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val dest = File(updatesDir, safeName)
            val tmp = File(updatesDir, "$safeName.part")

            val conn = (URL(update.apkDownloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "SweepCore-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                error("Download failed with HTTP $code")
            }
            val total = conn.contentLengthLong.takeIf { it > 0L } ?: update.apkSizeBytes
            var downloaded = 0L

            conn.inputStream.use { input ->
                FileOutputStream(tmp).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0L) {
                            onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            conn.disconnect()

            if (dest.exists()) dest.delete()
            check(tmp.renameTo(dest)) { "Failed to finalize downloaded APK" }
            onProgress(1f)
            dest
        }
    }

    suspend fun scanLocalApks(): List<LocalApkInfo> = withContext(Dispatchers.IO) {
        val candidates = mutableListOf<File>()
        updatesDir.listFiles()?.filter { it.extension.equals("apk", ignoreCase = true) }?.let {
            candidates += it
        }
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (downloads != null && downloads.exists() && downloads.canRead()) {
            downloads.walkTopDown()
                .maxDepth(3)
                .filter { it.isFile && it.extension.equals("apk", ignoreCase = true) }
                .forEach { candidates += it }
        }
        candidates
            .distinctBy { it.absolutePath }
            .sortedByDescending { it.lastModified() }
            .mapNotNull(::inspectApkFile)
    }

    suspend fun importApkFromUri(uri: Uri): Result<LocalApkInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveDisplayName(uri) ?: "imported_${System.currentTimeMillis()}.apk"
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val dest = File(updatesDir, safeName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open selected APK")
            inspectApkFile(dest) ?: error("Selected file is not a valid Android APK")
        }
    }

    fun inspectApkFile(file: File): LocalApkInfo? {
        if (!file.exists() || !file.canRead()) return null
        val pm = context.packageManager
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(file.absolutePath, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(file.absolutePath, 0)
            }
        }.getOrNull() ?: return null

        val appInfo = pkgInfo.applicationInfo?.apply {
            sourceDir = file.absolutePath
            publicSourceDir = file.absolutePath
        }
        val label = appInfo?.loadLabel(pm)?.toString() ?: pkgInfo.packageName
        val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }
        val installedCode = runCatching {
            val installed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkgInfo.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkgInfo.packageName, 0)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                installed.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                installed.versionCode.toLong()
            }
        }.getOrNull()

        return LocalApkInfo(
            path = file.absolutePath,
            fileName = file.name,
            packageName = pkgInfo.packageName,
            appLabel = label,
            versionName = pkgInfo.versionName ?: "?",
            versionCode = vCode,
            minSdk = appInfo?.minSdkVersion ?: 0,
            targetSdk = appInfo?.targetSdkVersion ?: 0,
            sizeBytes = file.length(),
            installedVersionCode = installedCode,
            lastModifiedMs = file.lastModified()
        )
    }

    suspend fun installApk(apkPath: String, useShizukuIfReady: Boolean): ApkInstallResult =
        withContext(Dispatchers.IO) {
            val file = File(apkPath)
            if (!file.exists()) {
                return@withContext ApkInstallResult(ApkInstallOutcome.FAILED, "APK file not found")
            }

            if (useShizukuIfReady && shizuku.state.value == ShizukuState.READY) {
                val escaped = file.absolutePath.replace("\"", "")
                val res = shizuku.execShell("cat \"$escaped\" | pm install -r -S ${file.length()}")
                return@withContext if (res.isSuccess || res.output.contains("Success", ignoreCase = true)) {
                    ApkInstallResult(ApkInstallOutcome.INSTALLED_VIA_SHIZUKU, "Installed silently via Shizuku")
                } else {
                    ApkInstallResult(ApkInstallOutcome.FAILED, "Shizuku install failed: ${res.output}")
                }
            }

            if (!canRequestPackageInstalls()) {
                return@withContext ApkInstallResult(
                    ApkInstallOutcome.INSTALL_PERMISSION_REQUIRED,
                    "Enable 'Install unknown apps' for SweepCore to launch the installer"
                )
            }

            return@withContext runCatching {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${BuildConfig.APPLICATION_ID}.fileprovider",
                    file
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(intent)
                ApkInstallResult(
                    ApkInstallOutcome.LAUNCHED_SYSTEM_INSTALLER,
                    "Opened Android Package Installer for ${file.name}"
                )
            }.getOrElse { err ->
                ApkInstallResult(ApkInstallOutcome.FAILED, err.message ?: "Unable to launch installer")
            }
        }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    companion object {
        private const val GITHUB_RELEASES_API = "https://api.github.com/repos/vinaykrofficial/SweepCore/releases"

        fun isRemoteTagNewer(remoteTag: String, currentVersion: String): Boolean {
            val (rNums, rPre) = parseVersion(remoteTag)
            val (cNums, cPre) = parseVersion(currentVersion)
            val maxLen = maxOf(rNums.size, cNums.size)
            for (i in 0 until maxLen) {
                val r = rNums.getOrElse(i) { 0 }
                val c = cNums.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            if (rPre == null && cPre != null) return true
            if (rPre != null && cPre == null) return false
            if (rPre != null && cPre != null) {
                return rPre.compareTo(cPre) > 0
            }
            return false
        }

        private fun parseVersion(raw: String): Pair<List<Int>, Int?> {
            val clean = raw.trim().removePrefix("v").removePrefix("V")
            val parts = clean.split("-", limit = 2)
            val nums = parts[0].split(".").map { it.toIntOrNull() ?: 0 }
            val preNum = parts.getOrNull(1)?.let { suffix ->
                Regex("(\\d+)").find(suffix)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            }
            return nums to preNum
        }

        /**
         * Extracts clean change bullet items from GitHub release notes markdown, filtering out headers/meta links.
         */
        fun formatReleaseChanges(rawNotes: String): List<String> {
            if (rawNotes.isBlank()) return emptyList()
            val cleanedLines = rawNotes
                .replace("\r\n", "\n")
                .lines()
                .map { it.trim() }
                .filter { line ->
                    line.isNotBlank() &&
                        !line.startsWith("#") &&
                        !line.startsWith("Full Changelog", ignoreCase = true) &&
                        !line.startsWith("What's Changed", ignoreCase = true) &&
                        !line.matches(Regex("^changes:?$", RegexOption.IGNORE_CASE))
                }

            val bullets = mutableListOf<String>()
            cleanedLines.forEach { rawLine ->
                val noPrefix = rawLine
                    .replace(Regex("^[-*•+]\\s+"), "")
                    .replace(Regex("^\\d+\\.\\s+"), "")
                    .replace("**", "")
                    .replace("__", "")
                    .replace("`", "")
                    .trim()

                if (noPrefix.isBlank()) return@forEach

                // If the line was an explicit bullet item on GitHub, keep it as a single item
                val wasExplicitBullet = rawLine.matches(Regex("^([-*•+]|\\d+\\.)\\s+.*"))
                if (wasExplicitBullet) {
                    bullets += noPrefix
                } else {
                    noPrefix.split(Regex("(?<=\\.)\\s+(?=[A-Z])|;\\s+"))
                        .map { it.trim().trimEnd('.') }
                        .filter { it.isNotBlank() }
                        .forEach { bullets += it }
                }
            }
            return bullets.distinct()
        }
    }
}
