package com.sweepcore.cleaner.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sweepcore.cleaner.BuildConfig
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.data.update.AppUpdateInstallerRepository
import com.sweepcore.cleaner.core.model.LocalApkInfo
import com.sweepcore.cleaner.core.model.ShizukuState
import com.sweepcore.cleaner.core.model.ThemeMode
import com.sweepcore.cleaner.ui.SweepCoreViewModel
import com.sweepcore.cleaner.ui.SweepUiState
import com.sweepcore.cleaner.ui.components.ActionButtonVariant
import com.sweepcore.cleaner.ui.components.ProgressActionButton
import com.sweepcore.cleaner.ui.components.SectionHeaderTitle
import com.sweepcore.cleaner.ui.components.SweepBentoCard
import com.sweepcore.cleaner.ui.components.SweepIcons
import com.sweepcore.cleaner.ui.theme.StatusDanger
import com.sweepcore.cleaner.ui.theme.StatusHealthy
import com.sweepcore.cleaner.ui.theme.StatusWarning
import com.sweepcore.cleaner.ui.theme.WallpaperPaletteEngine
import com.sweepcore.cleaner.ui.theme.pressScale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: SweepUiState,
    vm: SweepCoreViewModel,
    onBack: () -> Unit
) {
    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.importApkFromUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        vm.scanLocalApks()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Settings & App Updater", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Appearance & Theme Mode
            item {
                SweepBentoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Appearance & Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = state.config.themeMode == mode,
                                    onClick = { vm.setThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = ThemeMode.entries.size
                                    ),
                                    label = { Text(mode.label, maxLines = 1) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Material You Dynamic Color", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1)
                                        "Links app accent & background tint to phone wallpaper"
                                    else "Requires Android 8.1+",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.config.dynamicColor,
                                enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1,
                                onCheckedChange = { enabled -> vm.updateConfig { it.copy(dynamicColor = enabled) } }
                            )
                        }
                        if (state.config.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                            val context = LocalContext.current
                            val suggestions = WallpaperPaletteEngine.rememberWallpaperSuggestions(context)
                            val isDark = when (state.config.themeMode) {
                                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                                ThemeMode.LIGHT -> false
                                ThemeMode.DARK -> true
                            }
                            if (suggestions.isNotEmpty()) {
                                Text(
                                    text = "Suggested Wallpaper Palettes",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(suggestions, key = { it.key }) { palette ->
                                        val isSelected = state.config.dynamicPaletteKey == palette.key ||
                                            (suggestions.none { it.key == state.config.dynamicPaletteKey } && palette == suggestions.first())
                                        val bgPreview = if (isDark) palette.backgroundPreviewDark else palette.backgroundPreviewLight
                                        Surface(
                                            onClick = { vm.updateConfig { it.copy(dynamicPaletteKey = palette.key) } },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                            border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(bgPreview)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(palette.primaryColor)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(palette.secondaryColor)
                                                    )
                                                }
                                                Text(
                                                    text = palette.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Built-in App Updater
            item {
                SweepBentoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.SystemUpdate, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Built-in App Updater", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Installed: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            ProgressActionButton(
                                label = "Check",
                                runningLabel = "Checking",
                                isRunning = state.isCheckingUpdates,
                                progress = state.updateCheckProgress,
                                onClick = vm::checkForUpdates,
                                icon = Icons.Rounded.Refresh,
                                variant = ActionButtonVariant.PRIMARY
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Include Pre-Release (dev) Builds", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Receive dev branch APK releases from GitHub", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = state.config.includePreReleases,
                                onCheckedChange = { enabled -> vm.updateConfig { it.copy(includePreReleases = enabled) } }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Check Updates on Launch", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Quietly query GitHub Releases when SweepCore opens", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = state.config.autoCheckUpdatesOnLaunch,
                                onCheckedChange = { enabled -> vm.updateConfig { it.copy(autoCheckUpdatesOnLaunch = enabled) } }
                            )
                        }

                        if (state.updateStatusMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = state.updateStatusMessage,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        val progress = state.downloadProgress
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val update = state.updateInfo
                        if (update != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(update.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = if (update.isPreRelease) "Pre-Release" else "Stable",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (update.isPreRelease) StatusWarning else StatusHealthy,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        "${update.apkAssetName} • ${Formatters.formatBytes(update.apkSizeBytes)} • ${update.publishedAt}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val changeBullets = AppUpdateInstallerRepository.formatReleaseChanges(update.releaseNotes)
                                    if (changeBullets.isNotEmpty()) {
                                        Text(
                                            text = "Changes",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            changeBullets.forEach { bullet ->
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Text(
                                                        text = "•",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = bullet,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { vm.downloadAndInstallUpdate(useShizuku = false) },
                                            enabled = progress == null
                                        ) {
                                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Download & Install", maxLines = 1)
                                        }
                                        if (state.shizukuState == ShizukuState.READY) {
                                            OutlinedButton(
                                                onClick = { vm.downloadAndInstallUpdate(useShizuku = true) },
                                                enabled = progress == null
                                            ) {
                                                Text("Shizuku Update", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. In-App APK Installer
            item {
                SweepBentoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.InstallMobile, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("In-App APK Installer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Inspect package ID, version, SDK targets, and install local or downloaded .apk files directly from SweepCore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!state.canInstallUnknownApps) {
                            Surface(
                                color = StatusWarning.copy(alpha = 0.16f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.Security, null, tint = StatusWarning, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Allow 'Install unknown apps' for SweepCore",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    OutlinedButton(onClick = vm::openUnknownSourcesSettings) {
                                        Text("Grant", maxLines = 1)
                                    }
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = {
                                apkPickerLauncher.launch(arrayOf("application/vnd.android.package-archive"))
                            }) {
                                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick APK File", maxLines = 1)
                            }
                            ProgressActionButton(
                                label = "Scan Downloads",
                                runningLabel = "Scanning",
                                isRunning = state.isScanningApks,
                                progress = state.apkScanProgress,
                                onClick = vm::scanLocalApks,
                                icon = Icons.Rounded.Refresh,
                                variant = ActionButtonVariant.TONAL
                            )
                        }

                        state.pickedApk?.let { picked ->
                            LocalApkCard(
                                apk = picked,
                                shizukuReady = state.shizukuState == ShizukuState.READY,
                                onInstall = { useShizuku -> vm.installLocalApk(picked.path, useShizuku) },
                                onDelete = { vm.deleteLocalApk(picked) }
                            )
                        }
                    }
                }
            }

            if (state.localApks.isNotEmpty()) {
                item {
                    SectionHeaderTitle(
                        icon = SweepIcons.ApkCube,
                        title = "Detected Local APKs (${state.localApks.size})"
                    )
                }
                items(state.localApks.take(15), key = { it.path }, contentType = { "local_apk" }) { apk ->
                    SweepBentoCard {
                        LocalApkCard(
                            apk = apk,
                            shizukuReady = state.shizukuState == ShizukuState.READY,
                            onInstall = { useShizuku -> vm.installLocalApk(apk.path, useShizuku) },
                            onDelete = { vm.deleteLocalApk(apk) }
                        )
                    }
                }
            }

            // 4. General Behavior & Safety Toggles
            item {
                SweepBentoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Tune, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Cleaner & Safety Toggles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        SettingSwitchRow(
                            title = "Dry-Run Preview Mode",
                            subtitle = "Preview cleanups without modifying files",
                            checked = state.config.dryRunMode,
                            onCheckedChange = { v -> vm.updateConfig { it.copy(dryRunMode = v) } }
                        )
                        SettingSwitchRow(
                            title = "Move Cleaned Files to Trash Bin",
                            subtitle = "Keep files recoverable for ${state.config.trashRetentionDays} day(s)",
                            checked = state.config.moveToTrashByDefault,
                            onCheckedChange = { v -> vm.updateConfig { it.copy(moveToTrashByDefault = v) } }
                        )
                        SettingSwitchRow(
                            title = "Weekly Safe Auto-Clean (WorkManager)",
                            subtitle = "Automatically clean obsolete APKs and temp files",
                            checked = state.config.autoCleanEnabled,
                            onCheckedChange = { v -> vm.updateConfig { it.copy(autoCleanEnabled = v) } }
                        )
                        SettingSwitchRow(
                            title = "Auto-Purge Expired Trash",
                            subtitle = "Delete staged trash items after retention expires",
                            checked = state.config.autoPurgeExpiredTrash,
                            onCheckedChange = { v -> vm.updateConfig { it.copy(autoPurgeExpiredTrash = v) } }
                        )
                        SettingSwitchRow(
                            title = "Strip EXIF Metadata on Compression",
                            subtitle = "Remove GPS location and camera tags from compressed photos",
                            checked = state.config.stripExifByDefault,
                            onCheckedChange = { v -> vm.updateConfig { it.copy(stripExifByDefault = v) } }
                        )
                    }
                }
            }

            // 5. About & Intro Replay
            item {
                SweepBentoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(SweepIcons.LogoMark, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("About SweepCore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Package: ${BuildConfig.APPLICATION_ID} • v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Repository: github.com/vinaykrofficial/SweepCore",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedButton(
                            onClick = vm::replayOnboarding,
                            modifier = Modifier.pressScale()
                        ) {
                            Text("Replay Intro Tour", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocalApkCard(
    apk: LocalApkInfo,
    shizukuReady: Boolean,
    onInstall: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val statusBadge = when {
        apk.installedVersionCode == null -> "Not Installed"
        apk.versionCode > apk.installedVersionCode -> "Update (v${apk.installedVersionCode} → v${apk.versionCode})"
        apk.versionCode == apk.installedVersionCode -> "Same Version Installed"
        else -> "Older Version (installed v${apk.installedVersionCode})"
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(apk.appLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${apk.packageName} • v${apk.versionName} (${apk.versionCode})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                Formatters.formatBytes(apk.sizeBytes),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            "$statusBadge • SDK ${apk.minSdk}–${apk.targetSdk}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilledTonalButton(onClick = { onInstall(false) }) {
                Icon(Icons.Rounded.InstallMobile, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Install", maxLines = 1)
            }
            if (shizukuReady) {
                OutlinedButton(onClick = { onInstall(true) }) {
                    Text("Shizuku Install", maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = onDelete,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDanger)
            ) {
                Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Delete", maxLines = 1)
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
