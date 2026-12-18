package com.sweepcore.cleaner.core.data.apps

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.storage.StorageManager
import com.sweepcore.cleaner.core.data.db.SweepCoreDatabase
import com.sweepcore.cleaner.core.data.shizuku.ShellResult
import com.sweepcore.cleaner.core.data.shizuku.ShizukuBridge
import com.sweepcore.cleaner.core.model.AppSortOption
import com.sweepcore.cleaner.core.model.DebloatPackageItem
import com.sweepcore.cleaner.core.model.DebloatRisk
import com.sweepcore.cleaner.core.model.InstalledAppInfo
import com.sweepcore.cleaner.core.model.UadEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class AppManagerRepository(
    private val context: Context,
    private val db: SweepCoreDatabase,
    private val shizuku: ShizukuBridge
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cachedUadMap: Map<String, UadEntry>? = null

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun getInstalledApps(
        includeSystem: Boolean,
        sortOption: AppSortOption
    ): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val storageStats = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(StorageStatsManager::class.java)
        } else null
        val usageMap = queryUsageLastUsedMap()
        val userHandle = Process.myUserHandle()

        val pkgs = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }
        }.getOrDefault(emptyList())

        val apps = pkgs.mapNotNull { pkgInfo ->
            val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (!includeSystem && isSystem) return@mapNotNull null

            val apkFile = appInfo.sourceDir?.let { File(it) }
            var apkBytes = apkFile?.length() ?: 0L
            var dataBytes = 0L
            var cacheBytes = 0L

            if (storageStats != null) {
                runCatching {
                    val s = storageStats.queryStatsForPackage(
                        StorageManager.UUID_DEFAULT,
                        pkgInfo.packageName,
                        userHandle
                    )
                    apkBytes = s.appBytes
                    dataBytes = s.dataBytes
                    cacheBytes = s.cacheBytes
                }
            }

            val installSource = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    pm.getInstallSourceInfo(pkgInfo.packageName).installingPackageName
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstallerPackageName(pkgInfo.packageName)
                }
            }.getOrNull() ?: "Sideloaded / System"

            val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }

            InstalledAppInfo(
                packageName = pkgInfo.packageName,
                label = appInfo.loadLabel(pm).toString(),
                versionName = pkgInfo.versionName ?: "?",
                versionCode = vCode,
                apkSizeBytes = apkBytes,
                dataSizeBytes = dataBytes,
                cacheSizeBytes = cacheBytes,
                lastUsedMs = usageMap[pkgInfo.packageName] ?: 0L,
                installSource = friendlyInstallerName(installSource),
                targetSdk = appInfo.targetSdkVersion,
                isSystemApp = isSystem,
                isEnabled = appInfo.enabled,
                apkPath = appInfo.sourceDir ?: ""
            )
        }

        when (sortOption) {
            AppSortOption.TOTAL_SIZE -> apps.sortedByDescending { it.totalSizeBytes }
            AppSortOption.CACHE_SIZE -> apps.sortedByDescending { it.cacheSizeBytes }
            AppSortOption.LAST_USED -> apps.sortedBy { it.lastUsedMs }
            AppSortOption.NAME -> apps.sortedBy { it.label.lowercase() }
            AppSortOption.TARGET_SDK -> apps.sortedBy { it.targetSdk }
        }
    }

    suspend fun getDebloatCatalog(): List<DebloatPackageItem> = withContext(Dispatchers.IO) {
        val uad = loadUadMap()
        val pm = context.packageManager

        val activePackages = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }
        }.getOrDefault(emptyList()).associateBy { it.packageName }

        val allKnownPackages = runCatching {
            val flag = PackageManager.MATCH_UNINSTALLED_PACKAGES.toLong()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flag))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(PackageManager.MATCH_UNINSTALLED_PACKAGES)
            }
        }.getOrDefault(emptyList())

        val results = mutableListOf<DebloatPackageItem>()
        for (pkgInfo in allKnownPackages) {
            val appInfo = pkgInfo.applicationInfo ?: continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val uadEntry = uad[pkgInfo.packageName]
            if (!isSystem && uadEntry == null) continue

            val isActive = activePackages.containsKey(pkgInfo.packageName)
            val risk = when (uadEntry?.removal?.lowercase()) {
                "recommended" -> DebloatRisk.RECOMMENDED
                "advanced" -> DebloatRisk.ADVANCED
                "unsafe" -> DebloatRisk.UNSAFE
                else -> DebloatRisk.EXPERT
            }

            results += DebloatPackageItem(
                packageName = pkgInfo.packageName,
                appLabel = appInfo.loadLabel(pm).toString(),
                vendorList = uadEntry?.list ?: if (isSystem) "System" else "User",
                risk = risk,
                description = uadEntry?.description?.ifBlank { null }
                    ?: "No UAD safety note found for this system package. Review carefully before disabling.",
                isInstalledForUser = isActive,
                isEnabled = appInfo.enabled,
                dependencies = uadEntry?.dependencies ?: emptyList()
            )
        }

        results.sortedWith(
            compareBy<DebloatPackageItem> { it.risk.ordinal }
                .thenByDescending { it.isInstalledForUser && it.isEnabled }
                .thenBy { it.appLabel.lowercase() }
        )
    }

    suspend fun uninstallBloatForUser(packageName: String, label: String): ShellResult {
        val result = shizuku.uninstallForUser(packageName)
        if (result.isSuccess) {
            db.logDebloatAction(packageName, label, "Uninstalled for User 0")
        }
        return result
    }

    suspend fun disableBloat(packageName: String, label: String): ShellResult {
        val result = shizuku.disableForUser(packageName)
        if (result.isSuccess) {
            db.logDebloatAction(packageName, label, "Disabled")
        }
        return result
    }

    suspend fun restoreBloat(packageName: String): ShellResult {
        val result = shizuku.restorePackage(packageName)
        if (result.isSuccess) {
            db.removeDebloatLogsForPackage(packageName)
        }
        return result
    }

    suspend fun trimAllCachesViaShizuku(): ShellResult = shizuku.trimAllCaches()

    suspend fun exportApk(app: InstalledAppInfo): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val src = File(app.apkPath)
            require(src.exists()) { "APK source file inaccessible" }
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val exportDir = File(downloadsDir, "SweepCore/Exports").apply { mkdirs() }
            val safeName = app.label.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val dest = File(exportDir, "${safeName}_v${app.versionName}.apk")
            src.copyTo(dest, overwrite = true)
            dest.absolutePath
        }
    }

    fun requestStandardUninstall(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun loadUadMap(): Map<String, UadEntry> {
        cachedUadMap?.let { return it }
        return runCatching {
            context.assets.open("uad_lists.json").bufferedReader().use { reader ->
                json.decodeFromString<Map<String, UadEntry>>(reader.readText())
            }
        }.getOrDefault(emptyMap()).also {
            cachedUadMap = it
        }
    }

    private fun queryUsageLastUsedMap(): Map<String, Long> {
        if (!hasUsageStatsPermission()) return emptyMap()
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val stats = usm.queryUsageStats(
                UsageStatsManager.INTERVAL_BEST,
                now - 1000L * 60 * 60 * 24 * 365,
                now
            )
            stats.groupBy { it.packageName }.mapValues { (_, entries) ->
                entries.maxOfOrNull { it.lastTimeUsed } ?: 0L
            }
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun friendlyInstallerName(pkg: String): String = when (pkg) {
        "com.android.vending" -> "Google Play"
        "com.amazon.venezia" -> "Amazon Appstore"
        "org.fdroid.fdroid" -> "F-Droid"
        "com.sec.android.app.samsungapps" -> "Galaxy Store"
        "com.google.android.packageinstaller", "com.android.packageinstaller" -> "Package Installer"
        else -> pkg
    }
}
