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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.model.JunkCategory
import com.sweepcore.cleaner.ui.SweepCoreViewModel
import com.sweepcore.cleaner.ui.SweepUiState
import com.sweepcore.cleaner.ui.components.ActionButtonVariant
import com.sweepcore.cleaner.ui.components.FileActionBottomSheet
import com.sweepcore.cleaner.ui.components.FileSheetTarget
import com.sweepcore.cleaner.ui.components.FileThumbnailBox
import com.sweepcore.cleaner.ui.components.ProgressActionButton
import com.sweepcore.cleaner.ui.components.SectionHeaderTitle
import com.sweepcore.cleaner.ui.components.SweepBentoCard
import com.sweepcore.cleaner.ui.components.SweepIcons
import com.sweepcore.cleaner.ui.theme.MonoDetailStyle
import com.sweepcore.cleaner.ui.theme.pressScale

private data class CleanerTabMeta(val label: String, val icon: ImageVector)

@Composable
fun CleanerScreen(
    state: SweepUiState,
    vm: SweepCoreViewModel
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        CleanerTabMeta("Junk & Corpses", SweepIcons.NavCleaner),
        CleanerTabMeta("Trash (${state.trashEntries.size})", Icons.Rounded.RestoreFromTrash),
        CleanerTabMeta("Whitelist (${state.whitelistRules.size})", Icons.Rounded.VerifiedUser)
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
            0 -> JunkScannerTab(state = state, vm = vm, onOpenFileSheet = { sheetTarget = it })
            1 -> TrashBinTab(state = state, vm = vm, onOpenFileSheet = { sheetTarget = it })
            2 -> WhitelistTab(state = state, vm = vm)
        }
    }

    sheetTarget?.let { target ->
        FileActionBottomSheet(
            target = target,
            onDismiss = { sheetTarget = null },
            onOpenWith = { vm.openFileWith(target.path) },
            onShare = { vm.shareFile(target.path) },
            onWhitelist = { vm.addWhitelistRule(target.path, "Excluded from Cleaner") }
        )
    }
}

@Composable
private fun JunkScannerTab(
    state: SweepUiState,
    vm: SweepCoreViewModel,
    onOpenFileSheet: (FileSheetTarget) -> Unit
) {
    val filtered = remember(state.junkItems, state.selectedJunkCategory) {
        val cat = state.selectedJunkCategory
        if (cat == null) state.junkItems else state.junkItems.filter { it.category == cat }
    }
    val selectedBytes = remember(filtered) { filtered.filter { it.selected }.sumOf { it.sizeBytes } }
    val selectedCount = remember(filtered) { filtered.count { it.selected } }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = state.selectedJunkCategory == null,
                    onClick = { vm.selectJunkCategory(null) },
                    label = { Text("All (${state.junkItems.size})") }
                )
            }
            items(JunkCategory.entries) { category ->
                val count = state.junkItems.count { it.category == category }
                FilterChip(
                    selected = state.selectedJunkCategory == category,
                    onClick = { vm.selectJunkCategory(category) },
                    label = { Text("${category.title} ($count)") }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProgressActionButton(
                label = "Rescan",
                runningLabel = "Scanning",
                isRunning = state.isScanningStorage,
                progress = state.scanStorageProgress,
                onClick = vm::scanStorageAndJunk,
                icon = Icons.Rounded.Refresh,
                variant = ActionButtonVariant.TONAL
            )
            OutlinedButton(onClick = vm::selectSafeJunkOnly, modifier = Modifier.pressScale()) {
                Text("Select Safe", maxLines = 1)
            }
            Spacer(Modifier.weight(1f))
            ProgressActionButton(
                label = if (state.config.dryRunMode) "Preview ($selectedCount)"
                else "Trash (${Formatters.formatBytes(selectedBytes)})",
                runningLabel = "Cleaning",
                isRunning = state.isCleaningJunk,
                progress = state.cleanProgress,
                enabled = selectedCount > 0,
                onClick = { vm.cleanSelectedJunk() },
                icon = Icons.Rounded.CleaningServices,
                variant = ActionButtonVariant.PRIMARY
            )
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    SweepBentoCard {
                        Text(
                            text = if (state.junkItems.isEmpty()) {
                                "Tap Rescan to hunt obsolete APKs, empty directories, temp logs, WhatsApp/Telegram clutter, old screenshots, forgotten downloads, and uninstalled app corpses. Tap any file for Open With..."
                            } else {
                                "No items detected in this category."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(filtered, key = { it.id }, contentType = { "junk_item" }) { item ->
                SweepBentoCard(
                    onClick = {
                        onOpenFileSheet(
                            FileSheetTarget(
                                path = item.path,
                                name = item.name,
                                sizeBytes = item.sizeBytes,
                                detail = item.detail,
                                isDirectory = item.isDirectory
                            )
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.selected,
                            onCheckedChange = { vm.toggleJunkSelection(item.id) }
                        )
                        FileThumbnailBox(
                            path = item.path,
                            isDirectory = item.isDirectory,
                            size = 48.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.detail} • ${Formatters.formatBytes(item.sizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.path,
                                style = MonoDetailStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { vm.addWhitelistRule(item.path, "Excluded from Cleaner") }) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = "Whitelist",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrashBinTab(
    state: SweepUiState,
    vm: SweepCoreViewModel,
    onOpenFileSheet: (FileSheetTarget) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SweepBentoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SectionHeaderTitle(
                            icon = Icons.Rounded.RestoreFromTrash,
                            title = "Safe Grace-Period Trash"
                        )
                        Text(
                            text = "Items stay recoverable for ${state.config.trashRetentionDays} day(s). Tap any item to Open With... or Restore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state.trashEntries.isNotEmpty()) {
                        OutlinedButton(onClick = vm::emptyTrash, modifier = Modifier.pressScale()) {
                            Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Empty", maxLines = 1)
                        }
                    }
                }
            }
        }

        if (state.trashEntries.isEmpty()) {
            item {
                SweepBentoCard {
                    Text(
                        "Trash bin is empty. Files cleaned with Trash enabled appear here for safe recovery.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(state.trashEntries, key = { it.id }, contentType = { "trash_item" }) { entry ->
            SweepBentoCard(
                onClick = {
                    onOpenFileSheet(
                        FileSheetTarget(
                            path = entry.trashedPath,
                            name = entry.displayName,
                            sizeBytes = entry.sizeBytes,
                            detail = "${entry.category} (Trashed)",
                            isDirectory = false
                        )
                    )
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FileThumbnailBox(path = entry.trashedPath, isDirectory = false, size = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${entry.category} • ${Formatters.formatBytes(entry.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            entry.originalPath,
                            style = MonoDetailStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(onClick = { vm.restoreTrash(entry) }, modifier = Modifier.pressScale()) {
                        Icon(Icons.Rounded.RestoreFromTrash, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Restore", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun WhitelistTab(state: SweepUiState, vm: SweepCoreViewModel) {
    var pattern by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SweepBentoCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeaderTitle(
                        icon = Icons.Rounded.VerifiedUser,
                        title = "Global Exclusion Rules"
                    )
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = { pattern = it },
                        label = { Text("Folder path or keyword (e.g. /sdcard/DCIM/Camera)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            if (pattern.isNotBlank()) {
                                vm.addWhitelistRule(pattern, note)
                                pattern = ""
                                note = ""
                            }
                        },
                        modifier = Modifier.pressScale()
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Exclusion")
                    }
                }
            }
        }

        items(state.whitelistRules, key = { it.id }, contentType = { "whitelist_item" }) { rule ->
            SweepBentoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rule.pattern, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(rule.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { vm.removeWhitelistRule(rule.id) }) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = "Remove rule")
                    }
                }
            }
        }
    }
}
