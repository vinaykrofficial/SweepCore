package com.sweepcore.cleaner.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPasteOff
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.model.SecurityRiskLevel
import com.sweepcore.cleaner.core.model.ShizukuState
import com.sweepcore.cleaner.ui.SweepCoreViewModel
import com.sweepcore.cleaner.ui.SweepUiState
import com.sweepcore.cleaner.ui.components.ActionButtonVariant
import com.sweepcore.cleaner.ui.components.ProgressActionButton
import com.sweepcore.cleaner.ui.components.SectionHeaderTitle
import com.sweepcore.cleaner.ui.components.SweepBentoCard
import com.sweepcore.cleaner.ui.components.SweepIcons
import com.sweepcore.cleaner.ui.theme.StatusDanger
import com.sweepcore.cleaner.ui.theme.StatusHealthy
import com.sweepcore.cleaner.ui.theme.StatusInfo
import com.sweepcore.cleaner.ui.theme.StatusWarning
import com.sweepcore.cleaner.ui.theme.pressScale
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptimizerScreen(
    state: SweepUiState,
    vm: SweepCoreViewModel,
    onOpenSettings: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showDisplayTest by remember { mutableStateOf(false) }
    var showTouchTest by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.loadHealthAndPrivacy()
    }
    LaunchedEffect(selectedTab) {
        when (selectedTab) {
            1 -> if (state.securityItems.isEmpty() && !state.isScanningSecurity) vm.runSecurityAndPaymentScan()
            2 -> if (state.autoLaunchApps.isEmpty() && !state.isScanningAutoLaunch) vm.scanAutoLaunch()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Health, Security & Tools",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Hardware telemetry, risk shield, startup & diagnostics",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.pressScale()) {
                Icon(SweepIcons.SettingsGear, contentDescription = "Settings")
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = { Icon(Icons.Rounded.BatteryChargingFull, null, modifier = Modifier.size(18.dp)) },
                text = { Text("Telemetry", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = { Icon(Icons.Rounded.Security, null, modifier = Modifier.size(18.dp)) },
                text = { Text("Security", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                icon = { Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(18.dp)) },
                text = { Text("Startup", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                icon = { Icon(Icons.Rounded.Build, null, modifier = Modifier.size(18.dp)) },
                text = { Text("Tools", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
        }

        when (selectedTab) {
            0 -> TelemetryTabContent(state = state, vm = vm)
            1 -> SecurityAndPaymentTabContent(state = state, vm = vm)
            2 -> AutoLaunchTabContent(state = state, vm = vm)
            3 -> DiagnosticsToolsTabContent(
                state = state,
                vm = vm,
                onOpenDisplayTest = { showDisplayTest = true },
                onOpenTouchTest = { showTouchTest = true }
            )
        }
    }

    if (showDisplayTest) {
        DisplayColorTestDialog(onDismiss = { showDisplayTest = false })
    }
    if (showTouchTest) {
        MultiTouchCanvasDialog(onDismiss = { showTouchTest = false })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TelemetryTabContent(
    state: SweepUiState,
    vm: SweepCoreViewModel
) {
    val battery = state.batteryHealth
    val storage = state.storageHealth

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.BatteryChargingFull, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Battery & Storage Health", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        ProgressActionButton(
                            label = "Sync",
                            runningLabel = "Syncing",
                            isRunning = state.isLoadingHealth,
                            progress = state.healthLoadProgress,
                            onClick = vm::loadHealthAndPrivacy,
                            icon = Icons.Rounded.Refresh,
                            variant = ActionButtonVariant.TONAL
                        )
                    }
                    if (battery != null) {
                        Text(
                            text = "${battery.levelPercent}% • ${battery.statusLabel} (${battery.pluggedLabel}) • Health: ${battery.healthLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "Temp: %.1f°C • Voltage: %d mV • Current: %d mA • Est. Power: %.2f W • %s",
                                battery.temperatureC,
                                battery.voltageMv,
                                battery.currentMa,
                                battery.estimatedWatts,
                                battery.technology
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (storage != null) {
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { storage.usedFraction.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Thermal: ${storage.thermalStatusLabel} • Free: ${Formatters.formatBytes(storage.availableBytes)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = storage.statusAdvice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = vm::openBatterySettings) {
                            Text("Battery Settings", maxLines = 1)
                        }
                        OutlinedButton(onClick = vm::openDataUsageSettings) {
                            Text("Data Usage", maxLines = 1)
                        }
                        OutlinedButton(onClick = { vm.toggleWirelessAdbDialog(true) }) {
                            Text("Wireless ADB", maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeaderTitle(
                        icon = Icons.Rounded.Security,
                        title = "Quick Privacy Hygiene"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(onClick = vm::clearClipboard) {
                            Icon(Icons.Rounded.ContentPasteOff, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Wipe Clipboard")
                        }
                        OutlinedButton(onClick = {
                            state.batteryHogs.firstOrNull()?.let { vm.openAppNotifications(it.packageName) }
                        }) {
                            Icon(Icons.Rounded.NotificationsOff, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Mute Noisy App")
                        }
                        OutlinedButton(onClick = vm::openOemSecuritySettings) {
                            Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("App Lock / Security")
                        }
                    }
                }
            }
        }

        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Safety & Scheduled Auto-Clean", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dry-Run Preview Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Simulate cleanups without deleting files", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.config.dryRunMode,
                            onCheckedChange = { v -> vm.updateConfig { it.copy(dryRunMode = v) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Weekly Safe Auto-Clean (WorkManager)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Cleans obsolete APKs, empty/temp files & expired trash", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.config.autoCleanEnabled,
                            onCheckedChange = { v -> vm.updateConfig { it.copy(autoCleanEnabled = v) } }
                        )
                    }
                    Text("Screenshot Age Threshold: ${state.config.screenshotAgeDays} days", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = state.config.screenshotAgeDays.toFloat(),
                        onValueChange = { days -> vm.updateConfig { it.copy(screenshotAgeDays = days.roundToInt()) } },
                        valueRange = 7f..180f
                    )
                    Text("Trash Grace Period: ${state.config.trashRetentionDays} days", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = state.config.trashRetentionDays.toFloat(),
                        onValueChange = { days -> vm.updateConfig { it.copy(trashRetentionDays = days.roundToInt()) } },
                        valueRange = 1f..30f
                    )
                }
            }
        }

        if (state.batteryHogs.isNotEmpty()) {
            item {
                SectionHeaderTitle(
                    icon = Icons.Rounded.DataUsage,
                    title = "Top Foreground & Data Consumers (7d)"
                )
            }
            items(state.batteryHogs.take(10), key = { it.packageName }, contentType = { "hog" }) { hog ->
                SweepBentoCard(onClick = { vm.openAppSettings(hog.packageName) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hog.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Screen time: ${Formatters.formatDuration(hog.foregroundTimeMs)} • Traffic: ${Formatters.formatBytes(hog.rxTxBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            OutlinedButton(onClick = { vm.openAppNotifications(hog.packageName) }) {
                                Text("Alerts")
                            }
                            Spacer(Modifier.width(6.dp))
                            OutlinedButton(onClick = { vm.openAppSettings(hog.packageName) }) {
                                Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        if (state.permissionAudits.isNotEmpty()) {
            item {
                SectionHeaderTitle(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "Privacy & Permission Hygiene",
                    tint = StatusWarning
                )
            }
            items(state.permissionAudits.take(15), key = { it.packageName }, contentType = { "perm_audit" }) { audit ->
                SweepBentoCard(onClick = { vm.openAppSettings(audit.packageName) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(audit.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Surface(
                                color = (if (audit.isDormantRisk) StatusDanger else StatusHealthy).copy(alpha = 0.16f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = if (audit.daysSinceLastUsed >= 999) "Unused" else "${audit.daysSinceLastUsed}d ago",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (audit.isDormantRisk) StatusDanger else StatusHealthy,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            audit.sensitivePermissions.forEach { perm ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = perm,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecurityAndPaymentTabContent(
    state: SweepUiState,
    vm: SweepCoreViewModel
) {
    val payReport = state.paymentReport
    val flagged = state.securityItems.count { it.riskLevel != SecurityRiskLevel.SAFE }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SweepBentoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionHeaderTitle(
                            icon = Icons.Rounded.Security,
                            title = "On-Device Virus & Risk Shield"
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (state.securityItems.isEmpty()) {
                                "Inspects installed apps locally for risky permission combos, debuggable builds & unverified sideloads."
                            } else {
                                "Scanned ${state.securityItems.size} user apps • $flagged risk(s) flagged"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    ProgressActionButton(
                        label = "Scan",
                        runningLabel = "Scanning",
                        isRunning = state.isScanningSecurity,
                        progress = state.securityScanProgress,
                        icon = SweepIcons.RadarPulse,
                        onClick = vm::runSecurityAndPaymentScan
                    )
                }
            }
        }

        if (payReport != null) {
            item {
                val safeColor = if (payReport.isSafe) StatusHealthy else StatusWarning
                SweepBentoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeaderTitle(
                                icon = Icons.Rounded.VerifiedUser,
                                title = "Payment Environment Guard",
                                tint = safeColor
                            )
                            Surface(
                                color = safeColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (payReport.isSafe) "Protected" else "Review Env",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = safeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EnvBadge("Overlays: ${payReport.overlayApps.size}", payReport.overlayApps.isEmpty())
                            EnvBadge("Accessibility: ${payReport.accessibilityServices.size}", payReport.accessibilityServices.isEmpty())
                            EnvBadge(if (payReport.adbEnabled) "ADB ON" else "ADB OFF", !payReport.adbEnabled)
                            EnvBadge(payReport.wifiSummary, true)
                            EnvBadge(if (payReport.vpnActive) "VPN Active" else "Direct Net", !payReport.vpnActive)
                        }

                        if (payReport.paymentApps.isNotEmpty()) {
                            Text(
                                text = "Detected Payment & Banking Apps",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            payReport.paymentApps.forEach { payApp ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(payApp.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = if (payApp.isTrustedStore) "Trusted store (${payApp.installer})" else "Unverified installer (${payApp.installer})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (payApp.isTrustedStore) StatusHealthy else StatusWarning
                                        )
                                    }
                                    FilledTonalButton(onClick = { vm.launchAppSafely(payApp.packageName) }) {
                                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Launch")
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "No third-party banking/UPI apps detected on this profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (state.securityItems.isNotEmpty()) {
            item {
                SectionHeaderTitle(
                    icon = SweepIcons.NavApps,
                    title = "Installed App Risk Audit (${state.securityItems.size})"
                )
            }
            items(state.securityItems, key = { it.packageName }, contentType = { "security_item" }) { item ->
                val badgeColor = when (item.riskLevel) {
                    SecurityRiskLevel.HIGH -> StatusDanger
                    SecurityRiskLevel.MEDIUM -> StatusWarning
                    SecurityRiskLevel.LOW -> StatusInfo
                    SecurityRiskLevel.SAFE -> StatusHealthy
                }
                SweepBentoCard(onClick = { vm.openAppSettings(item.packageName) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.appLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${item.packageName} • v${item.versionName} • SDK ${item.targetSdk}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = badgeColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = item.riskLevel.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (item.reasons.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                item.reasons.forEach { reason ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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

@Composable
private fun AutoLaunchTabContent(
    state: SweepUiState,
    vm: SweepCoreViewModel
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SweepBentoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionHeaderTitle(
                            icon = Icons.Rounded.Bolt,
                            title = "Auto-Launch & Boot Manager"
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (state.shizukuState == ShizukuState.READY) {
                                "Shizuku READY: Toggle switches apply RUN_ANY_IN_BACKGROUND + standby bucket restrictions."
                            } else {
                                "Standard mode: Tap any switch or card to adjust background restriction in Android App Info."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    ProgressActionButton(
                        label = "Scan",
                        runningLabel = "Scanning",
                        isRunning = state.isScanningAutoLaunch,
                        progress = state.autoLaunchProgress,
                        icon = Icons.Rounded.Refresh,
                        variant = ActionButtonVariant.TONAL,
                        onClick = vm::scanAutoLaunch
                    )
                }
            }
        }

        if (state.autoLaunchApps.isEmpty() && !state.isScanningAutoLaunch) {
            item {
                SweepBentoCard {
                    Text(
                        text = "No third-party boot auto-launch receivers found on this profile.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.autoLaunchApps, key = { it.packageName }, contentType = { "autolaunch_app" }) { appInfo ->
                SweepBentoCard(onClick = { vm.openAppSettings(appInfo.packageName) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(appInfo.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${appInfo.receiverCount} boot receiver(s) • ${if (appInfo.isBackgroundRestricted) "Restricted" else "Auto-Launch Allowed"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (appInfo.isBackgroundRestricted) StatusHealthy else StatusWarning
                            )
                        }
                        Switch(
                            checked = !appInfo.isBackgroundRestricted,
                            onCheckedChange = { vm.toggleAutoLaunchRestrict(appInfo) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiagnosticsToolsTabContent(
    state: SweepUiState,
    vm: SweepCoreViewModel,
    onOpenDisplayTest: () -> Unit,
    onOpenTouchTest: () -> Unit
) {
    val sensorValues by vm.liveSensorsFlow.collectAsStateWithLifecycle(initialValue = emptyMap())
    val net = state.networkDiagnostics

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderTitle(
                        icon = Icons.Rounded.Build,
                        title = "Hardware Common Tools"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(onClick = onOpenDisplayTest) {
                            Icon(Icons.Rounded.Palette, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Display & Dead-Pixel Test")
                        }
                        FilledTonalButton(onClick = onOpenTouchTest) {
                            Icon(Icons.Rounded.TouchApp, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Multi-Touch Canvas")
                        }
                        OutlinedButton(onClick = vm::triggerVibrationTest) {
                            Icon(Icons.Rounded.Vibration, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Haptic Pulse Test")
                        }
                        OutlinedButton(onClick = vm::openOemSecuritySettings) {
                            Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("OEM Security / App Lock")
                        }
                    }
                }
            }
        }

        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeaderTitle(
                            icon = Icons.Rounded.NetworkCheck,
                            title = "Network & Latency Check"
                        )
                        ProgressActionButton(
                            label = "Test Net",
                            runningLabel = "Probing",
                            isRunning = state.isTestingNetwork,
                            progress = state.networkTestProgress,
                            icon = SweepIcons.RadarPulse,
                            variant = ActionButtonVariant.TONAL,
                            onClick = vm::runNetworkDiagnostics
                        )
                    }
                    if (net == null) {
                        Text(
                            text = "Tap Test Net to measure transport link speed, signal strength, DNS resolution latency & TCP handshake.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "${net.transportLabel} • ${net.linkDetails}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EnvBadge("Speed: ${if (net.linkSpeedMbps > 0) "${net.linkSpeedMbps} Mbps" else "N/A"}", true)
                            EnvBadge("Signal: ${if (net.signalDbm != 0) "${net.signalDbm} dBm" else "N/A"}", true)
                            EnvBadge(
                                text = "DNS: ${if (net.dnsLatencyMs >= 0) "${net.dnsLatencyMs} ms" else "Fail"}",
                                healthy = net.dnsLatencyMs in 0..250
                            )
                            EnvBadge(
                                text = "TCP: ${if (net.tcpLatencyMs >= 0) "${net.tcpLatencyMs} ms" else "Fail"}",
                                healthy = net.tcpLatencyMs in 0..350
                            )
                        }
                    }
                }
            }
        }

        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeaderTitle(
                        icon = Icons.Rounded.Sensors,
                        title = "Live Hardware Sensors"
                    )
                    if (sensorValues.isEmpty()) {
                        Text(
                            text = "Waiting for device sensor events...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        sensorValues.entries.forEach { (name, reading) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = reading,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvBadge(text: String, healthy: Boolean) {
    val color = if (healthy) StatusHealthy else StatusWarning
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DisplayColorTestDialog(onDismiss: () -> Unit) {
    val colors = remember {
        listOf(
            "Pure Red" to Color.Red,
            "Pure Green" to Color.Green,
            "Pure Blue" to Color.Blue,
            "Pure White" to Color.White,
            "Pure Black" to Color.Black,
            "Mid Gray (Uniformity)" to Color(0xFF808080)
        )
    }
    var index by remember { mutableIntStateOf(0) }
    val (label, bgColor) = colors[index]
    val fgColor = if (bgColor == Color.White || bgColor == Color.Green) Color.Black else Color.White

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .clickable { index = (index + 1) % colors.size }
                .padding(24.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "$label (${index + 1}/${colors.size}) • Tap screen to cycle",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }
            Text(
                text = "Tap anywhere for next screen pattern",
                color = fgColor.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun MultiTouchCanvasDialog(onDismiss: () -> Unit) {
    val activePointers = remember { mutableStateMapOf<Long, Offset>() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF090D12))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { change ->
                                    if (change.pressed) {
                                        activePointers[change.id.value] = change.position
                                    } else {
                                        activePointers.remove(change.id.value)
                                    }
                                    change.consume()
                                }
                            }
                        }
                    }
            ) {
                val step = 72.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += step
                }

                activePointers.values.forEach { pos ->
                    drawLine(
                        color = Color(0xFF34D399).copy(alpha = 0.45f),
                        start = Offset(0f, pos.y),
                        end = Offset(size.width, pos.y),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = Color(0xFF34D399).copy(alpha = 0.45f),
                        start = Offset(pos.x, 0f),
                        end = Offset(pos.x, size.height),
                        strokeWidth = 2f
                    )
                    drawCircle(
                        color = Color(0xFF34D399),
                        radius = 48.dp.toPx(),
                        center = pos,
                        style = Stroke(width = 4.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFF34D399).copy(alpha = 0.35f),
                        radius = 24.dp.toPx(),
                        center = pos
                    )
                }
            }

            Surface(
                color = Color(0xFF111822).copy(alpha = 0.9f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Multi-Touch Points: ${activePointers.size}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(onClick = onDismiss) {
                        Text("Close", color = Color.White)
                    }
                }
            }
        }
    }
}
