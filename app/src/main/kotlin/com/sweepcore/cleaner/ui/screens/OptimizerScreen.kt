package com.sweepcore.cleaner.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ContentPasteOff
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sweepcore.cleaner.core.data.Formatters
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
import com.sweepcore.cleaner.ui.theme.pressScale
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OptimizerScreen(
    state: SweepUiState,
    vm: SweepCoreViewModel,
    onOpenSettings: () -> Unit
) {
    LaunchedEffect(Unit) {
        vm.loadHealthAndPrivacy()
    }

    val battery = state.batteryHealth
    val storage = state.storageHealth

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Health, Privacy & Auto", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Text("Real hardware telemetry — zero placebo RAM killers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressActionButton(
                        label = "Refresh",
                        runningLabel = "Syncing",
                        isRunning = state.isLoadingHealth,
                        progress = state.healthLoadProgress,
                        onClick = vm::loadHealthAndPrivacy,
                        icon = Icons.Rounded.Refresh,
                        variant = ActionButtonVariant.TONAL
                    )
                    IconButton(onClick = onOpenSettings, modifier = Modifier.pressScale()) {
                        Icon(SweepIcons.SettingsGear, contentDescription = "Settings")
                    }
                }
            }
        }

        // Hardware & Battery Health
        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BatteryChargingFull, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Battery & Storage Health", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = vm::openBatterySettings) {
                            Text("Battery Settings", maxLines = 1)
                        }
                        OutlinedButton(onClick = { vm.toggleWirelessAdbDialog(true) }) {
                            Text("Wireless ADB", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Clipboard & Notification Hygiene
        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeaderTitle(
                        icon = Icons.Rounded.Security,
                        title = "Quick Privacy Hygiene"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    }
                }
            }
        }

        // Scheduled Auto-Clean & Rules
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

        // Battery & Data Hogs
        if (state.batteryHogs.isNotEmpty()) {
            item {
                SectionHeaderTitle(
                    icon = Icons.Rounded.DataUsage,
                    title = "Top Foreground & Data Consumers (7d)"
                )
            }
            items(state.batteryHogs.take(10), key = { it.packageName }) { hog ->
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

        // Privacy & Permission Hygiene
        if (state.permissionAudits.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PrivacyTip, null, tint = StatusWarning)
                    Spacer(Modifier.width(6.dp))
                    Text("Privacy & Permission Hygiene", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            items(state.permissionAudits.take(15), key = { it.packageName }) { audit ->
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
