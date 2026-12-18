package com.sweepcore.cleaner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.ui.SweepCoreViewModel
import com.sweepcore.cleaner.ui.SweepUiState
import com.sweepcore.cleaner.ui.components.ActionButtonVariant
import com.sweepcore.cleaner.ui.components.FileActionBottomSheet
import com.sweepcore.cleaner.ui.components.FileSheetTarget
import com.sweepcore.cleaner.ui.components.FileThumbnailBox
import com.sweepcore.cleaner.ui.components.ProgressActionButton
import com.sweepcore.cleaner.ui.components.SectionHeaderTitle
import com.sweepcore.cleaner.ui.components.StorageTreemap
import com.sweepcore.cleaner.ui.components.SweepBentoCard
import com.sweepcore.cleaner.ui.components.SweepIcons
import com.sweepcore.cleaner.ui.theme.pressScale
import kotlin.math.roundToInt

private data class MediaTabMeta(val label: String, val icon: ImageVector)

@Composable
fun MediaAnalyzerScreen(
    state: SweepUiState,
    vm: SweepCoreViewModel
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        MediaTabMeta("Duplicates", SweepIcons.NavMedia),
        MediaTabMeta("Compressor", Icons.Rounded.Compress),
        MediaTabMeta("Visual Map", SweepIcons.TreemapGrid)
    )
    var sheetTarget by remember { mutableStateOf<FileSheetTarget?>(null) }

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
            0 -> MediaDuplicatesTab(state = state, vm = vm, onOpenFileSheet = { sheetTarget = it })
            1 -> MediaCompressorTab(state = state, vm = vm, onOpenFileSheet = { sheetTarget = it })
            2 -> VisualStorageMapTab(state = state, vm = vm, onOpenFileSheet = { sheetTarget = it })
        }
    }

    sheetTarget?.let { target ->
        FileActionBottomSheet(
            target = target,
            onDismiss = { sheetTarget = null },
            onOpenWith = { vm.openFileWith(target.path) },
            onShare = { vm.shareFile(target.path) },
            onWhitelist = { vm.addWhitelistRule(target.path, "Excluded from Media Optimizer") }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MediaDuplicatesTab(
    state: SweepUiState,
    vm: SweepCoreViewModel,
    onOpenFileSheet: (FileSheetTarget) -> Unit
) {
    val selectedBytes = remember(state.duplicateGroups) {
        state.duplicateGroups.flatMap { it.items }.filter { it.selectedForRemoval }.sumOf { it.sizeBytes }
    }
    val selectedCount = remember(state.duplicateGroups) {
        state.duplicateGroups.flatMap { it.items }.count { it.selectedForRemoval }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeaderTitle(
                        icon = SweepIcons.NavMedia,
                        title = "Duplicate, Burst, Blur & Dark Finder"
                    )
                    Text(
                        "SHA-256 exact duplicates, dHash bursts, Laplacian blur, and luminance scoring. Tap any thumbnail or filename to Open With...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProgressActionButton(
                            label = "Scan Photos & Videos",
                            runningLabel = "Analyzing",
                            isRunning = state.isScanningMedia,
                            progress = state.mediaScanProgress,
                            onClick = vm::scanMediaIssues,
                            icon = SweepIcons.NavMedia,
                            variant = ActionButtonVariant.PRIMARY
                        )
                        if (selectedCount > 0) {
                            ProgressActionButton(
                                label = "Trash $selectedCount (${Formatters.formatBytes(selectedBytes)})",
                                runningLabel = "Cleaning",
                                isRunning = state.isCleaningJunk,
                                progress = state.cleanProgress,
                                onClick = vm::cleanSelectedMedia,
                                icon = Icons.Rounded.CleaningServices,
                                variant = ActionButtonVariant.TONAL
                            )
                        }
                    }
                }
            }
        }

        items(state.duplicateGroups, key = { it.groupId }, contentType = { "dup_group" }) { group ->
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${group.type.label}: ${group.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    group.items.forEach { candidate ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onOpenFileSheet(
                                        FileSheetTarget(
                                            path = candidate.path,
                                            name = candidate.name,
                                            sizeBytes = candidate.sizeBytes,
                                            detail = "${group.type.label} • ${candidate.width}x${candidate.height}",
                                            isDirectory = false
                                        )
                                    )
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = candidate.selectedForRemoval,
                                onCheckedChange = { vm.toggleMediaCandidate(group.groupId, candidate.id) }
                            )
                            FileThumbnailBox(
                                path = candidate.path,
                                isDirectory = false,
                                size = 54.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = candidate.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${Formatters.formatBytes(candidate.sizeBytes)} • ${candidate.width}x${candidate.height}" +
                                        if (candidate.qualityScore > 0f) " • Score ${candidate.qualityScore.roundToInt()}" else "",
                                    style = MaterialTheme.typography.labelSmall,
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
private fun MediaCompressorTab(
    state: SweepUiState,
    vm: SweepCoreViewModel,
    onOpenFileSheet: (FileSheetTarget) -> Unit
) {
    val preview = state.compressionPreview

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderTitle(
                        icon = Icons.Rounded.Compress,
                        title = "Photo Compressor & EXIF Stripper"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Strip GPS & Camera EXIF Metadata", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.config.stripExifByDefault,
                            onCheckedChange = { enabled -> vm.updateConfig { it.copy(stripExifByDefault = enabled) } }
                        )
                    }
                    Text("JPEG Quality: ${state.config.jpegQuality}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = state.config.jpegQuality.toFloat(),
                        onValueChange = { vm.updateCompressionQuality(it.roundToInt()) },
                        valueRange = 35f..95f
                    )
                    if (state.samplePhotos.isEmpty()) {
                        ProgressActionButton(
                            label = "Load Device Photos",
                            runningLabel = "Loading",
                            isRunning = state.isScanningMedia,
                            progress = state.mediaScanProgress,
                            onClick = vm::scanMediaIssues,
                            icon = SweepIcons.NavMedia,
                            variant = ActionButtonVariant.TONAL
                        )
                    }
                }
            }
        }

        if (preview != null) {
            item {
                SweepBentoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FileThumbnailBox(path = preview.sourcePath, isDirectory = false, size = 64.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Preview: ${preview.fileName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${Formatters.formatBytes(preview.originalBytes)} → ~${Formatters.formatBytes(preview.estimatedBytes)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${preview.width}x${preview.height} • GPS EXIF: ${if (preview.hasGpsExif) "Yes" else "No"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.compressCurrentPreview(overwriteOriginal = false) },
                                modifier = Modifier.pressScale()
                            ) {
                                Icon(Icons.Rounded.Compress, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save Copy", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { vm.compressCurrentPreview(overwriteOriginal = true) },
                                modifier = Modifier.pressScale()
                            ) {
                                Text("Replace", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { vm.openFileWith(preview.sourcePath) },
                                modifier = Modifier.pressScale()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        items(state.samplePhotos.take(25), key = { it.id }, contentType = { "compress_photo" }) { photo ->
            SweepBentoCard(onClick = { vm.previewCompression(photo) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FileThumbnailBox(
                        path = photo.path,
                        isDirectory = false,
                        size = 50.dp,
                        modifier = Modifier.clickable {
                            onOpenFileSheet(
                                FileSheetTarget(
                                    path = photo.path,
                                    name = photo.name,
                                    sizeBytes = photo.sizeBytes,
                                    detail = "${photo.width}x${photo.height}",
                                    isDirectory = false
                                )
                            )
                        }
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(photo.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${photo.width}x${photo.height} • Tap row to compress, thumb to Open With", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(Formatters.formatBytes(photo.sizeBytes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisualStorageMapTab(
    state: SweepUiState,
    vm: SweepCoreViewModel,
    onOpenFileSheet: (FileSheetTarget) -> Unit
) {
    val current = state.storageRootNode

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderTitle(
                        icon = SweepIcons.TreemapGrid,
                        title = "Interactive Storage Treemap"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProgressActionButton(
                            label = if (current != null) "Re-analyze" else "Analyze",
                            runningLabel = "Analyzing",
                            isRunning = state.isAnalyzingTree,
                            progress = state.storageTreeProgress,
                            onClick = { vm.buildStorageTree() },
                            icon = SweepIcons.TreemapGrid,
                            variant = ActionButtonVariant.TONAL
                        )
                        if (state.storageNavStack.size > 1) {
                            OutlinedButton(onClick = { vm.popStorageTree() }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Up", maxLines = 1)
                            }
                            OutlinedButton(onClick = { vm.buildStorageTree(resetToRoot = true) }) {
                                Icon(Icons.Rounded.Home, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Root", maxLines = 1)
                            }
                        }
                    }
                    if (current != null) {
                        Text(
                            text = "${current.path} (${Formatters.formatBytes(current.sizeBytes)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StorageTreemap(
                        nodes = current?.children ?: emptyList(),
                        hasAnalyzed = current != null,
                        onNodeClick = { node ->
                            if (node.isDirectory) {
                                vm.buildStorageTree(node.path)
                            } else {
                                onOpenFileSheet(
                                    FileSheetTarget(
                                        path = node.path,
                                        name = node.name,
                                        sizeBytes = node.sizeBytes,
                                        detail = "File in Explorer",
                                        isDirectory = false
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }

        items(current?.children ?: emptyList(), key = { it.path }, contentType = { "storage_node" }) { node ->
            SweepBentoCard(
                onClick = {
                    if (node.isDirectory) {
                        vm.buildStorageTree(node.path)
                    } else {
                        onOpenFileSheet(
                            FileSheetTarget(
                                path = node.path,
                                name = node.name,
                                sizeBytes = node.sizeBytes,
                                detail = "Storage Explorer",
                                isDirectory = false
                            )
                        )
                    }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FileThumbnailBox(
                        path = node.path,
                        isDirectory = node.isDirectory,
                        size = 46.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(node.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (node.isDirectory) "${node.childCount} item(s)" else "Tap to Open With...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = Formatters.formatBytes(node.sizeBytes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
