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
import com.sweepcore.cleaner.core.model.AutoLaunchApp
import com.sweepcore.cleaner.core.model.BatteryHealthSnapshot
import com.sweepcore.cleaner.core.model.BatteryHogApp
import com.sweepcore.cleaner.core.model.CleanScheduleConfig
import com.sweepcore.cleaner.core.model.CompressionPreview
import com.sweepcore.cleaner.core.model.DebloatLogItem
import com.sweepcore.cleaner.core.model.DebloatPackageItem
import com.sweepcore.cleaner.core.model.DebloatRisk
import com.sweepcore.cleaner.core.model.DeviceHealthScore
import com.sweepcore.cleaner.core.model.DuplicateGroup
import com.sweepcore.cleaner.core.model.InstalledAppInfo
import com.sweepcore.cleaner.core.model.JunkCategory
import com.sweepcore.cleaner.core.model.JunkItem
import com.sweepcore.cleaner.core.model.LocalApkInfo
import com.sweepcore.cleaner.core.model.MediaCandidate
import com.sweepcore.cleaner.core.model.NetworkDiagnosticsSnapshot
import com.sweepcore.cleaner.core.model.OptimizeStepItem
import com.sweepcore.cleaner.core.model.PaymentEnvironmentReport
import com.sweepcore.cleaner.core.model.PermissionAuditEntry
import com.sweepcore.cleaner.core.model.ScanHistoryEntry
import com.sweepcore.cleaner.core.model.SecurityRiskLevel
import com.sweepcore.cleaner.core.model.SecurityScanItem
import com.sweepcore.cleaner.core.model.ShizukuState
import com.sweepcore.cleaner.core.model.StorageHealthSnapshot
import com.sweepcore.cleaner.core.model.StorageNode
import com.sweepcore.cleaner.core.model.StorageOverview
import com.sweepcore.cleaner.core.model.ThemeMode
import com.sweepcore.cleaner.core.model.TrashEntry
import com.sweepcore.cleaner.core.model.WhitelistRule
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SweepUiState(
    val isScanningStorage: Boolean = false,
    val scanStorageProgress: Float? = null,
    val isCleaningJunk: Boolean = false,
    val cleanProgress: Float? = null,
    val isScanningMedia: Boolean = false,
    val mediaScanProgress: Float? = null,
    val isAnalyzingTree: Boolean = false,
    val storageTreeProgress: Float? = null,
    val isLoadingApps: Boolean = false,
    val appsLoadProgress: Float? = null,
    val isTrimmingCaches: Boolean = false,
    val trimProgress: Float? = null,
    val isLoadingHealth: Boolean = false,
    val healthLoadProgress: Float? = null,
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
    val updateCheckProgress: Float? = null,
    val updateInfo: AppUpdateInfo? = null,
    val updateStatusMessage: String? = null,
    val downloadProgress: Float? = null,
    val downloadedUpdatePath: String? = null,
    val isScanningApks: Boolean = false,
    val apkScanProgress: Float? = null,
    val localApks: List<LocalApkInfo> = emptyList(),
    val pickedApk: LocalApkInfo? = null,
    val healthScore: DeviceHealthScore? = null,
    val isOptimizingAll: Boolean = false,
    val optimizeProgress: Float? = null,
    val optimizeSteps: List<OptimizeStepItem> = emptyList(),
    val isOptimizeBannerVisible: Boolean = false,
    val optimizeBannerDone: Boolean = false,
    val isScanningSecurity: Boolean = false,
    val securityScanProgress: Float? = null,
    val securityItems: List<SecurityScanItem> = emptyList(),
    val paymentReport: PaymentEnvironmentReport? = null,
    val isCheckingPayment: Boolean = false,
    val isScanningAutoLaunch: Boolean = false,
    val autoLaunchProgress: Float? = null,
    val autoLaunchApps: List<AutoLaunchApp> = emptyList(),
    val isTestingNetwork: Boolean = false,
    val networkTestProgress: Float? = null,
    val networkDiagnostics: NetworkDiagnosticsSnapshot? = null
)

class SweepCoreViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SweepCoreApp
    private val container = app.container

    private val _uiState = MutableStateFlow(SweepUiState())
    val uiState: StateFlow<SweepUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var storageTreeJob: Job? = null
    private var optimizeBannerHideJob: Job? = null

    private fun launchProgressTicker(onTick: (Float) -> Unit): Job = viewModelScope.launch {
        var p = 0.08f
        onTick(p)
        while (isActive && p < 0.92f) {
            delay(110L)
            p = (p + (0.94f - p) * 0.14f).coerceAtMost(0.92f)
            onTick(p)
        }
    }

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
            val storageHealth = container.deviceHealth.getStorageHealth()
            val score = container.securityGuard.computeHealthScore(
                storageHealth = storageHealth,
                junkCount = it.junkItems.size,
                securityItems = it.securityItems,
                paymentReport = it.paymentReport,
                autoLaunchApps = it.autoLaunchApps
            )
            it.copy(
                hasAllFilesAccess = allFiles,
                hasUsageStatsAccess = usage,
                canInstallUnknownApps = canInstall,
                trashEntries = container.db.getTrashEntries(),
                whitelistRules = container.db.getWhitelistRules(),
                scanHistory = container.db.getScanHistory(),
                debloatLogs = container.db.getDebloatLogs(),
                batteryHealth = container.deviceHealth.getBatteryHealth(),
                storageHealth = storageHealth,
                healthScore = score
            )
        }
        viewModelScope.launch {
            val overview = container.storageScanner.getStorageOverview(_uiState.value.junkItems)
            _uiState.update { it.copy(storageOverview = overview) }
        }
    }

    fun scanStorageAndJunk() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningStorage = true, scanStorageProgress = 0.08f) }
            val ticker = launchProgressTicker { p -> _uiState.update { it.copy(scanStorageProgress = p) } }
            try {
                val cfg = _uiState.value.config
                val junk = container.storageScanner.scanAllJunk(cfg)
                _uiState.update { it.copy(scanStorageProgress = 0.86f) }
                val overview = container.storageScanner.getStorageOverview(junk)
                ticker.cancel()
                _uiState.update { it.copy(scanStorageProgress = 1f) }
                delay(140L)
                _uiState.update {
                    it.copy(
                        isScanningStorage = false,
                        scanStorageProgress = null,
                        junkItems = junk,
                        storageOverview = overview,
                        scanHistory = container.db.getScanHistory()
                    )
                }
                val totalSize = junk.sumOf { it.sizeBytes }
                _messages.emit("Found ${junk.size} item(s) (${Formatters.formatBytes(totalSize)})")
            } finally {
                ticker.cancel()
                _uiState.update { it.copy(isScanningStorage = false, scanStorageProgress = null) }
            }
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
            _uiState.update { it.copy(isCleaningJunk = true, cleanProgress = 0.1f) }
            val ticker = launchProgressTicker { p -> _uiState.update { it.copy(cleanProgress = p) } }
            try {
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
                ticker.cancel()
                _uiState.update { it.copy(cleanProgress = 1f) }
                delay(120L)
                _uiState.update {
                    it.copy(
                        isCleaningJunk = false,
                        cleanProgress = null,
                        junkItems = remaining,
                        storageOverview = overview,
                        trashEntries = container.db.getTrashEntries(),
                        scanHistory = container.db.getScanHistory()
                    )
                }
                val prefix = if (result.wasDryRun) "Dry-Run preview" else if (result.movedToTrash) "Moved to Trash" else "Deleted"
                _messages.emit("$prefix: ${result.itemsAffected} items (${Formatters.formatBytes(result.bytesReclaimed)})")
            } finally {
                ticker.cancel()
                _uiState.update { it.copy(isCleaningJunk = false, cleanProgress = null) }
            }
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
            _uiState.update { it.copy(isScanningMedia = true, mediaScanProgress = 0.08f) }
            val ticker = launchProgressTicker { p -> _uiState.update { it.copy(mediaScanProgress = p) } }
            try {
                val res = container.mediaOptimizer.scanMediaIssues()
                ticker.cancel()
                _uiState.update { it.copy(mediaScanProgress = 1f) }
                delay(120L)
                _uiState.update {
                    it.copy(
                        isScanningMedia = false,
                        mediaScanProgress = null,
                        duplicateGroups = res.groups,
                        samplePhotos = res.allPhotos
                    )
                }
                _messages.emit("Media scan complete: ${res.groups.size} group(s) found")
            } finally {
                ticker.cancel()
                _uiState.update { it.copy(isScanningMedia = false, mediaScanProgress = null) }
            }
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

    fun buildStorageTree(path: String? = null, resetToRoot: Boolean = false) {
        storageTreeJob?.cancel()
        storageTreeJob = viewModelScope.launch {
            val targetPath = when {
                resetToRoot -> null
                path != null -> path
                else -> _uiState.value.storageRootNode?.path
            }
            _uiState.update { it.copy(isAnalyzingTree = true, storageTreeProgress = 0.1f) }
            val ticker = launchProgressTicker { p -> _uiState.update { it.copy(storageTreeProgress = p) } }
            try {
                val node = container.mediaOptimizer.buildStorageTree(targetPath)
                ticker.cancel()
                _uiState.update { it.copy(storageTreeProgress = 1f) }
                delay(110L)
                _uiState.update { state ->
                    val newStack = when {
                        targetPath == null -> listOf(node)
                        state.storageNavStack.lastOrNull()?.path == node.path -> {
                            state.storageNavStack.dropLast(1) + node
                        }
                        else -> state.storageNavStack + node
                    }
                    state.copy(
                        isAnalyzingTree = false,
                        storageTreeProgress = null,
                        storageRootNode = node,
                        storageNavStack = newStack
                    )
                }
            } finally {
                ticker.cancel()
                _uiState.update { it.copy(isAnalyzingTree = false, storageTreeProgress = null) }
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
            _uiState.update { it.copy(isLoadingApps = true, appsLoadProgress = 0.1f) }
            val ticker = launchProgressTicker { p -> _uiState.update { it.copy(appsLoadProgress = p) } }
            try {
                val apps = container.appManager.getInstalledApps(
                    includeSystem = _uiState.value.includeSystemApps,
                    sortOption = _uiState.value.appSortOption
                )
                ticker.cancel()
                _uiState.update { it.copy(appsLoadProgress = 1f) }
                delay(100L)
                _uiState.update {
                    it.copy(
                        isLoadingApps = false,
                        appsLoadProgress = null,
                        installedApps = apps,
                        debloatLogs = container.db.getDebloatLogs()
                    )
                }
                if (forceRefreshDebloat || _uiState.value.debloatCatalog.isEmpty()) {
                    val debloat = container.appManager.getDebloatCatalog()
                    _uiState.update { it.copy(debloatCatalog = debloat) }
                }
            } finally {
                ticker.cancel()
                _uiState.update { it.copy(isLoadingApps = false, appsLoadProgress = null) }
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
                _uiState.update { it.copy(isTrimmingCaches = true, trimProgress = 0.15f) }
                val ticker = launchProgressTicker { p -> _uiState.update { it.copy(trimProgress = p) } }
                try {
                    val res = container.appManager.trimAllCachesViaShizuku()
                    ticker.cancel()
                    _uiState.update { it.copy(trimProgress = 1f) }
                    delay(120L)
                    _messages.emit(
                        if (res.isSuccess) "System caches trimmed via Shizuku"
                        else "Shizuku trim failed: ${res.output}"
                    )
                    loadAppsAndDebloater()
                } finally {
                    ticker.cancel()
                    _uiState.update { it.copy(isTrimmingCaches = false, trimProgress = null) }
                }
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
            _uiState.update { it.copy(isLoadingHealth = true, healthLoadProgress = 0.12f) }
            val ticker = launchProgressTicker { p -> _uiState.update { it.copy(healthLoadProgress = p) } }
            try {
                val battery = container.deviceHealth.getBatteryHealth()
                val storage = container.deviceHealth.getStorageHealth()
                _uiState.update { it.copy(healthLoadProgress = 0.48f) }
                val hogs = container.deviceHealth.getBatteryAndDataHogs()
                _uiState.update { it.copy(healthLoadProgress = 0.78f) }
                val audits = container.deviceHealth.auditSensitivePermissions()
                ticker.cancel()
                _uiState.update { it.copy(healthLoadProgress = 1f) }
                delay(110L)
                _uiState.update {
                    it.copy(
                        isLoadingHealth = false,
                        healthLoadProgress = null,
                        batteryHealth = battery,
                        storageHealth = storage,
                        batteryHogs = hogs,
                        permissionAudits = audits
                    )
                }
            } finally {
                ticker.cancel()
                _uiState.update { it.copy(isLoadingHealth = false, healthLoadProgress = null) }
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
            _uiState.update { it.copy(isCheckingUpdates = true, updateCheckProgress = 0.15f, updateStatusMessage = null) }
            val ticker = launchProgressTicker { p -> _uiState.update { it.copy(updateCheckProgress = p) } }
            try {
                val includePre = _uiState.value.config.includePreReleases
                container.appUpdater.checkForUpdate(includePre)
                    .onSuccess { info ->
                        ticker.cancel()
                        _uiState.update { it.copy(updateCheckProgress = 1f) }
                        delay(100L)
                        val status = when {
                            info == null -> "No APK releases found in repository yet."
                            info.isNewerThanInstalled -> "Update available: ${info.tagName}"
                            else -> "You are up to date (${info.tagName})"
                        }
                        _uiState.update {
                            it.copy(
                                isCheckingUpdates = false,
                                updateCheckProgress = null,
                                updateInfo = info,
                                updateStatusMessage = status
                            )
                        }
                    }
                    .onFailure { err ->
                        ticker.cancel()
                        _uiState.update {
                            it.copy(
                                isCheckingUpdates = false,
                                updateCheckProgress = null,
                                updateStatusMessage = "Update check failed: ${err.message}"
                            )
                        }
                    }
            } finally {
                ticker.cancel()
                _uiState.update { it.copy(isCheckingUpdates = false, updateCheckProgress = null) }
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
            _uiState.update { it.copy(isScanningApks = true, apkScanProgress = 0.15f) }
            val ticker = launchProgressTicker { p -> _uiState.update { it.copy(apkScanProgress = p) } }
            try {
                val apks = container.appUpdater.scanLocalApks()
                ticker.cancel()
                _uiState.update { it.copy(apkScanProgress = 1f) }
                delay(100L)
                _uiState.update { it.copy(isScanningApks = false, apkScanProgress = null, localApks = apks) }
            } finally {
                ticker.cancel()
                _uiState.update { it.copy(isScanningApks = false, apkScanProgress = null) }
            }
        }
    }

    fun deleteLocalApk(apk: LocalApkInfo) {
        viewModelScope.launch {
            val ok = container.appUpdater.deleteLocalApk(apk.path)
            if (ok) {
                _uiState.update { state ->
                    state.copy(
                        localApks = state.localApks.filterNot { it.path == apk.path },
                        pickedApk = if (state.pickedApk?.path == apk.path) null else state.pickedApk
                    )
                }
                _messages.emit("Deleted ${apk.fileName}")
            } else {
                _messages.emit("Could not delete ${apk.fileName} (check storage access)")
            }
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

    // OnePlus Phone Manager Suite: Health Score, One-Tap Optimize, Security, Payment Guard, Auto-Launch & Diagnostics

    val liveSensorsFlow = container.diagnostics.observeLiveSensors()

    private fun updateHealthScore(state: SweepUiState): SweepUiState {
        val score = container.securityGuard.computeHealthScore(
            storageHealth = state.storageHealth,
            junkCount = state.junkItems.size,
            securityItems = state.securityItems,
            paymentReport = state.paymentReport,
            autoLaunchApps = state.autoLaunchApps
        )
        return state.copy(healthScore = score)
    }

    fun runOneTapOptimize() {
        optimizeBannerHideJob?.cancel()
        viewModelScope.launch {
            val initialSteps = listOf(
                OptimizeStepItem("Storage & temp junk", "Scanning safe artifacts...", isActive = true),
                OptimizeStepItem("App security audit", "Queued"),
                OptimizeStepItem("Payment guard", "Queued"),
                OptimizeStepItem("Auto-launch & boot", "Queued"),
                OptimizeStepItem("Health calibration", "Queued")
            )
            _uiState.update {
                it.copy(
                    isOptimizingAll = true,
                    optimizeProgress = 0.08f,
                    optimizeSteps = initialSteps,
                    isOptimizeBannerVisible = true,
                    optimizeBannerDone = false
                )
            }
            val ticker = launchProgressTicker { p -> _uiState.update { it.copy(optimizeProgress = p) } }
            try {
                val cfg = _uiState.value.config
                val storageHealth = container.deviceHealth.getStorageHealth()
                val scannedJunk = if (container.storageScanner.hasAllFilesAccess()) {
                    container.storageScanner.scanAllJunk(cfg)
                } else {
                    emptyList()
                }
                _uiState.update { it.copy(optimizeProgress = 0.35f) }

                val safeJunk = scannedJunk.filter {
                    it.category == JunkCategory.EMPTY_AND_TEMP
                }
                val cleanResult = if (safeJunk.isNotEmpty() && !cfg.dryRunMode) {
                    container.storageScanner.cleanItems(
                        items = safeJunk,
                        dryRun = false,
                        moveToTrash = cfg.moveToTrashByDefault,
                        retentionDays = cfg.trashRetentionDays
                    )
                } else {
                    null
                }
                val remainingJunk = if (cleanResult != null && !cleanResult.wasDryRun) {
                    val cleanedIds = safeJunk.map { it.id }.toSet()
                    scannedJunk.filterNot { it.id in cleanedIds }
                } else {
                    scannedJunk
                }
                val overview = container.storageScanner.getStorageOverview(remainingJunk)
                val step0Detail = when {
                    cleanResult != null && cleanResult.itemsAffected > 0 ->
                        "Done • Cleared ${cleanResult.itemsAffected} temp item(s) (${Formatters.formatBytes(cleanResult.bytesReclaimed)})"
                    remainingJunk.isNotEmpty() -> "Done • ${remainingJunk.size} reviewable item(s)"
                    else -> "Done • Storage checked"
                }
                _uiState.update { state ->
                    state.copy(
                        optimizeProgress = 0.50f,
                        optimizeSteps = state.optimizeSteps.mapIndexed { idx, s ->
                            when (idx) {
                                0 -> s.copy(detail = step0Detail, isDone = true, isActive = false)
                                1 -> s.copy(detail = "Checking installed packages...", isActive = true)
                                else -> s
                            }
                        }
                    )
                }

                val securityItems = container.securityGuard.runSecurityScan()
                val flaggedCount = securityItems.count { it.riskLevel != SecurityRiskLevel.SAFE }
                _uiState.update { state ->
                    state.copy(
                        optimizeProgress = 0.68f,
                        optimizeSteps = state.optimizeSteps.mapIndexed { idx, s ->
                            when (idx) {
                                1 -> s.copy(detail = "Done • ${securityItems.size} apps ($flaggedCount flagged)", isDone = true, isActive = false)
                                2 -> s.copy(detail = "Verifying overlays, Accessibility & ADB...", isActive = true)
                                else -> s
                            }
                        }
                    )
                }

                val paymentReport = container.securityGuard.checkPaymentEnvironment()
                _uiState.update { state ->
                    state.copy(
                        optimizeProgress = 0.84f,
                        optimizeSteps = state.optimizeSteps.mapIndexed { idx, s ->
                            when (idx) {
                                2 -> s.copy(detail = if (paymentReport.isSafe) "Done • Protected" else "Done • Review recommended", isDone = true, isActive = false)
                                3 -> s.copy(detail = "Inspecting boot receivers...", isActive = true)
                                else -> s
                            }
                        }
                    )
                }

                val autoLaunchApps = container.securityGuard.scanAutoLaunchApps()
                val unrestrictedCount = autoLaunchApps.count { !it.isBackgroundRestricted }
                ticker.cancel()
                _uiState.update { state ->
                    state.copy(
                        optimizeProgress = 1f,
                        optimizeSteps = state.optimizeSteps.mapIndexed { idx, s ->
                            when (idx) {
                                3 -> s.copy(detail = "Done • $unrestrictedCount unrestricted startup app(s)", isDone = true, isActive = false)
                                4 -> s.copy(detail = "Computing health score...", isActive = true)
                                else -> s
                            }
                        }
                    )
                }
                delay(120L)

                var finalScore = 100
                var finalGrade = "Optimal"
                _uiState.update {
                    val tempUpdated = updateHealthScore(
                        it.copy(
                            isOptimizingAll = false,
                            optimizeProgress = null,
                            storageHealth = storageHealth,
                            junkItems = remainingJunk,
                            storageOverview = overview,
                            securityItems = securityItems,
                            paymentReport = paymentReport,
                            autoLaunchApps = autoLaunchApps,
                            trashEntries = container.db.getTrashEntries(),
                            scanHistory = container.db.getScanHistory()
                        )
                    )
                    finalScore = tempUpdated.healthScore?.totalScore ?: 100
                    finalGrade = tempUpdated.healthScore?.gradeLabel ?: "Optimal"
                    tempUpdated.copy(
                        optimizeBannerDone = true,
                        isOptimizeBannerVisible = true,
                        optimizeSteps = tempUpdated.optimizeSteps.mapIndexed { idx, s ->
                            if (idx == 4) {
                                s.copy(detail = "Done • Score $finalScore% ($finalGrade)", isDone = true, isActive = false)
                            } else {
                                s.copy(isDone = true, isActive = false)
                            }
                        }
                    )
                }

                val junkNote = if (cleanResult != null && cleanResult.itemsAffected > 0) {
                    " • Cleared ${cleanResult.itemsAffected} temp items (${Formatters.formatBytes(cleanResult.bytesReclaimed)})"
                } else {
                    ""
                }
                _messages.emit("Optimized! Health score $finalScore/100$junkNote")

                optimizeBannerHideJob?.cancel()
                optimizeBannerHideJob = viewModelScope.launch {
                    delay(6500L)
                    _uiState.update { it.copy(isOptimizeBannerVisible = false) }
                }
            } finally {
                ticker.cancel()
                _uiState.update { it.copy(isOptimizingAll = false, optimizeProgress = null) }
            }
        }
    }

    fun runSecurityAndPaymentScan() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isScanningSecurity = true, securityScanProgress = 0.1f, isCheckingPayment = true)
            }
            val ticker = launchProgressTicker { p -> _uiState.update { it.copy(securityScanProgress = p) } }
            try {
                val items = container.securityGuard.runSecurityScan()
                _uiState.update { it.copy(securityScanProgress = 0.7f) }
                val payReport = container.securityGuard.checkPaymentEnvironment()
                ticker.cancel()
                _uiState.update { it.copy(securityScanProgress = 1f) }
                delay(100L)
                _uiState.update {
                    updateHealthScore(
                        it.copy(
                            isScanningSecurity = false,
                            securityScanProgress = null,
                            isCheckingPayment = false,
                            securityItems = items,
                            paymentReport = payReport
                        )
                    )
                }
                val flagged = items.count { it.riskLevel != SecurityRiskLevel.SAFE }
                _messages.emit("Security audit complete: $flagged flagged across ${items.size} apps")
            } finally {
                ticker.cancel()
                _uiState.update {
                    it.copy(
                        isScanningSecurity = false,
                        securityScanProgress = null,
                        isCheckingPayment = false
                    )
                }
            }
        }
    }

    fun scanAutoLaunch() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningAutoLaunch = true, autoLaunchProgress = 0.12f) }
            val ticker = launchProgressTicker { p -> _uiState.update { it.copy(autoLaunchProgress = p) } }
            try {
                val apps = container.securityGuard.scanAutoLaunchApps()
                ticker.cancel()
                _uiState.update { it.copy(autoLaunchProgress = 1f) }
                delay(100L)
                _uiState.update {
                    updateHealthScore(
                        it.copy(
                            isScanningAutoLaunch = false,
                            autoLaunchProgress = null,
                            autoLaunchApps = apps
                        )
                    )
                }
            } finally {
                ticker.cancel()
                _uiState.update { it.copy(isScanningAutoLaunch = false, autoLaunchProgress = null) }
            }
        }
    }

    fun toggleAutoLaunchRestrict(targetApp: AutoLaunchApp) {
        viewModelScope.launch {
            val nextRestrict = !targetApp.isBackgroundRestricted
            val result = container.securityGuard.setAutoLaunchRestricted(targetApp.packageName, nextRestrict)
            if (result.isSuccess) {
                _uiState.update { state ->
                    val updatedList = state.autoLaunchApps.map {
                        if (it.packageName == targetApp.packageName) it.copy(isBackgroundRestricted = nextRestrict) else it
                    }
                    updateHealthScore(state.copy(autoLaunchApps = updatedList))
                }
                _messages.emit(if (nextRestrict) "Restricted ${targetApp.label} auto-launch" else "Allowed ${targetApp.label} auto-launch")
            } else {
                _messages.emit(result.output)
                container.deviceHealth.openAppSettings(targetApp.packageName)
            }
        }
    }

    fun launchAppSafely(packageName: String) {
        val launched = container.securityGuard.launchApp(packageName)
        if (!launched) {
            viewModelScope.launch { _messages.emit("Unable to launch $packageName") }
        }
    }

    fun runNetworkDiagnostics() {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingNetwork = true, networkTestProgress = 0.14f) }
            val ticker = launchProgressTicker { p -> _uiState.update { it.copy(networkTestProgress = p) } }
            try {
                val snapshot = container.diagnostics.measureNetworkDiagnostics()
                ticker.cancel()
                _uiState.update { it.copy(networkTestProgress = 1f) }
                delay(100L)
                _uiState.update {
                    it.copy(
                        isTestingNetwork = false,
                        networkTestProgress = null,
                        networkDiagnostics = snapshot
                    )
                }
            } finally {
                ticker.cancel()
                _uiState.update { it.copy(isTestingNetwork = false, networkTestProgress = null) }
            }
        }
    }

    fun triggerVibrationTest() {
        val ok = container.diagnostics.triggerVibrationTest()
        viewModelScope.launch {
            _messages.emit(
                if (ok) "Haptic pulse pattern triggered" else "Vibrator hardware unavailable"
            )
        }
    }

    fun openOemSecuritySettings() = container.diagnostics.openOemSecuritySettings()
    fun openDataUsageSettings() = container.diagnostics.openDataUsageSettings()
}
