package com.sweepcore.cleaner.core.data.health

import android.Manifest
import android.app.usage.UsageStatsManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.TrafficStats
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import com.sweepcore.cleaner.core.model.BatteryHealthSnapshot
import com.sweepcore.cleaner.core.model.BatteryHogApp
import com.sweepcore.cleaner.core.model.PermissionAuditEntry
import com.sweepcore.cleaner.core.model.StorageHealthSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

class DeviceHealthRepository(private val context: Context) {

    fun getBatteryHealth(): BatteryHealthSnapshot {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (level >= 0 && scale > 0) (level * 100) / scale else 0

        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10f
        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val healthCode = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val statusCode = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val pluggedCode = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Li-ion"

        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val currentUa = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val currentMa = if (currentUa != Int.MIN_VALUE) abs(currentUa) / 1000 else 0
        val watts = (voltageMv / 1000f) * (currentMa / 1000f)

        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheating"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded / Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }

        val statusLabel = when (statusCode) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }

        val pluggedLabel = when (pluggedCode) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC Fast/Wall"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "On Battery"
        }

        return BatteryHealthSnapshot(
            levelPercent = percent,
            temperatureC = tempC,
            voltageMv = voltageMv,
            currentMa = currentMa,
            estimatedWatts = watts,
            healthLabel = healthLabel,
            statusLabel = statusLabel,
            pluggedLabel = pluggedLabel,
            technology = tech
        )
    }

    fun getStorageHealth(): StorageHealthSnapshot {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val avail = stat.availableBytes
        val usedFraction = if (total > 0L) (total - avail).toFloat() / total.toFloat() else 0f

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val thermalLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when (pm.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Cool (Normal)"
                PowerManager.THERMAL_STATUS_LIGHT -> "Warm (Light)"
                PowerManager.THERMAL_STATUS_MODERATE -> "Elevated (Moderate)"
                PowerManager.THERMAL_STATUS_SEVERE -> "Hot (Throttling)"
                PowerManager.THERMAL_STATUS_CRITICAL,
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Critical Thermal Load"
                else -> "Normal"
            }
        } else {
            "Normal"
        }

        val advice = when {
            usedFraction > 0.90f -> "Flash storage is >90% full — UFS/eMMC write amplification slows down Android. Free at least 10–15% space."
            usedFraction > 0.80f -> "Storage is >80% full. Clearing duplicate media and obsolete APKs will help maintain smooth I/O."
            else -> "Healthy free headroom for Android TRIM & smooth app updates."
        }

        return StorageHealthSnapshot(
            totalBytes = total,
            availableBytes = avail,
            usedFraction = usedFraction,
            thermalStatusLabel = thermalLabel,
            statusAdvice = advice
        )
    }

    suspend fun getBatteryAndDataHogs(): List<BatteryHogApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val usageList = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_WEEKLY, now - 7L * 86_400_000L, now)
        }.getOrDefault(emptyList())
        val usageByPkg = usageList.groupBy { it.packageName }.mapValues { (_, items) ->
            items.sumOf { it.totalTimeInForeground }
        }

        val pkgs = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(0)
            }
        }.getOrDefault(emptyList())

        pkgs.filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .mapNotNull { app ->
                val fgMs = usageByPkg[app.packageName] ?: 0L
                val rx = TrafficStats.getUidRxBytes(app.uid).coerceAtLeast(0L)
                val tx = TrafficStats.getUidTxBytes(app.uid).coerceAtLeast(0L)
                val totalTraffic = rx + tx
                if (fgMs <= 0L && totalTraffic <= 0L) return@mapNotNull null
                BatteryHogApp(
                    packageName = app.packageName,
                    label = app.loadLabel(pm).toString(),
                    foregroundTimeMs = fgMs,
                    rxTxBytes = totalTraffic
                )
            }
            .sortedByDescending { it.foregroundTimeMs + (it.rxTxBytes / 1024L) }
            .take(25)
    }

    suspend fun auditSensitivePermissions(): List<PermissionAuditEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val usageMap = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, now - 365L * 86_400_000L, now)
                .groupBy { it.packageName }
                .mapValues { (_, list) -> list.maxOfOrNull { it.lastTimeUsed } ?: 0L }
        }.getOrDefault(emptyMap())

        val pkgs = runCatching {
            val flags = PackageManager.GET_PERMISSIONS
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(flags)
            }
        }.getOrDefault(emptyList())

        val watched = mapOf(
            Manifest.permission.ACCESS_BACKGROUND_LOCATION to "Background Location",
            Manifest.permission.ACCESS_FINE_LOCATION to "Precise Location",
            Manifest.permission.CAMERA to "Camera",
            Manifest.permission.RECORD_AUDIO to "Microphone",
            Manifest.permission.SYSTEM_ALERT_WINDOW to "Draw Over Apps",
            Manifest.permission.PACKAGE_USAGE_STATS to "Usage Access"
        )

        pkgs.mapNotNull { info ->
            val appInfo = info.applicationInfo ?: return@mapNotNull null
            if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) return@mapNotNull null
            if (info.packageName == context.packageName) return@mapNotNull null

            val perms = info.requestedPermissions ?: return@mapNotNull null
            val flags = info.requestedPermissionsFlags ?: return@mapNotNull null
            val grantedSensitive = mutableListOf<String>()
            for (i in perms.indices) {
                val label = watched[perms[i]] ?: continue
                val granted = (flags.getOrNull(i) ?: 0) and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
                if (granted) grantedSensitive += label
            }
            if (grantedSensitive.isEmpty()) return@mapNotNull null

            val lastUsed = usageMap[info.packageName] ?: 0L
            val daysUnused = if (lastUsed > 0L) ((now - lastUsed) / 86_400_000L).toInt() else 999
            val isDormantRisk = daysUnused >= 30 || grantedSensitive.contains("Background Location")

            PermissionAuditEntry(
                packageName = info.packageName,
                label = appInfo.loadLabel(pm).toString(),
                sensitivePermissions = grantedSensitive.distinct(),
                daysSinceLastUsed = daysUnused,
                isDormantRisk = isDormantRisk
            )
        }.sortedWith(compareByDescending<PermissionAuditEntry> { it.isDormantRisk }.thenByDescending { it.sensitivePermissions.size })
    }

    fun clearClipboard(): Boolean {
        return runCatching {
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                cb.clearPrimaryClip()
            } else {
                cb.setPrimaryClip(ClipData.newPlainText("", ""))
            }
            true
        }.getOrDefault(false)
    }

    fun openAppSettings(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openAppNotificationSettings(packageName: String) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openAllFilesAccessSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openUsageAccessSettings() {
        context.startActivity(
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openAccessibilitySettings() {
        context.startActivity(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openBatteryOptimizationSettings() {
        context.startActivity(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
