package com.sweepcore.cleaner.core.data.storage

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.MediaStore
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.data.db.SweepCoreDatabase
import com.sweepcore.cleaner.core.data.shizuku.ShizukuBridge
import com.sweepcore.cleaner.core.model.CleanScheduleConfig
import com.sweepcore.cleaner.core.model.JunkCategory
import com.sweepcore.cleaner.core.model.JunkItem
import com.sweepcore.cleaner.core.model.QuickCleanSummary
import com.sweepcore.cleaner.core.model.ShizukuState
import com.sweepcore.cleaner.core.model.StorageCategorySlice
import com.sweepcore.cleaner.core.model.StorageCategoryType
import com.sweepcore.cleaner.core.model.StorageOverview
import com.sweepcore.cleaner.core.model.TrashEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class CleanExecutionResult(
    val itemsAffected: Int,
    val bytesReclaimed: Long,
    val wasDryRun: Boolean,
    val movedToTrash: Boolean,
    val failures: Int
)

class StorageScannerRepository(
    private val context: Context,
    private val db: SweepCoreDatabase,
    private val shizuku: ShizukuBridge
) {
    private val trashDir: File
        get() = File(context.filesDir, "sweep_trash").apply { mkdirs() }

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    suspend fun getStorageOverview(cachedJunk: List<JunkItem> = emptyList()): StorageOverview =
        withContext(Dispatchers.IO) {
            val (totalBytes, freeBytes) = queryTotalAndFreeBytes()
            val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)

            val photosBytes = queryMediaStoreSum(MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            val videosBytes = queryMediaStoreSum(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            val audioBytes = queryMediaStoreSum(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
            val docsAndDownloads = queryFileExtensionSum(
                setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "epub")
            )
            val apksBytes = queryFileExtensionSum(setOf("apk", "apks", "xapk"))
            val archivesBytes = queryFileExtensionSum(setOf("zip", "rar", "7z", "tar", "gz"))
            val appsBytes = queryInstalledAppsTotalBytes()

            val accounted = photosBytes + videosBytes + audioBytes + docsAndDownloads + apksBytes + archivesBytes + appsBytes
            val otherBytes = (usedBytes - accounted).coerceAtLeast(0L)

            val slices = listOf(
                StorageCategorySlice(StorageCategoryType.APPS, appsBytes),
                StorageCategorySlice(StorageCategoryType.PHOTOS, photosBytes),
                StorageCategorySlice(StorageCategoryType.VIDEOS, videosBytes),
                StorageCategorySlice(StorageCategoryType.AUDIO, audioBytes),
                StorageCategorySlice(StorageCategoryType.DOCUMENTS, docsAndDownloads),
                StorageCategorySlice(StorageCategoryType.APKS, apksBytes),
                StorageCategorySlice(StorageCategoryType.ARCHIVES, archivesBytes),
                StorageCategorySlice(StorageCategoryType.OTHER, otherBytes)
            ).filter { it.bytes > 0L }

            val quickCards = JunkCategory.entries.map { cat ->
                val matched = cachedJunk.filter { it.category == cat }
                QuickCleanSummary(
                    category = cat,
                    title = cat.title,
                    subtitle = when (cat) {
                        JunkCategory.OBSOLETE_APKS -> "Already installed or outdated installers"
                        JunkCategory.EMPTY_AND_TEMP -> "0-byte files, .tmp/.log, empty dirs"
                        JunkCategory.MESSAGING_MEDIA -> "WhatsApp/Telegram sent media & caches"
                        JunkCategory.OLD_SCREENSHOTS -> "Screenshots older than threshold"
                        JunkCategory.OLD_DOWNLOADS -> "Forgotten files in Downloads"
                        JunkCategory.ORPHAN_CORPSES -> "Leftover folders from uninstalled apps"
                    },
                    itemCount = matched.size,
                    totalBytes = matched.sumOf { it.sizeBytes }
                )
            }

            StorageOverview(
                totalBytes = totalBytes,
                usedBytes = usedBytes,
                freeBytes = freeBytes,
                slices = slices,
                quickCleanCards = quickCards
            )
        }

    suspend fun scanAllJunk(config: CleanScheduleConfig): List<JunkItem> = withContext(Dispatchers.IO) {
        val root = Environment.getExternalStorageDirectory() ?: return@withContext emptyList()
        val whitelist = db.getWhitelistRules()
        val results = mutableListOf<JunkItem>()

        fun isExcluded(path: String): Boolean {
            if (path.contains("/sweep_trash", ignoreCase = true)) return true
            return whitelist.any { rule ->
                path.equals(rule.pattern, ignoreCase = true) ||
                    path.startsWith(rule.pattern.trimEnd('/') + "/", ignoreCase = true) ||
                    path.contains(rule.pattern, ignoreCase = true)
            }
        }

        val installedPackages = getInstalledPackageVersions()
        val now = System.currentTimeMillis()
        val screenshotCutoff = now - config.screenshotAgeDays * DAY_MS
        val downloadCutoff = now - config.downloadAgeDays * DAY_MS

        // Walk general external storage (skipping Android/data & Android/obb which are handled by CorpseFinder)
        if (root.exists() && root.canRead()) {
            walkStorage(root, maxDepth = 6) { file ->
                val path = file.absolutePath
                if (isExcluded(path)) return@walkStorage
                val lowerPath = path.lowercase()
                if (lowerPath.contains("/android/data") || lowerPath.contains("/android/obb")) return@walkStorage

                if (file.isDirectory) {
                    val children = file.listFiles()
                    if (children != null && children.isEmpty() && file != root && !isProtectedSystemFolder(path, root.absolutePath)) {
                        results += JunkItem(
                            id = UUID.randomUUID().toString(),
                            path = path,
                            name = file.name,
                            sizeBytes = 0L,
                            lastModifiedMs = file.lastModified(),
                            category = JunkCategory.EMPTY_AND_TEMP,
                            detail = "Empty directory",
                            isDirectory = true,
                            selected = true
                        )
                    }
                    return@walkStorage
                }

                val name = file.name
                val lowerName = name.lowercase()
                if (lowerName == ".nomedia" || lowerName == ".database_uuid") return@walkStorage
                val ext = file.extension.lowercase()
                val size = file.length()
                val mod = file.lastModified()

                when {
                    ext in setOf("apk", "apks", "xapk") -> {
                        val detail = evaluateApkStatus(file, installedPackages)
                        val isObsolete = detail.startsWith("Installed") || detail.startsWith("Outdated")
                        results += JunkItem(
                            id = UUID.randomUUID().toString(),
                            path = path,
                            name = name,
                            sizeBytes = size,
                            lastModifiedMs = mod,
                            category = JunkCategory.OBSOLETE_APKS,
                            detail = detail,
                            selected = isObsolete
                        )
                    }
                    size == 0L || ext in setOf("tmp", "temp", "log", "bak", "exo") -> {
                        val detail = if (size == 0L) "Zero-byte file" else "Temporary / cache file (.$ext)"
                        results += JunkItem(
                            id = UUID.randomUUID().toString(),
                            path = path,
                            name = name,
                            sizeBytes = size,
                            lastModifiedMs = mod,
                            category = JunkCategory.EMPTY_AND_TEMP,
                            detail = detail,
                            selected = true
                        )
                    }
                    isMessagingJunkPath(lowerPath) -> {
                        val detail = when {
                            lowerPath.contains("/sent/") -> "Messaging Sent media"
                            lowerPath.contains("voice notes") -> "Messaging Voice Note"
                            lowerPath.contains(".statuses") -> "Messaging Status cache"
                            else -> "Messaging media folder"
                        }
                        results += JunkItem(
                            id = UUID.randomUUID().toString(),
                            path = path,
                            name = name,
                            sizeBytes = size,
                            lastModifiedMs = mod,
                            category = JunkCategory.MESSAGING_MEDIA,
                            detail = detail,
                            selected = lowerPath.contains("/sent/") || lowerPath.contains(".statuses")
                        )
                    }
                    (lowerPath.contains("/screenshots/") || name.lowercase().startsWith("screenshot")) &&
                        mod in 1L until screenshotCutoff -> {
                        results += JunkItem(
                            id = UUID.randomUUID().toString(),
                            path = path,
                            name = name,
                            sizeBytes = size,
                            lastModifiedMs = mod,
                            category = JunkCategory.OLD_SCREENSHOTS,
                            detail = "Screenshot from ${Formatters.formatRelativeTime(mod)}",
                            selected = false
                        )
                    }
                    lowerPath.contains("/download/") && mod in 1L until downloadCutoff -> {
                        results += JunkItem(
                            id = UUID.randomUUID().toString(),
                            path = path,
                            name = name,
                            sizeBytes = size,
                            lastModifiedMs = mod,
                            category = JunkCategory.OLD_DOWNLOADS,
                            detail = "Download untouched since ${Formatters.formatRelativeTime(mod)}",
                            selected = false
                        )
                    }
                }
            }
        }

        // CorpseFinder: cross-reference installed packages vs Android/data, Android/obb, Android/media
        results += scanOrphanCorpses(installedPackages.keys, ::isExcluded)

        results.sortedByDescending { it.sizeBytes }
    }

    private suspend fun scanOrphanCorpses(
        installedPkgs: Set<String>,
        isExcluded: (String) -> Boolean
    ): List<JunkItem> {
        val corpses = mutableListOf<JunkItem>()
        val externalRoot = Environment.getExternalStorageDirectory()?.absolutePath ?: "/sdcard"
        val candidateParents = listOf(
            "$externalRoot/Android/data",
            "$externalRoot/Android/obb",
            "$externalRoot/Android/media"
        )
        val systemIgnore = setOf(".nomedia", "com.google.android.gms", "com.android.providers.media")

        for (parentPath in candidateParents) {
            val parentDir = File(parentPath)
            val directEntries = parentDir.listFiles()?.map { it.name }
            val names: List<String> = when {
                directEntries != null -> directEntries
                shizuku.state.value == ShizukuState.READY -> shizuku.listDirectory(parentPath)
                else -> emptyList()
            }

            for (entryName in names) {
                if (entryName in systemIgnore || !entryName.contains('.')) continue
                if (entryName in installedPkgs) continue
                val fullPath = "$parentPath/$entryName"
                if (isExcluded(fullPath)) continue

                val file = File(fullPath)
                val size = if (file.exists() && file.canRead()) {
                    computeDirSize(file)
                } else if (shizuku.state.value == ShizukuState.READY) {
                    parseDuBytes(shizuku.execShell("du -sk \"$fullPath\"").output)
                } else {
                    0L
                }

                corpses += JunkItem(
                    id = UUID.randomUUID().toString(),
                    path = fullPath,
                    name = entryName,
                    sizeBytes = size,
                    lastModifiedMs = file.lastModified(),
                    category = JunkCategory.ORPHAN_CORPSES,
                    detail = "Orphaned folder in ${parentDir.name} (app uninstalled)",
                    isDirectory = true,
                    selected = true
                )
            }
        }
        return corpses
    }

    suspend fun cleanItems(
        items: List<JunkItem>,
        dryRun: Boolean,
        moveToTrash: Boolean,
        retentionDays: Int
    ): CleanExecutionResult = withContext(Dispatchers.IO) {
        if (items.isEmpty()) {
            return@withContext CleanExecutionResult(0, 0L, dryRun, moveToTrash, 0)
        }
        if (dryRun) {
            val total = items.sumOf { it.sizeBytes }
            db.recordScanHistory("Dry-Run Preview", items.size, total, wasDryRun = true)
            return@withContext CleanExecutionResult(items.size, total, wasDryRun = true, movedToTrash = false, failures = 0)
        }

        var cleanedCount = 0
        var reclaimedBytes = 0L
        var failures = 0
        val now = System.currentTimeMillis()
        val expiresAt = now + retentionDays.coerceAtLeast(1) * DAY_MS

        for (item in items) {
            if (db.isPathWhitelisted(item.path)) continue
            val target = File(item.path)

            val success = if (!target.exists() && shizuku.state.value == ShizukuState.READY && item.category == JunkCategory.ORPHAN_CORPSES) {
                shizuku.execShell("rm -rf \"${item.path.replace("\"", "")}\"").isSuccess
            } else if (target.isDirectory) {
                if (item.category == JunkCategory.ORPHAN_CORPSES && !target.deleteRecursively()) {
                    if (shizuku.state.value == ShizukuState.READY) {
                        shizuku.execShell("rm -rf \"${item.path.replace("\"", "")}\"").isSuccess
                    } else false
                } else {
                    target.deleteRecursively()
                }
            } else if (moveToTrash && target.exists()) {
                val staged = File(trashDir, "${now}_${UUID.randomUUID().toString().take(6)}_${target.name}")
                val moved = runCatching {
                    target.copyTo(staged, overwrite = true)
                    target.delete()
                }.getOrDefault(false)
                if (moved) {
                    db.insertTrashEntry(
                        TrashEntry(
                            id = 0L,
                            originalPath = item.path,
                            trashedPath = staged.absolutePath,
                            displayName = item.name,
                            sizeBytes = item.sizeBytes,
                            category = item.category.title,
                            trashedAtMs = now,
                            expiresAtMs = expiresAt
                        )
                    )
                    true
                } else false
            } else {
                target.delete()
            }

            if (success) {
                cleanedCount++
                reclaimedBytes += item.sizeBytes
            } else {
                failures++
            }
        }

        db.recordScanHistory("Storage Clean", cleanedCount, reclaimedBytes, wasDryRun = false)
        CleanExecutionResult(cleanedCount, reclaimedBytes, wasDryRun = false, movedToTrash = moveToTrash, failures = failures)
    }

    suspend fun restoreTrashEntry(entry: TrashEntry): Boolean = withContext(Dispatchers.IO) {
        val staged = File(entry.trashedPath)
        val original = File(entry.originalPath)
        if (!staged.exists()) {
            db.deleteTrashEntry(entry.id)
            return@withContext false
        }
        val restored = runCatching {
            original.parentFile?.mkdirs()
            staged.copyTo(original, overwrite = true)
            staged.delete()
        }.getOrDefault(false)
        if (restored) {
            db.deleteTrashEntry(entry.id)
        }
        restored
    }

    suspend fun purgeTrashEntry(entry: TrashEntry): Boolean = withContext(Dispatchers.IO) {
        val staged = File(entry.trashedPath)
        if (staged.exists()) staged.delete()
        db.deleteTrashEntry(entry.id)
        true
    }

    suspend fun purgeExpiredTrash(): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val expired = db.getTrashEntries().filter { it.expiresAtMs <= now }
        expired.forEach { purgeTrashEntry(it) }
        expired.size
    }

    private fun queryTotalAndFreeBytes(): Pair<Long, Long> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val stats = context.getSystemService(StorageStatsManager::class.java)
                val total = stats.getTotalBytes(StorageManager.UUID_DEFAULT)
                val free = stats.getFreeBytes(StorageManager.UUID_DEFAULT)
                total to free
            } else {
                val stat = StatFs(Environment.getDataDirectory().path)
                stat.totalBytes to stat.availableBytes
            }
        } catch (_: Throwable) {
            val stat = StatFs(Environment.getDataDirectory().path)
            stat.totalBytes to stat.availableBytes
        }
    }

    private fun queryMediaStoreSum(uri: android.net.Uri): Long {
        var total = 0L
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                if (idx >= 0) {
                    while (cursor.moveToNext()) {
                        total += cursor.getLong(idx).coerceAtLeast(0L)
                    }
                }
            }
            total
        } catch (_: Throwable) {
            0L
        }
    }

    private fun queryFileExtensionSum(extensions: Set<String>): Long {
        val root = Environment.getExternalStorageDirectory() ?: return 0L
        if (!root.exists() || !root.canRead()) return 0L
        var sum = 0L
        walkStorage(root, maxDepth = 5) { file ->
            if (!file.isDirectory && file.extension.lowercase() in extensions) {
                sum += file.length()
            }
        }
        return sum
    }

    private fun queryInstalledAppsTotalBytes(): Long {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return 0L
        return try {
            val stats = context.getSystemService(StorageStatsManager::class.java)
            val userHandle = android.os.Process.myUserHandle()
            val pkgs = context.packageManager.getInstalledApplications(0)
            var sum = 0L
            for (app in pkgs) {
                runCatching {
                    val s = stats.queryStatsForPackage(StorageManager.UUID_DEFAULT, app.packageName, userHandle)
                    sum += s.appBytes + s.dataBytes + s.cacheBytes
                }
            }
            sum
        } catch (_: Throwable) {
            0L
        }
    }

    private fun getInstalledPackageVersions(): Map<String, Long> {
        val map = mutableMapOf<String, Long>()
        val pkgs = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstalledPackages(0)
            }
        }.getOrDefault(emptyList())
        for (info in pkgs) {
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            map[info.packageName] = code
        }
        return map
    }

    private fun evaluateApkStatus(file: File, installed: Map<String, Long>): String {
        if (file.extension.lowercase() != "apk") return "Split/bundle installer (${file.extension.uppercase()})"
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageArchiveInfo(file.absolutePath, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
            }
        }.getOrNull() ?: return "Unparsed or corrupt APK"

        val pkg = info.packageName
        val archiveVer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        val installedVer = installed[pkg]
        return when {
            installedVer == null -> "Not installed ($pkg v$archiveVer)"
            installedVer > archiveVer -> "Outdated installer (installed v$installedVer > v$archiveVer)"
            installedVer == archiveVer -> "Installed (same version v$archiveVer)"
            else -> "Newer update APK ($pkg v$archiveVer > v$installedVer)"
        }
    }

    private fun isMessagingJunkPath(lowerPath: String): Boolean {
        val isWhatsApp = lowerPath.contains("whatsapp/media/")
        val isTelegram = lowerPath.contains("/telegram/")
        if (!isWhatsApp && !isTelegram) return false
        return lowerPath.contains("/sent/") ||
            lowerPath.contains("voice notes") ||
            lowerPath.contains(".statuses") ||
            lowerPath.contains("whatsapp video") ||
            lowerPath.contains("whatsapp images") ||
            lowerPath.contains("telegram video") ||
            lowerPath.contains("telegram images")
    }

    private fun walkStorage(dir: File, maxDepth: Int, depth: Int = 0, onFile: (File) -> Unit) {
        if (depth > maxDepth) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            onFile(child)
            if (child.isDirectory) {
                walkStorage(child, maxDepth, depth + 1, onFile)
            }
        }
    }

    private fun computeDirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        var sum = 0L
        dir.listFiles()?.forEach { sum += computeDirSize(it) }
        return sum
    }

    private fun isProtectedSystemFolder(path: String, rootPath: String): Boolean {
        val rel = path.removePrefix(rootPath).trimStart('/')
        return rel in PROTECTED_ROOT_DIRS
    }

    private fun parseDuBytes(output: String): Long {
        val kb = output.trim().split(Regex("\\s+")).firstOrNull()?.toLongOrNull() ?: 0L
        return kb * 1024L
    }

    companion object {
        private const val DAY_MS = 86_400_000L
        private val PROTECTED_ROOT_DIRS = setOf(
            "Android",
            "Android/media",
            "Android/data",
            "Android/obb",
            "Alarms",
            "Audiobooks",
            "DCIM",
            "Documents",
            "Download",
            "Movies",
            "Music",
            "Notifications",
            "Pictures",
            "Podcasts",
            "Recordings",
            "Ringtones"
        )
    }
}
