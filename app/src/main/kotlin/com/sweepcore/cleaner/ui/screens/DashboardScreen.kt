package com.sweepcore.cleaner.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.model.JunkCategory
import com.sweepcore.cleaner.core.model.ShizukuState
import com.sweepcore.cleaner.ui.SweepCoreViewModel
import com.sweepcore.cleaner.ui.SweepUiState
import com.sweepcore.cleaner.ui.components.ActionButtonVariant
import com.sweepcore.cleaner.ui.components.ProgressActionButton
import com.sweepcore.cleaner.ui.components.SectionHeaderTitle
import com.sweepcore.cleaner.ui.components.ShizukuStatusPill
import com.sweepcore.cleaner.ui.components.StorageDonutChart
import com.sweepcore.cleaner.ui.components.SweepBentoCard
import com.sweepcore.cleaner.ui.components.SweepIcons
import com.sweepcore.cleaner.ui.components.categoryColor
import com.sweepcore.cleaner.ui.theme.StatusDanger
import com.sweepcore.cleaner.ui.theme.StatusHealthy
import com.sweepcore.cleaner.ui.theme.StatusInfo
import com.sweepcore.cleaner.ui.theme.StatusWarning
import com.sweepcore.cleaner.ui.theme.pressScale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: SweepUiState,
    vm: SweepCoreViewModel,
    onOpenCleanerCategory: (JunkCategory) -> Unit,
    onOpenSettings: () -> Unit
) {
    val overview = state.storageOverview
    val totalJunkBytes = state.junkItems.filter { it.selected }.sumOf { it.sizeBytes }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = SweepIcons.LogoMark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "SweepCore",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (state.config.dryRunMode) "Dry-Run Preview Mode ON"
                            else "Rootless Storage & Health",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.config.dryRunMode) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShizukuStatusPill(
                        state = state.shizukuState,
                        onClick = {
                            if (state.shizukuState == ShizukuState.PERMISSION_REQUIRED) {
                                vm.requestShizukuPermission()
                            } else {
                                vm.toggleWirelessAdbDialog(true)
                            }
                        }
                    )
                    IconButton(onClick = onOpenSettings, modifier = Modifier.pressScale()) {
                        Icon(SweepIcons.SettingsGear, contentDescription = "Settings")
                    }
                }
            }
        }

        if (!state.hasAllFilesAccess || !state.hasUsageStatsAccess) {
            item {
                SweepBentoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = StatusWarning
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Grant Optional Access for Full Scans",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "No root required. Standard permissions allow safe scanning; All Files Access & Usage Access unlock APK/orphan detection and per-app cache size metrics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!state.hasAllFilesAccess) {
                                FilledTonalButton(onClick = vm::openAllFilesSettings, modifier = Modifier.pressScale()) {
                                    Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("All Files")
                                }
                            }
                            if (!state.hasUsageStatsAccess) {
                                FilledTonalButton(onClick = vm::openUsageAccessSettings, modifier = Modifier.pressScale()) {
                                    Icon(Icons.Rounded.WarningAmber, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Usage Access")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            val score = state.healthScore
            val scoreVal = score?.totalScore ?: 100
            val scoreColor = when {
                scoreVal >= 88 -> StatusHealthy
                scoreVal >= 70 -> StatusInfo
                else -> StatusWarning
            }
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            color = scoreColor.copy(alpha = 0.14f),
                            shape = CircleShape,
                            modifier = Modifier.size(58.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$scoreVal",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = scoreColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Phone Health",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                Surface(
                                    color = scoreColor.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                ) {
                                    Text(
                                        text = score?.gradeLabel ?: "Optimal",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = scoreColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = score?.summary ?: "Tap Optimize to run full storage, security & startup check",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (score != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScorePillChip("Storage", score.storageScore, Modifier.weight(1f))
                            ScorePillChip("Security", score.securityScore, Modifier.weight(1f))
                            ScorePillChip("Startup", score.startupScore, Modifier.weight(1f))
                            ScorePillChip("Payment", score.paymentScore, Modifier.weight(1f))
                        }
                    }
                    ProgressActionButton(
                        label = "Optimize",
                        runningLabel = "Optimizing",
                        isRunning = state.isOptimizingAll,
                        progress = state.optimizeProgress,
                        icon = Icons.Rounded.AutoFixHigh,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = vm::runOneTapOptimize
                    )
                }
            }
        }

        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        StorageDonutChart(
                            slices = overview?.slices ?: emptyList(),
                            usedBytes = overview?.usedBytes ?: 0L,
                            totalBytes = overview?.totalBytes ?: 1L,
                            isScanning = state.isScanningStorage
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Device Storage",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${Formatters.formatBytes(overview?.usedBytes ?: 0L)} / ${Formatters.formatBytes(overview?.totalBytes ?: 0L)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.junkItems.isNotEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "Reclaimable: ${Formatters.formatBytes(totalJunkBytes)}",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProgressActionButton(
                                    label = "Scan",
                                    runningLabel = "Scanning",
                                    isRunning = state.isScanningStorage,
                                    progress = state.scanStorageProgress,
                                    onClick = vm::scanStorageAndJunk,
                                    icon = SweepIcons.RadarPulse,
                                    variant = ActionButtonVariant.PRIMARY
                                )
                                if (state.junkItems.any { it.selected } || state.isCleaningJunk) {
                                    ProgressActionButton(
                                        label = "Clean",
                                        runningLabel = "Cleaning",
                                        isRunning = state.isCleaningJunk,
                                        progress = state.cleanProgress,
                                        onClick = { vm.cleanSelectedJunk() },
                                        icon = Icons.Rounded.CleaningServices,
                                        variant = ActionButtonVariant.TONAL
                                    )
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (overview?.slices ?: emptyList()).forEach { slice ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(categoryColor(slice.type))
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "${slice.type.label}: ${Formatters.formatBytes(slice.bytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeaderTitle(
                icon = SweepIcons.NavCleaner,
                title = "Quick Clean Breakdown"
            )
        }

        items(overview?.quickCleanCards ?: emptyList(), key = { it.category.name }) { card ->
            SweepBentoCard(onClick = { onOpenCleanerCategory(card.category) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = card.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (card.itemCount == 0) "Not scanned or 0 items"
                            else "${card.itemCount} item(s) • ${Formatters.formatBytes(card.totalBytes)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (card.itemCount > 0) {
                        OutlinedButton(
                            onClick = { vm.quickCleanCategory(card.category) },
                            modifier = Modifier.pressScale()
                        ) {
                            Icon(Icons.Rounded.AutoDelete, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clean", maxLines = 1)
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Open",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (state.scanHistory.isNotEmpty()) {
            item {
                SectionHeaderTitle(
                    icon = Icons.Rounded.History,
                    title = "Recent Maintenance Log"
                )
            }
            items(state.scanHistory.take(4), key = { it.id }) { entry ->
                SweepBentoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = entry.actionLabel + if (entry.wasDryRun) " (Dry-Run)" else "",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${entry.itemsAffected} item(s) • ${Formatters.formatRelativeTime(entry.timestampMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = Formatters.formatBytes(entry.bytesReclaimed),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScorePillChip(label: String, value: Int, modifier: Modifier = Modifier) {
    val color = when {
        value >= 88 -> StatusHealthy
        value >= 70 -> StatusInfo
        else -> StatusDanger
    }
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
