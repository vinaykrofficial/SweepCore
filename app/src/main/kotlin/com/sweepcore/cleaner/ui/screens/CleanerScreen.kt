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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.model.JunkCategory
import com.sweepcore.cleaner.ui.SweepCoreViewModel
import com.sweepcore.cleaner.ui.SweepUiState
import com.sweepcore.cleaner.ui.components.SweepBentoCard

@Composable
fun CleanerScreen(
    state: SweepUiState,
    vm: SweepCoreViewModel
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Junk & Corpses", "Trash Bin (${state.trashEntries.size})", "Whitelist (${state.whitelistRules.size})")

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
            0 -> JunkScannerTab(state = state, vm = vm)
            1 -> TrashBinTab(state = state, vm = vm)
            2 -> WhitelistTab(state = state, vm = vm)
        }
    }
}

@Composable
private fun JunkScannerTab(state: SweepUiState, vm: SweepCoreViewModel) {
    val filtered = remember(state.junkItems, state.selectedJunkCategory) {
        val cat = state.selectedJunkCategory
        if (cat == null) state.junkItems else state.junkItems.filter { it.category == cat }
    }
    val selectedBytes = filtered.filter { it.selected }.sumOf { it.sizeBytes }
    val selectedCount = filtered.count { it.selected }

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
            FilledTonalButton(onClick = vm::scanStorageAndJunk, enabled = !state.isScanningStorage) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (state.isScanningStorage) "Scanning..." else "Rescan")
            }
            OutlinedButton(onClick = vm::selectSafeJunkOnly) {
                Text("Select Safe")
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { vm.cleanSelectedJunk(moveToTrash = true) },
                enabled = selectedCount > 0
            ) {
                Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (state.config.dryRunMode) "Preview ($selectedCount)"
                    else "Trash (${Formatters.formatBytes(selectedBytes)})",
                    maxLines = 1,
                    softWrap = false
                )
            }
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
                                "Tap Rescan to hunt obsolete APKs, empty directories, temp logs, WhatsApp/Telegram clutter, old screenshots, forgotten downloads, and uninstalled app corpses."
                            } else {
                                "No items detected in this category."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(filtered, key = { it.id }) { item ->
                SweepBentoCard(onClick = { vm.toggleJunkSelection(item.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.selected,
                            onCheckedChange = { vm.toggleJunkSelection(item.id) }
                        )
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
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = item.path,
                                style = MaterialTheme.typography.labelSmall,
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
private fun TrashBinTab(state: SweepUiState, vm: SweepCoreViewModel) {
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Safe Grace-Period Trash", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Items stay recoverable for ${state.config.trashRetentionDays} day(s) before auto-purge.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state.trashEntries.isNotEmpty()) {
                        OutlinedButton(onClick = vm::emptyTrash) {
                            Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Empty")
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

        items(state.trashEntries, key = { it.id }) { entry ->
            SweepBentoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${entry.category} • ${Formatters.formatBytes(entry.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            entry.originalPath,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(onClick = { vm.restoreTrash(entry) }) {
                        Icon(Icons.Rounded.RestoreFromTrash, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Restore")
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
                    Text("Global Exclusion Rules", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                        }
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Exclusion")
                    }
                }
            }
        }

        items(state.whitelistRules, key = { it.id }) { rule ->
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
