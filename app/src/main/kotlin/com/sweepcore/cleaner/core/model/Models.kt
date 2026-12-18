package com.sweepcore.cleaner.core.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

enum class StorageCategoryType(val label: String) {
    APPS("Apps"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    DOCUMENTS("Documents"),
    APKS("APKs"),
    ARCHIVES("Archives"),
    OTHER("Other & System")
}

data class StorageCategorySlice(
    val type: StorageCategoryType,
    val bytes: Long
)

data class StorageOverview(
    val totalBytes: Long,
    val usedBytes: Long,
    val freeBytes: Long,
    val slices: List<StorageCategorySlice>,
    val quickCleanCards: List<QuickCleanSummary>
)

@Immutable
data class QuickCleanSummary(
    val category: JunkCategory,
    val title: String,
    val subtitle: String,
    val itemCount: Int,
    val totalBytes: Long
)

enum class JunkCategory(val title: String, val safeByDefault: Boolean) {
    OBSOLETE_APKS("Obsolete APKs", true),
    EMPTY_AND_TEMP("Empty Folders & Temp", true),
    MESSAGING_MEDIA("Messaging Media", false),
    OLD_SCREENSHOTS("Old Screenshots", false),
    OLD_DOWNLOADS("Forgotten Downloads", false),
    ORPHAN_CORPSES("Uninstalled App Corpses", true)
}

@Immutable
data class JunkItem(
    val id: String,
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val category: JunkCategory,
    val detail: String,
    val isDirectory: Boolean = false,
    val selected: Boolean = category.safeByDefault
)

enum class MediaGroupType(val label: String) {
    EXACT_DUPLICATE("Exact Duplicates"),
    SIMILAR_BURST("Similar / Burst"),
    BLURRY_PHOTO("Blurry Shots"),
    DARK_PHOTO("Dark / Underexposed")
}

@Immutable
data class MediaCandidate(
    val id: Long,
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val dateTakenMs: Long,
    val width: Int,
    val height: Int,
    val isVideo: Boolean = false,
    val qualityScore: Float = 0f,
    val selectedForRemoval: Boolean = false
)

@Immutable
data class DuplicateGroup(
    val groupId: String,
    val type: MediaGroupType,
    val title: String,
    val items: List<MediaCandidate>,
    val reclaimableBytes: Long
)

@Immutable
data class CompressionPreview(
    val sourcePath: String,
    val fileName: String,
    val originalBytes: Long,
    val estimatedBytes: Long,
    val width: Int,
    val height: Int,
    val hasGpsExif: Boolean,
    val isVideo: Boolean
)

@Immutable
data class StorageNode(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val isDirectory: Boolean,
    val childCount: Int = 0,
    val children: List<StorageNode> = emptyList()
)

enum class ShizukuState(val label: String) {
    UNAVAILABLE("Shizuku Not Installed"),
    NOT_RUNNING("Shizuku Service Stopped"),
    PERMISSION_REQUIRED("Permission Required"),
    READY("Shizuku Active (ADB Mode)")
}

enum class AppSortOption(val label: String) {
    TOTAL_SIZE("Total Size"),
    CACHE_SIZE("Cache Size"),
    LAST_USED("Least Recently Used"),
    NAME("Name"),
    TARGET_SDK("Lowest Target SDK")
}

@Immutable
data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val apkSizeBytes: Long,
    val dataSizeBytes: Long,
    val cacheSizeBytes: Long,
    val lastUsedMs: Long,
    val installSource: String,
    val targetSdk: Int,
    val isSystemApp: Boolean,
    val isEnabled: Boolean,
    val apkPath: String
) {
    val totalSizeBytes: Long get() = apkSizeBytes + dataSizeBytes + cacheSizeBytes
}

enum class DebloatRisk(val label: String) {
    RECOMMENDED("Recommended"),
    ADVANCED("Advanced"),
    EXPERT("Expert"),
    UNSAFE("Unsafe")
}

@Serializable
data class UadEntry(
    val list: String = "Misc",
    val description: String = "",
    val dependencies: List<String> = emptyList(),
    val neededBy: List<String> = emptyList(),
    val labels: List<String> = emptyList(),
    val removal: String = "Expert"
)

@Immutable
data class DebloatPackageItem(
    val packageName: String,
    val appLabel: String,
    val vendorList: String,
    val risk: DebloatRisk,
    val description: String,
    val isInstalledForUser: Boolean,
    val isEnabled: Boolean,
    val dependencies: List<String>
)

data class DebloatLogItem(
    val id: Long,
    val packageName: String,
    val appLabel: String,
    val action: String,
    val timestampMs: Long
)

data class BatteryHealthSnapshot(
    val levelPercent: Int,
    val temperatureC: Float,
    val voltageMv: Int,
    val currentMa: Int,
    val estimatedWatts: Float,
    val healthLabel: String,
    val statusLabel: String,
    val pluggedLabel: String,
    val technology: String
)

data class StorageHealthSnapshot(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedFraction: Float,
    val thermalStatusLabel: String,
    val statusAdvice: String
)

data class BatteryHogApp(
    val packageName: String,
    val label: String,
    val foregroundTimeMs: Long,
    val rxTxBytes: Long
)

data class PermissionAuditEntry(
    val packageName: String,
    val label: String,
    val sensitivePermissions: List<String>,
    val daysSinceLastUsed: Int,
    val isDormantRisk: Boolean
)

data class TrashEntry(
    val id: Long,
    val originalPath: String,
    val trashedPath: String,
    val displayName: String,
    val sizeBytes: Long,
    val category: String,
    val trashedAtMs: Long,
    val expiresAtMs: Long
)

data class WhitelistRule(
    val id: Long,
    val pattern: String,
    val note: String,
    val createdAtMs: Long
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

data class CleanScheduleConfig(
    val dryRunMode: Boolean = false,
    val trashRetentionDays: Int = 7,
    val screenshotAgeDays: Int = 30,
    val downloadAgeDays: Int = 60,
    val jpegQuality: Int = 82,
    val stripExifByDefault: Boolean = true,
    val autoCleanEnabled: Boolean = false,
    val autoCleanIntervalDays: Int = 7,
    val autoCleanApks: Boolean = true,
    val autoCleanEmptyTemp: Boolean = true,
    val autoPurgeExpiredTrash: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val dynamicPaletteKey: String = "wallpaper_auto",
    val includePreReleases: Boolean = true,
    val moveToTrashByDefault: Boolean = true,
    val autoCheckUpdatesOnLaunch: Boolean = false,
    val hasCompletedOnboarding: Boolean = false
)

@Serializable
data class GitHubReleaseAssetDto(
    val name: String = "",
    val size: Long = 0L,
    val browser_download_url: String = "",
    val content_type: String = ""
)

@Serializable
data class GitHubReleaseDto(
    val tag_name: String = "",
    val name: String = "",
    val body: String = "",
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val published_at: String = "",
    val html_url: String = "",
    val assets: List<GitHubReleaseAssetDto> = emptyList()
)

data class AppUpdateInfo(
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val isPreRelease: Boolean,
    val publishedAt: String,
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val isNewerThanInstalled: Boolean,
    val htmlUrl: String
)

@Immutable
data class LocalApkInfo(
    val path: String,
    val fileName: String,
    val packageName: String,
    val appLabel: String,
    val versionName: String,
    val versionCode: Long,
    val minSdk: Int,
    val targetSdk: Int,
    val sizeBytes: Long,
    val installedVersionCode: Long?,
    val lastModifiedMs: Long
)

enum class SecurityRiskLevel(val label: String) {
    HIGH("High Risk"),
    MEDIUM("Medium Risk"),
    LOW("Advisory"),
    SAFE("Verified Safe")
}

@Immutable
data class SecurityScanItem(
    val packageName: String,
    val appLabel: String,
    val versionName: String,
    val installSource: String,
    val riskLevel: SecurityRiskLevel,
    val reasons: List<String>,
    val targetSdk: Int,
    val isSideloaded: Boolean
)

@Immutable
data class InstalledPaymentApp(
    val packageName: String,
    val label: String,
    val installer: String,
    val isTrustedStore: Boolean
)

@Immutable
data class PaymentEnvironmentReport(
    val isSafe: Boolean,
    val overlayApps: List<String>,
    val accessibilityServices: List<String>,
    val adbEnabled: Boolean,
    val devOptionsEnabled: Boolean,
    val vpnActive: Boolean,
    val wifiSummary: String,
    val paymentApps: List<InstalledPaymentApp>
)

@Immutable
data class AutoLaunchApp(
    val packageName: String,
    val label: String,
    val receiverCount: Int,
    val isBackgroundRestricted: Boolean
)

@Immutable
data class NetworkDiagnosticsSnapshot(
    val transportLabel: String,
    val linkDetails: String,
    val linkSpeedMbps: Int,
    val signalDbm: Int,
    val vpnActive: Boolean,
    val dnsLatencyMs: Long,
    val tcpLatencyMs: Long
)

@Immutable
data class DeviceHealthScore(
    val totalScore: Int,
    val gradeLabel: String,
    val storageScore: Int,
    val securityScore: Int,
    val startupScore: Int,
    val paymentScore: Int,
    val summary: String
)

enum class HealthCategory(val title: String) {
    STORAGE("Storage Health"),
    SECURITY("Security Shield"),
    STARTUP("Auto-Launch & Startup"),
    PAYMENT("Payment Environment")
}

@Immutable
data class OptimizeStepItem(
    val label: String,
    val detail: String = "",
    val isDone: Boolean = false,
    val isActive: Boolean = false
)

data class ScanHistoryEntry(
    val id: Long,
    val timestampMs: Long,
    val actionLabel: String,
    val itemsAffected: Int,
    val bytesReclaimed: Long,
    val wasDryRun: Boolean
)
