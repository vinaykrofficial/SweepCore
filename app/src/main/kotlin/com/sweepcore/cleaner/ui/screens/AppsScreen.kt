package com.sweepcore.cleaner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.model.AppSortOption
import com.sweepcore.cleaner.core.model.DebloatRisk
import com.sweepcore.cleaner.core.model.ShizukuState
import com.sweepcore.cleaner.ui.SweepCoreViewModel
import com.sweepcore.cleaner.ui.SweepUiState
import com.sweepcore.cleaner.ui.components.ActionButtonVariant
import com.sweepcore.cleaner.ui.components.ProgressActionButton
import com.sweepcore.cleaner.ui.components.RiskBadge
import com.sweepcore.cleaner.ui.components.SectionHeaderTitle
import com.sweepcore.cleaner.ui.components.SweepBentoCard
import com.sweepcore.cleaner.ui.components.SweepIcons
import com.sweepcore.cleaner.ui.theme.pressScale

private data class AppsTabMeta(val label: String, val icon: ImageVector)

@Composable
fun AppsScreen(
    state: SweepUiState,
    vm: SweepCoreViewModel
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        AppsTabMeta("App Control", SweepIcons.NavApps),
        AppsTabMeta("Debloater", SweepIcons.ShizukuBolt),
        AppsTabMeta("Restore (${state.debloatLogs.size})", Icons.Rounded.Restore)
    )

    LaunchedEffect(Unit) {
        if (state.installedApps.isEmpty() && !state.isLoadingApps) {
            vm.loadAppsAndDebloater()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = activeTab) {
            tabs.forEachIndexed { idx, tab ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        when (activeTab) {
            0 -> AppControlTab(state = state, vm = vm)
            1 -> DebloaterTab(state = state, vm = vm)
            2 -> RestoreRemovedTab(state = state, vm = vm)
        }
    }
}

@Composable
private fun AppControlTab(state: SweepUiState, vm: SweepCoreViewModel) {
    Column(modifier = Modifier.fillMaxSize()) {
        SweepBentoCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionHeaderTitle(
                            icon = SweepIcons.ShizukuBolt,
                            title = "Deep Cache Cleaner"
                        )
                        Text(
                            text = when {
                                state.shizukuState == ShizukuState.READY -> "Shizuku active — instant system-wide cache trim"
                                state.accessibilityConnected -> "Accessibility fallback active — automated App Info cache clear"
                                else -> "Enable Shizuku (Wireless ADB) or Accessibility fallback"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    ProgressActionButton(
                        label = "Trim",
                        runningLabel = "Trimming",
                        isRunning = state.isTrimmingCaches,
                        progress = state.trimProgress,
                        onClick = vm::trimAllCaches,
                        icon = SweepIcons.ShizukuBolt,
                        variant = ActionButtonVariant.PRIMARY
                    )
                }
                if (state.shizukuState != ShizukuState.READY && !state.accessibilityConnected) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.toggleWirelessAdbDialog(true) }) {
                            Text("Setup Shizuku / ADB", maxLines = 1)
                        }
                        OutlinedButton(onClick = vm::openAccessibilitySettings) {
                            Icon(Icons.Rounded.AccessibilityNew, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Accessibility", maxLines = 1)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("System Apps", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = state.includeSystemApps,
                    onCheckedChange = vm::setIncludeSystemApps
                )
            }
            ProgressActionButton(
                label = "Refresh",
                runningLabel = "Loading",
                isRunning = state.isLoadingApps,
                progress = state.appsLoadProgress,
                onClick = { vm.loadAppsAndDebloater() },
                icon = Icons.Rounded.Refresh,
                variant = ActionButtonVariant.TONAL
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AppSortOption.entries) { opt ->
                FilterChip(
                    selected = state.appSortOption == opt,
                    onClick = { vm.setAppSortOption(opt) },
                    label = { Text(opt.label) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.installedApps, key = { it.packageName }, contentType = { "app_item" }) { app ->
                SweepBentoCard(onClick = { vm.openAppSettings(app.packageName) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${app.packageName} • v${app.versionName} • SDK ${app.targetSdk}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                Formatters.formatBytes(app.totalSizeBytes),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "APK ${Formatters.formatBytes(app.apkSizeBytes)} • Data ${Formatters.formatBytes(app.dataSizeBytes)} • Cache ${Formatters.formatBytes(app.cacheSizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Last used: ${Formatters.formatRelativeTime(app.lastUsedMs)} • Source: ${app.installSource}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { vm.exportApk(app) }, modifier = Modifier.pressScale()) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export APK", maxLines = 1)
                            }
                            if (!app.isSystemApp) {
                                OutlinedButton(onClick = { vm.uninstallUserApp(app.packageName) }, modifier = Modifier.pressScale()) {
                                    Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Uninstall", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebloaterTab(state: SweepUiState, vm: SweepCoreViewModel) {
    val filtered = remember(state.debloatCatalog, state.debloatFilterRisk, state.debloatSearch) {
        state.debloatCatalog.filter { pkg ->
            val riskMatch = state.debloatFilterRisk == null || pkg.risk == state.debloatFilterRisk
            val q = state.debloatSearch.trim().lowercase()
            val textMatch = q.isEmpty() ||
                pkg.appLabel.lowercase().contains(q) ||
                pkg.packageName.lowercase().contains(q) ||
                pkg.vendorList.lowercase().contains(q)
            riskMatch && textMatch
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.debloatSearch,
            onValueChange = vm::setDebloatSearch,
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            placeholder = { Text("Search OEM/carrier package or name...") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            singleLine = true
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = state.debloatFilterRisk == null,
                    onClick = { vm.setDebloatFilter(null) },
                    label = { Text("All (${state.debloatCatalog.size})") }
                )
            }
            items(DebloatRisk.entries) { risk ->
                FilterChip(
                    selected = state.debloatFilterRisk == risk,
                    onClick = { vm.setDebloatFilter(risk) },
                    label = { Text(risk.label) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered.take(120), key = { it.packageName }, contentType = { "debloat_item" }) { item ->
                SweepBentoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.appLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${item.packageName} • ${item.vendorList}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            RiskBadge(item.risk)
                        }
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (item.isInstalledForUser && item.isEnabled) {
                                FilledTonalButton(
                                    onClick = { vm.uninstallOrDisableBloat(item, uninstall = false) }
                                ) {
                                    Text("Disable", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { vm.uninstallOrDisableBloat(item, uninstall = true) }
                                ) {
                                    Text("Uninstall (User 0)", maxLines = 1)
                                }
                            } else {
                                FilledTonalButton(onClick = { vm.restoreBloat(item.packageName) }) {
                                    Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restore", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RestoreRemovedTab(state: SweepUiState, vm: SweepCoreViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (state.debloatLogs.isEmpty()) {
            item {
                SweepBentoCard {
                    Text(
                        "No packages removed or disabled yet. Any bloatware disabled or uninstalled via SweepCore appears here for 1-tap recovery.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(state.debloatLogs, key = { it.id }, contentType = { "debloat_log" }) { log ->
            SweepBentoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.appLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${log.packageName} • ${log.action} • ${Formatters.formatRelativeTime(log.timestampMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(onClick = { vm.restoreBloat(log.packageName) }) {
                        Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Restore", maxLines = 1)
                    }
                }
            }
        }
    }
}
