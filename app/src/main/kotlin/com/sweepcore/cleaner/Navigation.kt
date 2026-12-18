package com.sweepcore.cleaner

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.sweepcore.cleaner.core.model.ShizukuState
import com.sweepcore.cleaner.ui.SweepCoreViewModel
import com.sweepcore.cleaner.ui.components.SweepIcons
import com.sweepcore.cleaner.ui.screens.AppsScreen
import com.sweepcore.cleaner.ui.screens.CleanerScreen
import com.sweepcore.cleaner.ui.screens.DashboardScreen
import com.sweepcore.cleaner.ui.screens.IntroScreen
import com.sweepcore.cleaner.ui.screens.MediaAnalyzerScreen
import com.sweepcore.cleaner.ui.screens.OptimizerScreen
import com.sweepcore.cleaner.ui.screens.SettingsScreen
import com.sweepcore.cleaner.ui.theme.SweepMotion

private data class NavDestination(
    val key: NavKey,
    val label: String,
    val icon: ImageVector
)

private val DESTINATIONS = listOf(
    NavDestination(DashboardKey, "Overview", SweepIcons.NavOverview),
    NavDestination(CleanerKey, "Cleaner", SweepIcons.NavCleaner),
    NavDestination(MediaKey, "Media", SweepIcons.NavMedia),
    NavDestination(AppsKey, "Apps", SweepIcons.NavApps),
    NavDestination(HealthKey, "Health", SweepIcons.NavHealth)
)

@Composable
fun MainNavigation(vm: SweepCoreViewModel) {
    var currentTab by remember { mutableStateOf<NavKey>(DashboardKey) }
    var showSettings by remember { mutableStateOf(false) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (!state.config.hasCompletedOnboarding) {
        IntroScreen(
            onFinish = {
                showSettings = false
                vm.completeOnboarding()
            }
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!showSettings) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    DESTINATIONS.forEach { dest ->
                        NavigationBarItem(
                            selected = currentTab == dest.key,
                            onClick = { currentTab = dest.key },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label, maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            val activeDestination: NavKey = if (showSettings) SettingsKey else currentTab
            AnimatedContent(
                targetState = activeDestination,
                transitionSpec = {
                    (fadeIn(SweepMotion.uiTween(SweepMotion.DURATION_UI_FAST_MS)) +
                        scaleIn(
                            initialScale = 0.96f,
                            animationSpec = SweepMotion.uiTween(SweepMotion.DURATION_UI_FAST_MS)
                        )).togetherWith(fadeOut(SweepMotion.uiTween(120)))
                },
                label = "mainRouteTransition"
            ) { destination ->
                when (destination) {
                    SettingsKey -> SettingsScreen(
                        state = state,
                        vm = vm,
                        onBack = { showSettings = false }
                    )
                    DashboardKey -> DashboardScreen(
                        state = state,
                        vm = vm,
                        onOpenCleanerCategory = { category ->
                            vm.selectJunkCategory(category)
                            currentTab = CleanerKey
                        },
                        onOpenSettings = { showSettings = true }
                    )
                    CleanerKey -> CleanerScreen(state = state, vm = vm)
                    MediaKey -> MediaAnalyzerScreen(state = state, vm = vm)
                    AppsKey -> AppsScreen(state = state, vm = vm)
                    HealthKey -> OptimizerScreen(
                        state = state,
                        vm = vm,
                        onOpenSettings = { showSettings = true }
                    )
                    else -> Unit
                }
            }
        }
    }

    if (state.showWirelessAdbDialog) {
        AlertDialog(
            onDismissRequest = { vm.toggleWirelessAdbDialog(false) },
            title = { Text("Rootless Shizuku & Wireless ADB Setup", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "SweepCore never requires root. To unlock system cache trim, /Android/data corpse cleanup, and OEM/carrier debloating:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "1. Install Shizuku (Play Store / GitHub).\n" +
                            "2. Enable Developer Options → Wireless Debugging on Android 11+.\n" +
                            "3. Start Shizuku via Wireless Debugging pairing (no PC needed), or run via PC:\n" +
                            "   adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh\n" +
                            "4. Tap 'Grant Shizuku' below.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                if (state.shizukuState == ShizukuState.PERMISSION_REQUIRED) {
                    TextButton(onClick = {
                        vm.requestShizukuPermission()
                        vm.toggleWirelessAdbDialog(false)
                    }) {
                        Text("Grant Shizuku")
                    }
                } else {
                    TextButton(onClick = {
                        runCatching {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://shizuku.rikka.app/guide/setup/")
                            )
                            context.startActivity(intent)
                        }
                        vm.toggleWirelessAdbDialog(false)
                    }) {
                        Text("Shizuku Guide")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.toggleWirelessAdbDialog(false) }) {
                    Text("Close")
                }
            }
        )
    }
}
