package com.sweepcore.cleaner.core.data.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Optional rootless cache cleaner fallback used ONLY when explicitly started by the user
 * to automate clearing cache on Android App Info screens if Shizuku is not active.
 * Strictly avoids "Clear data" / "Clear storage" buttons.
 */
class CacheCleanerAccessibilityService : AccessibilityService() {

    private var lastActionMs = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isConnected.value = true
    }

    override fun onUnbind(intent: Intent?): Boolean {
        _isConnected.value = false
        cancelBatch()
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val queue = pendingPackages
        if (!isRunning || queue.isEmpty()) return
        val now = System.currentTimeMillis()
        if (now - lastActionMs < 450L) return

        val root = rootInActiveWindow ?: return
        val clearCacheNode = findClickableByText(root, listOf("clear cache"))
        if (clearCacheNode != null) {
            if (clearCacheNode.isEnabled) {
                lastActionMs = now
                clearCacheNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                advanceToNextPackage()
                return
            } else {
                // Cache already 0 B -> move on
                lastActionMs = now
                advanceToNextPackage()
                return
            }
        }

        // Otherwise tap "Storage & cache" / "Storage" to enter the storage sub-screen
        val storageNode = findClickableByText(root, listOf("storage & cache", "storage and cache", "storage"))
        if (storageNode != null) {
            lastActionMs = now
            storageNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        }
    }

    override fun onInterrupt() {
        cancelBatch()
    }

    private fun advanceToNextPackage() {
        if (pendingPackages.isNotEmpty()) {
            pendingPackages.removeAt(0)
        }
        _progress.value = totalBatchCount - pendingPackages.size to totalBatchCount
        val next = pendingPackages.firstOrNull()
        if (next == null) {
            isRunning = false
            performGlobalAction(GLOBAL_ACTION_BACK)
            return
        }
        openAppInfo(this, next)
    }

    private fun findClickableByText(node: AccessibilityNodeInfo, targets: List<String>): AccessibilityNodeInfo? {
        val text = node.text?.toString()?.lowercase()?.trim()
        val desc = node.contentDescription?.toString()?.lowercase()?.trim()
        val matched = targets.any { t -> text == t || desc == t }
        if (matched) {
            var clickable: AccessibilityNodeInfo? = node
            while (clickable != null && !clickable.isClickable) {
                clickable = clickable.parent
            }
            if (clickable != null) return clickable
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findClickableByText(child, targets)
            if (found != null) return found
        }
        return null
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _progress = MutableStateFlow(0 to 0)
        val progress: StateFlow<Pair<Int, Int>> = _progress.asStateFlow()

        @Volatile
        private var isRunning = false
        private val pendingPackages = mutableListOf<String>()
        private var totalBatchCount = 0

        fun startBatch(context: Context, packages: List<String>): Boolean {
            if (!_isConnected.value || packages.isEmpty()) return false
            pendingPackages.clear()
            pendingPackages.addAll(packages.distinct())
            totalBatchCount = pendingPackages.size
            _progress.value = 0 to totalBatchCount
            isRunning = true
            openAppInfo(context, pendingPackages.first())
            return true
        }

        fun cancelBatch() {
            isRunning = false
            pendingPackages.clear()
            _progress.value = 0 to 0
        }

        private fun openAppInfo(context: Context, packageName: String) {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(intent)
        }
    }
}
