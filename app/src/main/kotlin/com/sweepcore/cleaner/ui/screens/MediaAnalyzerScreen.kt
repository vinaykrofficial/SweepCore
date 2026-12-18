package com.sweepcore.cleaner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.ui.SweepCoreViewModel
import com.sweepcore.cleaner.ui.SweepUiState
import com.sweepcore.cleaner.ui.components.StorageTreemap
import com.sweepcore.cleaner.ui.components.SweepBentoCard
import kotlin.math.roundToInt

@Composable
fun MediaAnalyzerScreen(
    state: SweepUiState,
    vm: SweepCoreViewModel
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Duplicates & Blur", "Compressor", "Visual Map")

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = activeTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        when (activeTab) {
            0 -> MediaDuplicatesTab(state = state, vm = vm)
            1 -> MediaCompressorTab(state = state, vm = vm)
            2 -> VisualStorageMapTab(state = state, vm = vm)
        }
    }
}

@Composable
private fun MediaDuplicatesTab(state: SweepUiState, vm: SweepCoreViewModel) {
    val selectedBytes = state.duplicateGroups.flatMap { it.items }.filter { it.selectedForRemoval }.sumOf { it.sizeBytes }
    val selectedCount = state.duplicateGroups.flatMap { it.items }.count { it.selectedForRemoval }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "On-Device Duplicate, Burst, Blur & Dark Photo Finder",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Uses SHA-256 for exact duplicates, perceptual dHash for bursts, Laplacian variance for blurry shots, and luminance scoring for dark shots.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = vm::scanMediaIssues, enabled = !state.isScanningMedia) {
                            if (state.isScanningMedia) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("Analyzing...")
                            } else {
                                Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan Photos & Videos")
                            }
                        }
                        if (selectedCount > 0) {
                            FilledTonalButton(onClick = vm::cleanSelectedMedia) {
                                Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Trash $selectedCount (${Formatters.formatBytes(selectedBytes)})")
                            }
                        }
                    }
                }
            }
        }

        items(state.duplicateGroups, key = { it.groupId }) { group ->
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${group.type.label}: ${group.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    group.items.forEach { candidate ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = candidate.selectedForRemoval,
                                onCheckedChange = { vm.toggleMediaCandidate(group.groupId, candidate.id) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = candidate.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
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
private fun MediaCompressorTab(state: SweepUiState, vm: SweepCoreViewModel) {
    val preview = state.compressionPreview

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Photo Compressor & EXIF Stripper", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                        FilledTonalButton(onClick = vm::scanMediaIssues) {
                            Text("Load Device Photos")
                        }
                    }
                }
            }
        }

        if (preview != null) {
            item {
                SweepBentoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Preview: ${preview.fileName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Before: ${Formatters.formatBytes(preview.originalBytes)}  →  Estimated After: ${Formatters.formatBytes(preview.estimatedBytes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Resolution: ${preview.width}x${preview.height} • GPS EXIF present: ${if (preview.hasGpsExif) "Yes" else "No"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { vm.compressCurrentPreview(overwriteOriginal = false) }) {
                                Icon(Icons.Rounded.Compress, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save Copy")
                            }
                            OutlinedButton(onClick = { vm.compressCurrentPreview(overwriteOriginal = true) }) {
                                Text("Replace Original")
                            }
                        }
                    }
                }
            }
        }

        items(state.samplePhotos.take(25), key = { it.id }) { photo ->
            SweepBentoCard(onClick = { vm.previewCompression(photo) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(photo.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${photo.width}x${photo.height}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(Formatters.formatBytes(photo.sizeBytes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun VisualStorageMapTab(state: SweepUiState, vm: SweepCoreViewModel) {
    val current = state.storageRootNode

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Interactive Storage Treemap", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (state.storageNavStack.size > 1) {
                                OutlinedButton(onClick = { vm.popStorageTree() }) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Up")
                                }
                            }
                            FilledTonalButton(onClick = { vm.buildStorageTree(null) }) {
                                Icon(Icons.Rounded.AccountTree, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Analyze")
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
                        onNodeClick = { node ->
                            if (node.isDirectory) vm.buildStorageTree(node.path)
                        }
                    )
                }
            }
        }

        items(current?.children ?: emptyList(), key = { it.path }) { node ->
            SweepBentoCard(onClick = { if (node.isDirectory) vm.buildStorageTree(node.path) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (node.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(node.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (node.isDirectory) "${node.childCount} item(s)" else "File",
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
