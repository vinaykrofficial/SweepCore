package com.sweepcore.cleaner.core.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sweepcore.cleaner.SweepCoreApp
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.model.JunkCategory

class ScheduledCleanWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? SweepCoreApp)?.container ?: return Result.success()
        val config = container.preferences.getConfig()

        var purgedTrash = 0
        if (config.autoPurgeExpiredTrash) {
            purgedTrash = container.storageScanner.purgeExpiredTrash()
        }

        val allowedCategories = buildSet {
            if (config.autoCleanApks) add(JunkCategory.OBSOLETE_APKS)
            if (config.autoCleanEmptyTemp) add(JunkCategory.EMPTY_AND_TEMP)
        }

        var cleanedItems = 0
        var reclaimedBytes = 0L
        if (allowedCategories.isNotEmpty()) {
            val scanned = container.storageScanner.scanAllJunk(config)
                .filter { it.category in allowedCategories && it.selected }
            if (scanned.isNotEmpty()) {
                val res = container.storageScanner.cleanItems(
                    items = scanned,
                    dryRun = config.dryRunMode,
                    moveToTrash = true,
                    retentionDays = config.trashRetentionDays
                )
                cleanedItems = res.itemsAffected
                reclaimedBytes = res.bytesReclaimed
            }
        }

        if (cleanedItems > 0 || purgedTrash > 0) {
            postSummaryNotification(cleanedItems, reclaimedBytes, purgedTrash, config.dryRunMode)
        }
        return Result.success()
    }

    private fun postSummaryNotification(
        cleanedItems: Int,
        reclaimedBytes: Long,
        purgedTrash: Int,
        wasDryRun: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Scheduled Maintenance",
            NotificationManager.IMPORTANCE_LOW
        )
        nm.createNotificationChannel(channel)

        val title = if (wasDryRun) "SweepCore Dry-Run Check" else "SweepCore Auto-Clean Complete"
        val body = buildString {
            append("$cleanedItems safe item(s) (${Formatters.formatBytes(reclaimedBytes)})")
            if (purgedTrash > 0) append(" • $purgedTrash expired trash purged")
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_delete)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()

        nm.notify(1042, notification)
    }

    companion object {
        const val WORK_NAME = "sweepcore_scheduled_clean"
        private const val CHANNEL_ID = "sweepcore_maintenance"
    }
}
