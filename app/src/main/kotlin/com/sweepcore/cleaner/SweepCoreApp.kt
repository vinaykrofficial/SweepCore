package com.sweepcore.cleaner

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.sweepcore.cleaner.core.data.apps.AppManagerRepository
import com.sweepcore.cleaner.core.data.db.SweepCoreDatabase
import com.sweepcore.cleaner.core.data.diagnostics.DiagnosticsRepository
import com.sweepcore.cleaner.core.data.health.DeviceHealthRepository
import com.sweepcore.cleaner.core.data.media.MediaOptimizerRepository
import com.sweepcore.cleaner.core.data.prefs.SweepCorePreferences
import com.sweepcore.cleaner.core.data.security.SecurityGuardRepository
import com.sweepcore.cleaner.core.data.shizuku.ShizukuBridge
import com.sweepcore.cleaner.core.data.storage.StorageScannerRepository
import com.sweepcore.cleaner.core.data.update.AppUpdateInstallerRepository
import com.sweepcore.cleaner.core.model.CleanScheduleConfig
import com.sweepcore.cleaner.core.worker.ScheduledCleanWorker
import java.util.concurrent.TimeUnit

class AppContainer(app: Application) {
    val db: SweepCoreDatabase by lazy { SweepCoreDatabase(app) }
    val preferences: SweepCorePreferences by lazy { SweepCorePreferences(app) }
    val shizukuBridge: ShizukuBridge by lazy { ShizukuBridge(app) }
    val storageScanner: StorageScannerRepository by lazy {
        StorageScannerRepository(app, db, shizukuBridge)
    }
    val mediaOptimizer: MediaOptimizerRepository by lazy {
        MediaOptimizerRepository(app, db)
    }
    val appManager: AppManagerRepository by lazy {
        AppManagerRepository(app, db, shizukuBridge)
    }
    val deviceHealth: DeviceHealthRepository by lazy {
        DeviceHealthRepository(app)
    }
    val appUpdater: AppUpdateInstallerRepository by lazy {
        AppUpdateInstallerRepository(app, shizukuBridge)
    }
    val securityGuard: SecurityGuardRepository by lazy {
        SecurityGuardRepository(app, shizukuBridge)
    }
    val diagnostics: DiagnosticsRepository by lazy {
        DiagnosticsRepository(app)
    }
}

class SweepCoreApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    fun syncScheduledWork(config: CleanScheduleConfig) {
        val wm = WorkManager.getInstance(this)
        if (!config.autoCleanEnabled) {
            wm.cancelUniqueWork(ScheduledCleanWorker.WORK_NAME)
            return
        }
        val days = config.autoCleanIntervalDays.coerceIn(1, 30).toLong()
        val req = PeriodicWorkRequestBuilder<ScheduledCleanWorker>(days, TimeUnit.DAYS)
            .build()
        wm.enqueueUniquePeriodicWork(
            ScheduledCleanWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            req
        )
    }
}
