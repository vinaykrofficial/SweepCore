package com.sweepcore.cleaner.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.model.HealthCategory
import com.sweepcore.cleaner.core.model.JunkCategory
import com.sweepcore.cleaner.core.model.SecurityRiskLevel
import com.sweepcore.cleaner.core.model.ShizukuState
import com.sweepcore.cleaner.ui.SweepCoreViewModel
import com.sweepcore.cleaner.ui.SweepUiState
import com.sweepcore.cleaner.ui.components.ActionButtonVariant
import com.sweepcore.cleaner.ui.components.PhoneHealthBadge
import com.sweepcore.cleaner.ui.components.ProgressActionButton
import com.sweepcore.cleaner.ui.components.floatingListPadding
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
    var inspectCategory by remember { mutableStateOf<HealthCategory?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = floatingListPadding(),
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
                        PhoneHealthBadge(
                            score = scoreVal,
                            accentColor = scoreColor
                        )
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
                            ScorePillChip(
                                label = "Storage",
                                value = score.storageScore,
                                onClick = { inspectCategory = HealthCategory.STORAGE },
                                modifier = Modifier.weight(1f)
                            )
                            ScorePillChip(
                                label = "Security",
                                value = score.securityScore,
                                onClick = { inspectCategory = HealthCategory.SECURITY },
                                modifier = Modifier.weight(1f)
                            )
                            ScorePillChip(
                                label = "Startup",
                                value = score.startupScore,
                                onClick = { inspectCategory = HealthCategory.STARTUP },
                                modifier = Modifier.weight(1f)
                            )
                            ScorePillChip(
                                label = "Payment",
                                value = score.paymentScore,
                                onClick = { inspectCategory = HealthCategory.PAYMENT },
                                modifier = Modifier.weight(1f)
                            )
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
                    AnimatedVisibility(
                        visible = state.isOptimizeBannerVisible && state.optimizeSteps.isNotEmpty(),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OptimizeProgressWidget(
                            steps = state.optimizeSteps,
                            isDone = state.optimizeBannerDone,
                            finalScore = scoreVal
                        )
                    }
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

    inspectCategory?.let { category ->
        HealthScoreBreakdownDialog(
            category = category,
            state = state,
            vm = vm,
            onOpenCleanerCategory = { junkCat ->
                inspectCategory = null
                onOpenCleanerCategory(junkCat)
            },
            onDismiss = { inspectCategory = null }
        )
    }
}

@Composable
private fun ScorePillChip(
    label: String,
    value: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = when {
        value >= 88 -> StatusHealthy
        value >= 70 -> StatusInfo
        else -> StatusDanger
    }
    Surface(
        onClick = onClick,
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

@Composable
private fun OptimizeProgressWidget(
    steps: List<com.sweepcore.cleaner.core.model.OptimizeStepItem>,
    isDone: Boolean,
    finalScore: Int
) {
    val borderColor = if (isDone) StatusHealthy else MaterialTheme.colorScheme.primary
    Surface(
        color = borderColor.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = StatusHealthy,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = StatusHealthy
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Optimizing device...",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = if (isDone) "Score $finalScore%" else "Running",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            steps.forEach { step ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when {
                        step.isDone -> Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = StatusHealthy,
                            modifier = Modifier.size(14.dp)
                        )
                        step.isActive -> CircularProgressIndicator(
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 1.8.dp
                        )
                        else -> Box(
                            modifier = Modifier
                                .padding(3.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (step.isActive) FontWeight.Bold else FontWeight.Medium
                        )
                        if (step.detail.isNotBlank()) {
                            Text(
                                text = step.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthScoreBreakdownDialog(
    category: HealthCategory,
    state: SweepUiState,
    vm: SweepCoreViewModel,
    onOpenCleanerCategory: (JunkCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val score = state.healthScore
    val catScore = when (category) {
        HealthCategory.STORAGE -> score?.storageScore ?: 100
        HealthCategory.SECURITY -> score?.securityScore ?: 100
        HealthCategory.STARTUP -> score?.startupScore ?: 100
        HealthCategory.PAYMENT -> score?.paymentScore ?: 100
    }
    val scoreColor = when {
        catScore >= 88 -> StatusHealthy
        catScore >= 70 -> StatusInfo
        else -> StatusDanger
    }
    val catIcon = when (category) {
        HealthCategory.STORAGE -> Icons.Rounded.Storage
        HealthCategory.SECURITY -> Icons.Rounded.Security
        HealthCategory.STARTUP -> Icons.Rounded.Bolt
        HealthCategory.PAYMENT -> Icons.Rounded.VerifiedUser
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(catIcon, contentDescription = null, tint = scoreColor)
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = scoreColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "$catScore / 100",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = scoreColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (category) {
                    HealthCategory.STORAGE -> {
                        val usedPct = ((state.storageHealth?.usedFraction ?: 0.5f) * 100).toInt()
                        val freeText = Formatters.formatBytes(state.storageHealth?.availableBytes ?: 0L)
                        BreakdownSectionCard(
                            heading = "Why score is $catScore/100",
                            lines = listOf(
                                "Storage used: $usedPct% ($freeText free). Threshold penalties apply above 75% (-5), 85% (-12), and 92% (-20).",
                                "Detected junk: ${state.junkItems.size} item(s) (-1 pt per 2 items, max -10)."
                            )
                        )
                        BreakdownSectionCard(
                            heading = "Changes required to reach 100",
                            lines = buildList {
                                if (state.junkItems.isNotEmpty()) {
                                    add("Clean the ${state.junkItems.size} detected junk item(s) using Cleaner or Optimize.")
                                }
                                if (usedPct > 75) {
                                    add("Free enough apps/media to bring storage usage under 75%.")
                                }
                                if (isEmpty()) {
                                    add("Storage capacity and clutter are already optimal (100/100).")
                                }
                            }
                        )
                        if (state.junkItems.isNotEmpty()) {
                            val grouped = state.junkItems.groupBy { it.category }
                            grouped.forEach { (junkCat, items) ->
                                val bytes = items.sumOf { it.sizeBytes }
                                Surface(
                                    onClick = { onOpenCleanerCategory(junkCat) },
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(junkCat.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                            Text("${items.size} item(s) • ${Formatters.formatBytes(bytes)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("Open", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            OutlinedButton(onClick = vm::scanStorageAndJunk, modifier = Modifier.fillMaxWidth()) {
                                Text("Scan Storage Now")
                            }
                        }
                    }

                    HealthCategory.SECURITY -> {
                        val highItems = state.securityItems.filter { it.riskLevel == SecurityRiskLevel.HIGH }
                        val medItems = state.securityItems.filter { it.riskLevel == SecurityRiskLevel.MEDIUM }
                        val lowItems = state.securityItems.filter { it.riskLevel == SecurityRiskLevel.LOW }
                        BreakdownSectionCard(
                            heading = "Why score is $catScore/100",
                            lines = listOf(
                                "High Risk apps: ${highItems.size} (-18 pts each).",
                                "Medium Risk apps: ${medItems.size} (-7 pts each).",
                                "Advisory (sideloaded/low SDK only): ${lowItems.size} (0 pt deduction)."
                            )
                        )
                        BreakdownSectionCard(
                            heading = "Changes required to reach 100",
                            lines = buildList {
                                if (highItems.isNotEmpty()) {
                                    add("Uninstall or restrict the ${highItems.size} High Risk app(s) combining sensitive permissions (SMS/Call Log/Background Mic/Installer).")
                                }
                                if (medItems.isNotEmpty()) {
                                    add("Replace sideloaded or debuggable Medium Risk apps with signed Google Play / trusted store releases, or revoke overlay/install privileges.")
                                }
                                if (state.securityItems.isEmpty()) {
                                    add("Run a Security Scan (or tap Optimize) to inspect installed packages.")
                                } else if (highItems.isEmpty() && medItems.isEmpty()) {
                                    add("No High or Medium app risks detected (100/100).")
                                }
                            }
                        )
                        val actionable = (highItems + medItems).take(30)
                        if (actionable.isNotEmpty()) {
                            Text(
                                text = "Flagged Apps (tap to inspect permissions)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            actionable.forEach { item ->
                                val c = if (item.riskLevel == SecurityRiskLevel.HIGH) StatusDanger else StatusWarning
                                Surface(
                                    onClick = { vm.openAppSettings(item.packageName) },
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(item.appLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                            Text(item.riskLevel.label, style = MaterialTheme.typography.labelSmall, color = c, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = item.reasons.joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            OutlinedButton(onClick = vm::runSecurityAndPaymentScan, modifier = Modifier.fillMaxWidth()) {
                                Text("Scan App Security")
                            }
                        }
                    }

                    HealthCategory.STARTUP -> {
                        val unrestricted = state.autoLaunchApps.filter { !it.isBackgroundRestricted }
                        BreakdownSectionCard(
                            heading = "Why score is $catScore/100",
                            lines = listOf(
                                "${unrestricted.size} third-party app(s) are allowed to auto-launch at boot or run unrestricted in background (-2 pts each, capped at -35).",
                                "${state.autoLaunchApps.size - unrestricted.size} startup app(s) already restricted."
                            )
                        )
                        BreakdownSectionCard(
                            heading = "Changes required to reach 100",
                            lines = buildList {
                                if (unrestricted.isNotEmpty()) {
                                    add("Restrict non-essential boot receivers below (1-tap with Shizuku, or via Android App Info -> Battery -> Restricted).")
                                } else if (state.autoLaunchApps.isEmpty()) {
                                    add("Scan startup apps or tap Optimize to check boot receivers.")
                                } else {
                                    add("All unnecessary auto-launch receivers are restricted (100/100).")
                                }
                            }
                        )
                        if (unrestricted.isNotEmpty()) {
                            Text(
                                text = "Unrestricted Auto-Launch Apps (${unrestricted.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            unrestricted.take(30).forEach { appInfo ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(appInfo.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${appInfo.receiverCount} boot receiver(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        TextButton(onClick = { vm.toggleAutoLaunchRestrict(appInfo) }) {
                                            Text(if (state.shizukuState == ShizukuState.READY) "Restrict" else "App Info")
                                        }
                                    }
                                }
                            }
                        } else {
                            OutlinedButton(onClick = vm::scanAutoLaunch, modifier = Modifier.fillMaxWidth()) {
                                Text("Scan Startup Apps")
                            }
                        }
                    }

                    HealthCategory.PAYMENT -> {
                        val report = state.paymentReport
                        BreakdownSectionCard(
                            heading = "Why score is $catScore/100",
                            lines = if (report == null) {
                                listOf("Tap Optimize or Check Environment to inspect overlays, Accessibility, ADB & network safety.")
                            } else {
                                listOf(
                                    "Screen Overlay apps: ${report.overlayApps.size} (-6 pts each).",
                                    "Accessibility services enabled: ${report.accessibilityServices.size} (-8 pts each).",
                                    "USB Debugging (ADB): ${if (report.adbEnabled) "Enabled (-10 pts)" else "Disabled (0 pts)"}.",
                                    "Connection: ${report.wifiSummary} • VPN: ${if (report.vpnActive) "Active" else "Off"}."
                                )
                            }
                        )
                        BreakdownSectionCard(
                            heading = "Changes required to reach 100",
                            lines = buildList {
                                if (report == null) {
                                    add("Run a payment environment check.")
                                } else {
                                    if (report.adbEnabled) add("Disable USB Debugging in Developer Options during financial sessions.")
                                    if (report.overlayApps.isNotEmpty()) add("Disable 'Display over other apps' for: ${report.overlayApps.take(5).joinToString(", ")}.")
                                    if (report.accessibilityServices.isNotEmpty()) add("Turn off third-party Accessibility services: ${report.accessibilityServices.take(5).joinToString(", ")}.")
                                    if (report.adbEnabled.not() && report.overlayApps.isEmpty() && report.accessibilityServices.isEmpty()) {
                                        add("Payment environment has no overlay, Accessibility, or ADB risks (100/100).")
                                    }
                                }
                            }
                        )
                        OutlinedButton(onClick = vm::runSecurityAndPaymentScan, modifier = Modifier.fillMaxWidth()) {
                            Text("Re-check Payment Environment")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun BreakdownSectionCard(
    heading: String,
    lines: List<String>
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            lines.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
