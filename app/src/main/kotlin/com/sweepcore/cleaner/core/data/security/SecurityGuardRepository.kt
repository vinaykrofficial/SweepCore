package com.sweepcore.cleaner.core.data.security

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.sweepcore.cleaner.core.data.shizuku.ShellResult
import com.sweepcore.cleaner.core.data.shizuku.ShizukuBridge
import com.sweepcore.cleaner.core.model.AutoLaunchApp
import com.sweepcore.cleaner.core.model.DeviceHealthScore
import com.sweepcore.cleaner.core.model.InstalledPaymentApp
import com.sweepcore.cleaner.core.model.PaymentEnvironmentReport
import com.sweepcore.cleaner.core.model.SecurityRiskLevel
import com.sweepcore.cleaner.core.model.SecurityScanItem
import com.sweepcore.cleaner.core.model.StorageHealthSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SecurityGuardRepository(
    private val context: Context,
    private val shizuku: ShizukuBridge
) {
    suspend fun runSecurityScan(): List<SecurityScanItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val pkgs = getInstalledPackagesWithPermissions(pm)

        pkgs.mapNotNull { info ->
            val appInfo = info.applicationInfo ?: return@mapNotNull null
            if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) return@mapNotNull null
            if (info.packageName == context.packageName) return@mapNotNull null

            val installerRaw = getInstallerPackage(pm, info.packageName)
            val installerLabel = friendlyInstaller(installerRaw)
            val isTrustedStore = installerRaw in TRUSTED_STORES
            val isSideloaded = !isTrustedStore

            val granted = extractGrantedPermissions(info)
            val reasons = mutableListOf<String>()
            var weight = 0

            if (isSideloaded) {
                reasons += "Installed outside trusted app stores ($installerLabel)"
                weight += 1
            }
            if ((appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                reasons += "Debuggable build enabled on user app"
                weight += 2
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                (appInfo.flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC) != 0 &&
                isSideloaded
            ) {
                reasons += "Permits unencrypted HTTP traffic"
                weight += 1
            }
            if (appInfo.targetSdkVersion < Build.VERSION_CODES.Q) {
                reasons += "Outdated target SDK (${appInfo.targetSdkVersion})"
                weight += 1
            }

            if (Manifest.permission.READ_SMS in granted && Manifest.permission.INTERNET in granted) {
                reasons += "High-risk combo: SMS access + Internet"
                weight += 3
            }
            if (Manifest.permission.READ_CALL_LOG in granted && Manifest.permission.INTERNET in granted) {
                reasons += "High-risk combo: Call log + Internet"
                weight += 3
            }
            if (Manifest.permission.SYSTEM_ALERT_WINDOW in granted &&
                Manifest.permission.REQUEST_INSTALL_PACKAGES in granted
            ) {
                reasons += "Screen overlay + package installer permission"
                weight += 2
            }
            if (Manifest.permission.REQUEST_INSTALL_PACKAGES in granted &&
                Manifest.permission.RECEIVE_BOOT_COMPLETED in granted
            ) {
                reasons += "Can auto-start on boot and prompt app installs"
                weight += 2
            }
            if (Manifest.permission.ACCESS_BACKGROUND_LOCATION in granted &&
                Manifest.permission.RECORD_AUDIO in granted
            ) {
                reasons += "Background location + Microphone access"
                weight += 2
            }

            val risk = when {
                weight >= 4 -> SecurityRiskLevel.HIGH
                weight >= 2 -> SecurityRiskLevel.MEDIUM
                weight == 1 -> SecurityRiskLevel.LOW
                else -> SecurityRiskLevel.SAFE
            }

            SecurityScanItem(
                packageName = info.packageName,
                appLabel = appInfo.loadLabel(pm).toString(),
                versionName = info.versionName ?: "?",
                installSource = installerLabel,
                riskLevel = risk,
                reasons = if (reasons.isEmpty()) listOf("Signed store install, no risky permission combos") else reasons,
                targetSdk = appInfo.targetSdkVersion,
                isSideloaded = isSideloaded
            )
        }.sortedWith(compareBy<SecurityScanItem> { it.riskLevel.ordinal }.thenBy { it.appLabel.lowercase() })
    }

    suspend fun checkPaymentEnvironment(): PaymentEnvironmentReport = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val pkgs = getInstalledPackagesWithPermissions(pm)

        val overlayApps = mutableListOf<String>()
        val paymentApps = mutableListOf<InstalledPaymentApp>()

        for (info in pkgs) {
            val appInfo = info.applicationInfo ?: continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val label = appInfo.loadLabel(pm).toString()

            if (!isSystem && info.packageName != context.packageName) {
                val granted = extractGrantedPermissions(info)
                if (Manifest.permission.SYSTEM_ALERT_WINDOW in granted) {
                    overlayApps += label
                }
            }

            if (isKnownOrLikelyPaymentApp(info.packageName, label, isSystem)) {
                val installerRaw = getInstallerPackage(pm, info.packageName)
                paymentApps += InstalledPaymentApp(
                    packageName = info.packageName,
                    label = label,
                    installer = friendlyInstaller(installerRaw),
                    isTrustedStore = installerRaw in TRUSTED_STORES
                )
            }
        }

        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledAccessibility = runCatching {
            am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .mapNotNull { svc ->
                    val pkg = svc.resolveInfo?.serviceInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName || pkg.startsWith("com.android.") || pkg.startsWith("com.google.android.")) {
                        null
                    } else {
                        svc.resolveInfo?.loadLabel(pm)?.toString() ?: pkg
                    }
                }
        }.getOrDefault(emptyList())

        val adbEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)
        val devEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        }.getOrDefault(false)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val vpnActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val wifiSummary = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                if (vpnActive) "Wi-Fi + Active VPN" else "Wi-Fi Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                if (vpnActive) "Cellular + Active VPN" else "Mobile Data"
            else -> "Connected"
        }

        val isSafe = overlayApps.isEmpty() && enabledAccessibility.isEmpty() && !adbEnabled

        PaymentEnvironmentReport(
            isSafe = isSafe,
            overlayApps = overlayApps.distinct().sorted(),
            accessibilityServices = enabledAccessibility.distinct().sorted(),
            adbEnabled = adbEnabled,
            devOptionsEnabled = devEnabled,
            vpnActive = vpnActive,
            wifiSummary = wifiSummary,
            paymentApps = paymentApps.sortedBy { it.label.lowercase() }
        )
    }

    suspend fun scanAutoLaunchApps(): List<AutoLaunchApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val bootActions = listOf(
            Intent(Intent.ACTION_BOOT_COMPLETED),
            Intent("android.intent.action.QUICKBOOT_POWERON")
        )
        val receiverCounts = mutableMapOf<String, Int>()
        val labelMap = mutableMapOf<String, String>()

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

        for (intent in bootActions) {
            val resolved = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryBroadcastReceivers(intent, PackageManager.ResolveInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryBroadcastReceivers(intent, 0)
                }
            }.getOrDefault(emptyList())

            for (ri in resolved) {
                val ai = ri.activityInfo?.applicationInfo ?: continue
                if ((ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0) continue
                if (ai.packageName == context.packageName) continue
                receiverCounts[ai.packageName] = (receiverCounts[ai.packageName] ?: 0) + 1
                labelMap.putIfAbsent(ai.packageName, ai.loadLabel(pm).toString())
            }
        }

        // Also include user apps with RECEIVE_BOOT_COMPLETED permission even if exported receiver is dynamic
        val pkgs = getInstalledPackagesWithPermissions(pm)
        for (info in pkgs) {
            val ai = info.applicationInfo ?: continue
            if ((ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0) continue
            if (info.packageName == context.packageName) continue
            if (Manifest.permission.RECEIVE_BOOT_COMPLETED in (info.requestedPermissions ?: emptyArray())) {
                receiverCounts.putIfAbsent(info.packageName, 1)
                labelMap.putIfAbsent(info.packageName, ai.loadLabel(pm).toString())
            }
        }

        receiverCounts.map { (pkg, count) ->
            val restricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { am.isBackgroundRestricted }.let {
                    // Check per-package standby/background restriction via Shizuku if available, else fallback false
                    false
                }
            } else false
            AutoLaunchApp(
                packageName = pkg,
                label = labelMap[pkg] ?: pkg,
                receiverCount = count,
                isBackgroundRestricted = isPackageBackgroundRestricted(pkg, restricted)
            )
        }.sortedWith(compareBy<AutoLaunchApp> { it.isBackgroundRestricted }.thenByDescending { it.receiverCount }.thenBy { it.label.lowercase() })
    }

    private suspend fun isPackageBackgroundRestricted(packageName: String, fallback: Boolean): Boolean {
        if (shizuku.state.value != com.sweepcore.cleaner.core.model.ShizukuState.READY) return fallback
        val safePkg = packageName.replace(Regex("[^a-zA-Z0-9._]"), "")
        val res = shizuku.execShell("appops get $safePkg RUN_ANY_IN_BACKGROUND")
        return res.output.contains("ignore", ignoreCase = true) ||
            res.output.contains("deny", ignoreCase = true)
    }

    suspend fun setAutoLaunchRestricted(packageName: String, restrict: Boolean): ShellResult {
        val safePkg = packageName.replace(Regex("[^a-zA-Z0-9._]"), "")
        val mode = if (restrict) "ignore" else "allow"
        val bucket = if (restrict) "restricted" else "active"
        return shizuku.execShell(
            "appops set $safePkg RUN_ANY_IN_BACKGROUND $mode && " +
                "appops set $safePkg RUN_IN_BACKGROUND $mode && " +
                "am set-standby-bucket $safePkg $bucket"
        )
    }

    fun launchApp(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }

    fun computeHealthScore(
        storageHealth: StorageHealthSnapshot?,
        junkCount: Int,
        securityItems: List<SecurityScanItem>,
        paymentReport: PaymentEnvironmentReport?,
        autoLaunchApps: List<AutoLaunchApp>
    ): DeviceHealthScore = Companion.computeHealthScore(
        storageHealth = storageHealth,
        junkCount = junkCount,
        securityItems = securityItems,
        paymentReport = paymentReport,
        autoLaunchApps = autoLaunchApps
    )

    private fun getInstalledPackagesWithPermissions(pm: PackageManager): List<PackageInfo> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
            }
        }.getOrDefault(emptyList())
    }

    private fun extractGrantedPermissions(info: PackageInfo): Set<String> {
        val perms = info.requestedPermissions ?: return emptySet()
        val flags = info.requestedPermissionsFlags ?: return emptySet()
        val granted = mutableSetOf<String>()
        for (i in perms.indices) {
            val f = flags.getOrNull(i) ?: 0
            if ((f and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0) {
                granted += perms[i]
            }
        }
        return granted
    }

    private fun getInstallerPackage(pm: PackageManager, packageName: String): String? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()
    }

    private fun friendlyInstaller(pkg: String?): String = when (pkg) {
        "com.android.vending" -> "Google Play"
        "org.fdroid.fdroid" -> "F-Droid"
        "com.sec.android.app.samsungapps" -> "Galaxy Store"
        "com.amazon.venezia" -> "Amazon Appstore"
        "com.heytap.market", "com.oppo.market" -> "App Market"
        null, "" -> "Sideloaded / Unknown"
        else -> pkg
    }

    private fun isKnownOrLikelyPaymentApp(pkg: String, label: String, isSystem: Boolean): Boolean {
        if (pkg in KNOWN_PAYMENT_PACKAGES) return true
        if (isSystem) return false
        val l = label.lowercase()
        val p = pkg.lowercase()
        return l.contains("pay") || l.contains("bank") || l.contains("upi") ||
            p.contains("upi") || p.contains("bank") || p.contains("wallet")
    }

    companion object {
        fun computeHealthScore(
            storageHealth: StorageHealthSnapshot?,
            junkCount: Int,
            securityItems: List<SecurityScanItem>,
            paymentReport: PaymentEnvironmentReport?,
            autoLaunchApps: List<AutoLaunchApp>
        ): DeviceHealthScore {
            val usedFrac = storageHealth?.usedFraction ?: 0.5f
            val storagePenalty = when {
                usedFrac > 0.92f -> 20
                usedFrac > 0.85f -> 12
                usedFrac > 0.75f -> 5
                else -> 0
            } + (junkCount.coerceAtMost(20) / 2)
            val storageScore = (100 - storagePenalty).coerceIn(35, 100)

            val highRisks = securityItems.count { it.riskLevel == SecurityRiskLevel.HIGH }
            val medRisks = securityItems.count { it.riskLevel == SecurityRiskLevel.MEDIUM }
            val securityScore = (100 - highRisks * 18 - medRisks * 7).coerceIn(25, 100)

            val unrestrictedStartup = autoLaunchApps.count { !it.isBackgroundRestricted }
            val startupScore = (100 - (unrestrictedStartup * 2).coerceAtMost(35)).coerceIn(50, 100)

            val paymentPenalty = if (paymentReport == null) 0 else {
                (paymentReport.overlayApps.size * 6) +
                    (paymentReport.accessibilityServices.size * 8) +
                    (if (paymentReport.adbEnabled) 10 else 0)
            }
            val paymentScore = (100 - paymentPenalty).coerceIn(40, 100)

            val total = ((storageScore * 0.30f) + (securityScore * 0.30f) + (startupScore * 0.20f) + (paymentScore * 0.20f))
                .toInt()
                .coerceIn(0, 100)

            val grade = when {
                total >= 88 -> "Optimal"
                total >= 70 -> "Good"
                else -> "Needs Attention"
            }

            val summary = buildString {
                if (junkCount > 0) append("$junkCount junk item(s) • ")
                if (highRisks + medRisks > 0) append("${highRisks + medRisks} app risk(s) • ")
                if (unrestrictedStartup > 0) append("$unrestrictedStartup auto-launch app(s)")
                if (isEmpty()) append("Storage, security, and startup look clean")
            }.trimEnd(' ', '•')

            return DeviceHealthScore(
                totalScore = total,
                gradeLabel = grade,
                storageScore = storageScore,
                securityScore = securityScore,
                startupScore = startupScore,
                paymentScore = paymentScore,
                summary = summary
            )
        }

        private val TRUSTED_STORES = setOf(
            "com.android.vending",
            "org.fdroid.fdroid",
            "com.sec.android.app.samsungapps",
            "com.amazon.venezia",
            "com.heytap.market",
            "com.oppo.market"
        )

        private val KNOWN_PAYMENT_PACKAGES = setOf(
            "com.google.android.apps.nbu.paisa.user",
            "com.phonepe.app",
            "net.one97.paytm",
            "in.org.npci.upiapp",
            "com.paypal.android.p2pmobile",
            "com.dreamplug.androidapp",
            "com.csam.icici.bank.imobile",
            "com.sbi.lotusintouch",
            "com.snapwork.hdfc",
            "com.axis.mobile",
            "com.google.android.apps.walletnfcrel"
        )
    }
}
