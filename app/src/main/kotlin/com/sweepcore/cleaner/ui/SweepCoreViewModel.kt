package com.sweepcore.cleaner.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sweepcore.cleaner.SweepCoreApp
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.data.accessibility.CacheCleanerAccessibilityService
import com.sweepcore.cleaner.core.data.media.FilePreviewHelper
import com.sweepcore.cleaner.core.data.update.ApkInstallOutcome
import com.sweepcore.cleaner.core.model.AppSortOption
import com.sweepcore.cleaner.core.model.AppUpdateInfo
import com.sweepcore.cleaner.core.model.BatteryHealthSnapshot
import com.sweepcore.cleaner.core.model.BatteryHogApp
import com.sweepcore.cleaner.core.model.CleanScheduleConfig
import com.sweepcore.cleaner.core.model.CompressionPreview
import com.sweepcore.cleaner.core.model.DebloatLogItem
import com.sweepcore.cleaner.core.model.DebloatPackageItem
import com.sweepcore.cleaner.core.model.DebloatRisk
import com.sweepcore.cleaner.core.model.DuplicateGroup
import com.sweepcore.cleaner.core.model.InstalledAppInfo
import com.sweepcore.cleaner.core.model.JunkCategory
import com.sweepcore.cleaner.core.model.JunkItem
import com.sweepcore.cleaner.core.model.LocalApkInfo
import com.sweepcore.cleaner.core.model.MediaCandidate
import com.sweepcore.cleaner.core.model.PermissionAuditEntry
import com.sweepcore.cleaner.core.model.ScanHistoryEntry
import com.sweepcore.cleaner.core.model.ShizukuState
import com.sweepcore.cleaner.core.model.StorageHealthSnapshot
import com.sweepcore.cleaner.core.model.StorageNode
import com.sweepcore.cleaner.core.model.StorageOverview
import com.sweepcore.cleaner.core.model.ThemeMode
import com.sweepcore.cleaner.core.model.TrashEntry
import com.sweepcore.cleaner.core.model.WhitelistRule
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SweepUiState(
    val isScanningStorage: Boolean = false,
    val isScanningMedia: Boolean = false,
    val isLoadingApps: Boolean = false,
    val isLoadingHealth: Boolean = false,
    val hasAllFilesAccess: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val shizukuState: ShizukuState = ShizukuState.UNAVAILABLE,
    val accessibilityConnected: Boolean = false,
    val storageOverview: StorageOverview? = null,
    val junkItems: List<JunkItem> = emptyList(),
    val selectedJunkCategory: JunkCategory? = null,
    val trashEntries: List<TrashEntry> = emptyList(),
    val whitelistRules: List<WhitelistRule> = emptyList(),
    val scanHistory: List<ScanHistoryEntry> = emptyList(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val samplePhotos: List<MediaCandidate> = emptyList(),
    val compressionPreview: CompressionPreview? = null,
    val storageRootNode: StorageNode? = null,
    val storageNavStack: List<StorageNode> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val includeSystemApps: Boolean = false,
    val appSortOption: AppSortOption = AppSortOption.TOTAL_SIZE,
    val debloatCatalog: List<DebloatPackageItem> = emptyList(),
    val debloatFilterRisk: DebloatRisk? = null,
    val debloatSearch: String = "",
    val debloatLogs: List<DebloatLogItem> = emptyList(),
    val batteryHealth: BatteryHealthSnapshot? = null,
    val storageHealth: StorageHealthSnapshot? = null,
    val batteryHogs: List<BatteryHogApp> = emptyList(),
    val permissionAudits: List<PermissionAuditEntry> = emptyList(),
    val config: CleanScheduleConfig = CleanScheduleConfig(),
    val showWirelessAdbDialog: Boolean = false,
    val canInstallUnknownApps: Boolean = false,
    val isCheckingUpdates: Boolean = false,
    val updateInfo: AppUpdateInfo? = null,
    val updateStatusMessage: String? = null,
    val downloadProgress: Float? = null,
    val downloadedUpdatePath: String? = null,
    val isScanningApks: Boolean = false,
    val localApks: List<LocalApkInfo> = emptyList(),
    val pickedApk: LocalApkInfo? = null
)

class SweepCoreViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SweepCoreApp
    private val container = app.container

    private val _uiState = MutableStateFlow(SweepUiState())
    val uiState: StateFlow<SweepUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            container.preferences.configFlow.collect { cfg ->
                _uiState.update { it.copy(config = cfg) }
            }
        }
        viewModelScope.launch {
            container.shizukuBridge.state.collect { sState ->
                _uiState.update { it.copy(shizukuState = sState) }
            }
        }
        viewModelScope.launch {
            CacheCleanerAccessibilityService.isConnected.collect { connected ->
                _uiState.update { it.copy(accessibilityConnected = connected) }
            }
        }
        refreshPermissionsAndOverview()
    }

    fun refreshPermissionsAndOverview() {
        container.shizukuBridge.refreshState()
        val allFiles = container.storageScanner.hasAllFilesAccess()
        val usage = container.appManager.hasUsageStatsPermission()
        val canInstall = container.appUpdater.canRequestPackageInstalls()
        _uiState.update {
            it.copy(
                hasAllFilesAccess = allFiles,
                hasUsageStatsAccess = usage,
                canInstallUnknownApps = canInstall,
                trashEntries = container.db.getTrashEntries(),
                whitelistRules = container.db.getWhitelistRules(),
                scanHistory = container.db.getScanHistory(),
                debloatLogs = container.db.getDebloatLogs(),
                batteryHealth = container.deviceHealth.getBatteryHealth(),
                storageHealth = container.deviceHealth.getStorageHealth()
            )
        }
        viewModelScope.launch {
            val overview = container.storageScanner.getStorageOverview(_uiState.value.junkItems)
            _uiState.update { it.copy(storageOverview = overview) }
        }
    }

    fun scanStorageAndJunk() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningStorage = true) }
            val cfg = _uiState.value.config
            val junk = container.storageScanner.scanAllJunk(cfg)
            val overview = container.storageScanner.getStorageOverview(junk)
            _uiState.update {
                it.copy(
                    isScanningStorage = false,
                    junkItems = junk,
                    storageOverview = overview,
                    scanHistory = container.db.getScanHistory()
                )
            }
            val totalSize = junk.sumOf { it.sizeBytes }
            _messages.emit("Found ${junk.size} item(s) (${Formatters.formatBytes(totalSize)})")
        }
    }

    fun selectJunkCategory(category: JunkCategory?) {
        _uiState.update { it.copy(selectedJunkCategory = category) }
    }

    fun toggleJunkSelection(id: String) {
        _uiState.update { state ->
            state.copy(
                junkItems = state.junkItems.map { item ->
                    if (item.id == id) item.copy(selected = !item.selected) else item
                }
            )
        }
    }

    fun selectSafeJunkOnly() {
        _uiState.update { state ->
            state.copy(
                junkItems = state.junkItems.map { item ->
                    item.copy(selected = item.category.safeByDefault)
                }
            )
        }
    }

    fun cleanSelectedJunk(moveToTrash: Boolean? = null) {
        viewModelScope.launch {
            val selected = _uiState.value.junkItems.filter { it.selected }
            if (selected.isEmpty()) {
                _messages.emit("No items selected")
                return@launch
            }
            val cfg = _uiState.value.config
            val result = container.storageScanner.cleanItems(
                items = selected,
                dryRun = cfg.dryRunMode,
                moveToTrash = moveToTrash ?: cfg.moveToTrashByDefault,
                retentionDays = cfg.trashRetentionDays
            )
            val remaining = if (result.wasDryRun) {
                _uiState.value.junkItems
            } else {
                val cleanedIds = selected.map { it.id }.toSet()
                _uiState.value.junkItems.filterNot { it.id in cleanedIds }
            }
            val overview = container.storageScanner.getStorageOverview(remaining)
            _uiState.update {
                it.copy(
                    junkItems = remaining,
                    storageOverview = overview,
                    trashEntries = container.db.getTrashEntries(),
                    scanHistory = container.db.getScanHistory()
                )
            }
            val prefix = if (result.wasDryRun) "Dry-Run preview" else if (result.movedToTrash) "Moved to Trash" else "Deleted"
            _messages.emit("$prefix: ${result.itemsAffected} items (${Formatters.formatBytes(result.bytesReclaimed)})")
        }
    }

    fun quickCleanCategory(category: JunkCategory) {
        viewModelScope.launch {
            val items = _uiState.value.junkItems.filter { it.category == category }
            if (items.isEmpty()) {
                _messages.emit("Run a scan first to detect ${category.title}")
                return@launch
            }
            val cfg = _uiState.value.config
            val res = container.storageScanner.cleanItems(items, cfg.dryRunMode, cfg.moveToTrashByDefault, cfg.trashRetentionDays)
            val remaining = if (res.wasDryRun) _uiState.value.junkItems else _uiState.value.junkItems.filterNot { it.category == category }
            val overview = container.storageScanner.getStorageOverview(remaining)
            _uiState.update {
                it.copy(
                    junkItems = remaining,
                    storageOverview = overview,
                    trashEntries = container.db.getTrashEntries(),
                    scanHistory = container.db.getScanHistory()
                )
            }
            _messages.emit("${category.title}: ${res.itemsAffected} items (${Formatters.formatBytes(res.bytesReclaimed)})")
        }
    }

    fun restoreTrash(entry: TrashEntry) {
        viewModelScope.launch {
            val ok = container.storageScanner.restoreTrashEntry(entry)
            _uiState.update { it.copy(trashEntries = container.db.getTrashEntries()) }
            _messages.emit(if (ok) "Restored ${entry.displayName}" else "Could not restore ${entry.displayName}")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val entries = _uiState.value.trashEntries
            entries.forEach { container.storageScanner.purgeTrashEntry(it) }
            _uiState.update { it.copy(trashEntries = container.db.getTrashEntries()) }
            _messages.emit("Emptied ${entries.size} item(s) from Trash")
        }
    }

    fun addWhitelistRule(pattern: String, note: String) {
        container.db.addWhitelistRule(pattern, note)
        _uiState.update { state ->
            state.copy(
                whitelistRules = container.db.getWhitelistRules(),
                junkItems = state.junkItems.filterNot { container.db.isPathWhitelisted(it.path) }
            )
        }
        viewModelScope.launch { _messages.emit("Added to whitelist: $pattern") }
    }

    fun removeWhitelistRule(id: Long) {
        container.db.deleteWhitelistRule(id)
        _uiState.update { it.copy(whitelistRules = container.db.getWhitelistRules()) }
    }

    // Media Optimizer & Visual Storage Analyzer
    fun scanMediaIssues() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningMedia = true) }
            val res = container.mediaOptimizer.scanMediaIssues()
            _uiState.update {
                it.copy(
                    isScanningMedia = false,
                    duplicateGroups = res.groups,
                    samplePhotos = res.allPhotos
                )
            }
            _messages.emit("Media scan complete: ${res.groups.size} group(s) found")
        }
    }

    fun toggleMediaCandidate(groupId: String, candidateId: Long) {
        _uiState.update { state ->
            state.copy(
                duplicateGroups = state.duplicateGroups.map { grp ->
                    if (grp.groupId != groupId) grp
                    else grp.copy(
                        items = grp.items.map { item ->
                            if (item.id == candidateId) item.copy(selectedForRemoval = !item.selectedForRemoval) else item
                        }
                    )
                }
            )
        }
    }

    fun cleanSelectedMedia() {
        viewModelScope.launch {
            val selected = _uiState.value.duplicateGroups.flatMap { it.items }.filter { it.selectedForRemoval }
            if (selected.isEmpty()) {
                _messages.emit("No media items selected")
                return@launch
            }
            val cfg = _uiState.value.config
            val asJunk = selected.map {
                JunkItem(
                    id = it.id.toString(),
                    path = it.path,
                    name = it.name,
                    sizeBytes = it.sizeBytes,
                    lastModifiedMs = it.dateTakenMs,
                    category = JunkCategory.OLD_SCREENSHOTS,
                    detail = "Media Optimizer",
                    selected = true
                )
            }
            val res = container.storageScanner.cleanItems(asJunk, cfg.dryRunMode, true, cfg.trashRetentionDays)
            if (!res.wasDryRun) {
                scanMediaIssues()
            }
            _uiState.update {
                it.copy(
                    trashEntries = container.db.getTrashEntries(),
                    scanHistory = container.db.getScanHistory()
                )
            }
            _messages.emit("Media cleanup: ${res.itemsAffected} file(s) (${Formatters.formatBytes(res.bytesReclaimed)})")
        }
    }

    fun previewCompression(candidate: MediaCandidate) {
        viewModelScope.launch {
            val preview = container.mediaOptimizer.buildCompressionPreview(
                candidate.path,
                _uiState.value.config.jpegQuality
            )
            _uiState.update { it.copy(compressionPreview = preview) }
        }
    }

    fun updateCompressionQuality(quality: Int) {
        viewModelScope.launch {
            container.preferences.updateConfig { it.copy(jpegQuality = quality) }
            val currentPath = _uiState.value.compressionPreview?.sourcePath ?: return@launch
            val updated = container.mediaOptimizer.buildCompressionPreview(currentPath, quality)
            _uiState.update { it.copy(compressionPreview = updated) }
        }
    }

    fun compressCurrentPreview(overwriteOriginal: Boolean) {
        val preview = _uiState.value.compressionPreview ?: return
        val cfg = _uiState.value.config
        viewModelScope.launch {
            if (cfg.dryRunMode) {
                val estSaved = (preview.originalBytes - preview.estimatedBytes).coerceAtLeast(0L)
                _messages.emit("Dry-Run: Would save ~${Formatters.formatBytes(estSaved)}")
                return@launch
            }
            val res = container.mediaOptimizer.compressPhoto(
                path = preview.sourcePath,
                jpegQuality = cfg.jpegQuality,
                stripExif = cfg.stripExifByDefault,
                overwriteOriginal = overwriteOriginal
            )
            res.onSuccess { (outPath, saved) ->
                _uiState.update { it.copy(compressionPreview = null) }
                _messages.emit("Compressed -> $outPath (saved ${Formatters.formatBytes(saved)})")
            }.onFailure { err ->
                _messages.emit("Compression failed: ${err.message}")
            }
        }
    }

    fun buildStorageTree(path: String? = null) {
        viewModelScope.launch {
            val node = container.mediaOptimizer.buildStorageTree(path)
            _uiState.update { state ->
                val newStack = if (path == null) listOf(node) else state.storageNavStack + node
                state.copy(storageRootNode = node, storageNavStack = newStack)
            }
        }
    }

    fun popStorageTree(): Boolean {
        val stack = _uiState.value.storageNavStack
        if (stack.size <= 1) return false
        val nextStack = stack.dropLast(1)
        _uiState.update {
            it.copy(
                storageNavStack = nextStack,
                storageRootNode = nextStack.last()
            )
        }
        return true
    }

    // Apps & Debloater
    fun loadAppsAndDebloater(forceRefreshDebloat: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = container.appManager.getInstalledApps(
                includeSystem = _uiState.value.includeSystemApps,
                sortOption = _uiState.value.appSortOption
            )
            _uiState.update {
                it.copy(
                    isLoadingApps = false,
                    installedApps = apps,
                    debloatLogs = container.db.getDebloatLogs()
                )
            }
            if (forceRefreshDebloat || _uiState.value.debloatCatalog.isEmpty()) {
                val debloat = container.appManager.getDebloatCatalog()
                _uiState.update { it.copy(debloatCatalog = debloat) }
            }
        }
    }

    fun setIncludeSystemApps(include: Boolean) {
        _uiState.update { it.copy(includeSystemApps = include) }
        loadAppsAndDebloater()
    }

    fun setAppSortOption(option: AppSortOption) {
        _uiState.update { it.copy(appSortOption = option) }
        loadAppsAndDebloater()
    }

    fun setDebloatFilter(risk: DebloatRisk?) {
        _uiState.update { it.copy(debloatFilterRisk = risk) }
    }

    fun setDebloatSearch(query: String) {
        _uiState.update { it.copy(debloatSearch = query) }
    }

    fun requestShizukuPermission() {
        container.shizukuBridge.requestPermission()
    }

    fun toggleWirelessAdbDialog(show: Boolean) {
        _uiState.update { it.copy(showWirelessAdbDialog = show) }
    }

    fun trimAllCaches() {
        viewModelScope.launch {
            if (_uiState.value.shizukuState == ShizukuState.READY) {
                val res = container.appManager.trimAllCachesViaShizuku()
                _messages.emit(
                    if (res.isSuccess) "System caches trimmed via Shizuku"
                    else "Shizuku trim failed: ${res.output}"
                )
                loadAppsAndDebloater()
            } else if (_uiState.value.accessibilityConnected) {
                val topCached = _uiState.value.installedApps
                    .filter { it.cacheSizeBytes > 512 * 1024L }
                    .take(15)
                    .map { it.packageName }
                if (topCached.isEmpty()) {
                    _messages.emit("No large app caches found (grant Usage Access to inspect cache sizes)")
                } else {
                    CacheCleanerAccessibilityService.startBatch(app, topCached)
                    _messages.emit("Started Accessibility cache cleaner for ${topCached.size} apps")
                }
            } else {
                _uiState.update { it.copy(showWirelessAdbDialog = true) }
            }
        }
    }

    fun uninstallOrDisableBloat(item: DebloatPackageItem, uninstall: Boolean) {
        viewModelScope.launch {
            if (_uiState.value.shizukuState != ShizukuState.READY) {
                _uiState.update { it.copy(showWirelessAdbDialog = true) }
                return@launch
            }
            val res = if (uninstall) {
                container.appManager.uninstallBloatForUser(item.packageName, item.appLabel)
            } else {
                container.appManager.disableBloat(item.packageName, item.appLabel)
            }
            if (res.isSuccess) {
                _messages.emit("${if (uninstall) "Uninstalled" else "Disabled"} ${item.appLabel}")
                loadAppsAndDebloater(forceRefreshDebloat = true)
            } else {
                _messages.emit("Failed: ${res.output}")
            }
        }
    }

    fun restoreBloat(packageName: String) {
        viewModelScope.launch {
            if (_uiState.value.shizukuState != ShizukuState.READY) {
                _uiState.update { it.copy(showWirelessAdbDialog = true) }
                return@launch
            }
            val res = container.appManager.restoreBloat(packageName)
            if (res.isSuccess) {
                _messages.emit("Restored $packageName")
                loadAppsAndDebloater(forceRefreshDebloat = true)
            } else {
                _messages.emit("Restore failed: ${res.output}")
            }
        }
    }

    fun exportApk(appInfo: InstalledAppInfo) {
        viewModelScope.launch {
            container.appManager.exportApk(appInfo)
                .onSuccess { path -> _messages.emit("Exported APK to $path") }
                .onFailure { err -> _messages.emit("Export failed: ${err.message}") }
        }
    }

    fun uninstallUserApp(packageName: String) {
        container.appManager.requestStandardUninstall(packageName)
    }

    // Optimizer & Health
    fun loadHealthAndPrivacy() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHealth = true) }
            val battery = container.deviceHealth.getBatteryHealth()
            val storage = container.deviceHealth.getStorageHealth()
            val hogs = container.deviceHealth.getBatteryAndDataHogs()
            val audits = container.deviceHealth.auditSensitivePermissions()
            _uiState.update {
                it.copy(
                    isLoadingHealth = false,
                    batteryHealth = battery,
                    storageHealth = storage,
                    batteryHogs = hogs,
                    permissionAudits = audits
                )
            }
        }
    }

    fun clearClipboard() {
        val ok = container.deviceHealth.clearClipboard()
        viewModelScope.launch {
            _messages.emit(if (ok) "Clipboard cleared" else "Clipboard already empty")
        }
    }

    fun updateConfig(transform: (CleanScheduleConfig) -> CleanScheduleConfig) {
        viewModelScope.launch {
            container.preferences.updateConfig(transform)
            val latest = container.preferences.getConfig()
            app.syncScheduledWork(latest)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        updateConfig { it.copy(themeMode = mode) }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdates = true, updateStatusMessage = null) }
            val includePre = _uiState.value.config.includePreReleases
            container.appUpdater.checkForUpdate(includePre)
                .onSuccess { info ->
                    val status = when {
                        info == null -> "No APK releases found in repository yet."
                        info.isNewerThanInstalled -> "Update available: ${info.tagName}"
                        else -> "You are up to date (${info.tagName})"
                    }
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            updateInfo = info,
                            updateStatusMessage = status
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            updateStatusMessage = "Update check failed: ${err.message}"
                        )
                    }
                }
        }
    }

    fun downloadAndInstallUpdate(useShizuku: Boolean = false) {
        val info = _uiState.value.updateInfo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(downloadProgress = 0f, updateStatusMessage = "Downloading ${info.apkAssetName}...") }
            container.appUpdater.downloadUpdateApk(info) { progress ->
                _uiState.update { it.copy(downloadProgress = progress) }
            }.onSuccess { file ->
                _uiState.update {
                    it.copy(
                        downloadProgress = null,
                        downloadedUpdatePath = file.absolutePath,
                        updateStatusMessage = "Downloaded ${file.name}"
                    )
                }
                installLocalApk(file.absolutePath, useShizuku)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        downloadProgress = null,
                        updateStatusMessage = "Download failed: ${err.message}"
                    )
                }
                _messages.emit("Download failed: ${err.message}")
            }
        }
    }

    fun scanLocalApks() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningApks = true) }
            val apks = container.appUpdater.scanLocalApks()
            _uiState.update { it.copy(isScanningApks = false, localApks = apks) }
        }
    }

    fun importApkFromUri(uri: Uri) {
        viewModelScope.launch {
            container.appUpdater.importApkFromUri(uri)
                .onSuccess { apk ->
                    _uiState.update { it.copy(pickedApk = apk) }
                    scanLocalApks()
                    _messages.emit("Loaded ${apk.appLabel} v${apk.versionName}")
                }
                .onFailure { err ->
                    _messages.emit("Could not read APK: ${err.message}")
                }
        }
    }

    fun installLocalApk(apkPath: String, useShizuku: Boolean = false) {
        viewModelScope.launch {
            val res = container.appUpdater.installApk(apkPath, useShizuku)
            if (res.outcome == ApkInstallOutcome.INSTALL_PERMISSION_REQUIRED) {
                container.appUpdater.openUnknownSourcesSettings()
            }
            _messages.emit(res.message)
        }
    }

    fun openUnknownSourcesSettings() = container.appUpdater.openUnknownSourcesSettings()
    fun completeOnboarding() = updateConfig { it.copy(hasCompletedOnboarding = true) }
    fun replayOnboarding() = updateConfig { it.copy(hasCompletedOnboarding = false) }

    fun openFileWith(path: String) {
        container.appUpdater // keep reference clean
        FilePreviewHelper.openWith(app, path).onFailure { err ->
            viewModelScope.launch { _messages.emit("No compatible app found: ${err.message}") }
        }
    }

    fun shareFile(path: String) {
        FilePreviewHelper.shareFile(app, path).onFailure { err ->
            viewModelScope.launch { _messages.emit("Cannot share file: ${err.message}") }
        }
    }

    fun openAllFilesSettings() = container.deviceHealth.openAllFilesAccessSettings()
    fun openUsageAccessSettings() = container.deviceHealth.openUsageAccessSettings()
    fun openAccessibilitySettings() = container.deviceHealth.openAccessibilitySettings()
    fun openBatterySettings() = container.deviceHealth.openBatteryOptimizationSettings()
    fun openAppSettings(pkg: String) = container.deviceHealth.openAppSettings(pkg)
    fun openAppNotifications(pkg: String) = container.deviceHealth.openAppNotificationSettings(pkg)
}
