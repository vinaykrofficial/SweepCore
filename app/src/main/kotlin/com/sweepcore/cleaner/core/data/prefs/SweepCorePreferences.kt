package com.sweepcore.cleaner.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sweepcore.cleaner.core.model.CleanScheduleConfig
import com.sweepcore.cleaner.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sweepDataStore: DataStore<Preferences> by preferencesDataStore(name = "sweepcore_prefs")

class SweepCorePreferences(private val context: Context) {

    private object Keys {
        val DRY_RUN_MODE = booleanPreferencesKey("dry_run_mode")
        val TRASH_RETENTION_DAYS = intPreferencesKey("trash_retention_days")
        val SCREENSHOT_AGE_DAYS = intPreferencesKey("screenshot_age_days")
        val DOWNLOAD_AGE_DAYS = intPreferencesKey("download_age_days")
        val JPEG_QUALITY = intPreferencesKey("jpeg_quality")
        val STRIP_EXIF_DEFAULT = booleanPreferencesKey("strip_exif_default")
        val AUTO_CLEAN_ENABLED = booleanPreferencesKey("auto_clean_enabled")
        val AUTO_CLEAN_INTERVAL_DAYS = intPreferencesKey("auto_clean_interval_days")
        val AUTO_CLEAN_APKS = booleanPreferencesKey("auto_clean_apks")
        val AUTO_CLEAN_EMPTY_TEMP = booleanPreferencesKey("auto_clean_empty_temp")
        val AUTO_PURGE_TRASH = booleanPreferencesKey("auto_purge_trash")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val DYNAMIC_PALETTE_KEY = stringPreferencesKey("dynamic_palette_key")
        val INCLUDE_PRERELEASES = booleanPreferencesKey("include_prereleases")
        val MOVE_TO_TRASH_DEFAULT = booleanPreferencesKey("move_to_trash_default")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    }

    val configFlow: Flow<CleanScheduleConfig> = context.sweepDataStore.data.map(::readConfig)

    suspend fun getConfig(): CleanScheduleConfig = configFlow.first()

    suspend fun updateConfig(transform: (CleanScheduleConfig) -> CleanScheduleConfig) {
        context.sweepDataStore.edit { prefs ->
            val updated = transform(readConfig(prefs))
            prefs[Keys.DRY_RUN_MODE] = updated.dryRunMode
            prefs[Keys.TRASH_RETENTION_DAYS] = updated.trashRetentionDays
            prefs[Keys.SCREENSHOT_AGE_DAYS] = updated.screenshotAgeDays
            prefs[Keys.DOWNLOAD_AGE_DAYS] = updated.downloadAgeDays
            prefs[Keys.JPEG_QUALITY] = updated.jpegQuality
            prefs[Keys.STRIP_EXIF_DEFAULT] = updated.stripExifByDefault
            prefs[Keys.AUTO_CLEAN_ENABLED] = updated.autoCleanEnabled
            prefs[Keys.AUTO_CLEAN_INTERVAL_DAYS] = updated.autoCleanIntervalDays
            prefs[Keys.AUTO_CLEAN_APKS] = updated.autoCleanApks
            prefs[Keys.AUTO_CLEAN_EMPTY_TEMP] = updated.autoCleanEmptyTemp
            prefs[Keys.AUTO_PURGE_TRASH] = updated.autoPurgeExpiredTrash
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.DYNAMIC_COLOR] = updated.dynamicColor
            prefs[Keys.DYNAMIC_PALETTE_KEY] = updated.dynamicPaletteKey
            prefs[Keys.INCLUDE_PRERELEASES] = updated.includePreReleases
            prefs[Keys.MOVE_TO_TRASH_DEFAULT] = updated.moveToTrashByDefault
            prefs[Keys.AUTO_CHECK_UPDATES] = updated.autoCheckUpdatesOnLaunch
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = updated.hasCompletedOnboarding
        }
    }

    private fun readConfig(prefs: Preferences): CleanScheduleConfig {
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM)
        return CleanScheduleConfig(
            dryRunMode = prefs[Keys.DRY_RUN_MODE] ?: false,
            trashRetentionDays = prefs[Keys.TRASH_RETENTION_DAYS] ?: 7,
            screenshotAgeDays = prefs[Keys.SCREENSHOT_AGE_DAYS] ?: 30,
            downloadAgeDays = prefs[Keys.DOWNLOAD_AGE_DAYS] ?: 60,
            jpegQuality = prefs[Keys.JPEG_QUALITY] ?: 82,
            stripExifByDefault = prefs[Keys.STRIP_EXIF_DEFAULT] ?: true,
            autoCleanEnabled = prefs[Keys.AUTO_CLEAN_ENABLED] ?: false,
            autoCleanIntervalDays = prefs[Keys.AUTO_CLEAN_INTERVAL_DAYS] ?: 7,
            autoCleanApks = prefs[Keys.AUTO_CLEAN_APKS] ?: true,
            autoCleanEmptyTemp = prefs[Keys.AUTO_CLEAN_EMPTY_TEMP] ?: true,
            autoPurgeExpiredTrash = prefs[Keys.AUTO_PURGE_TRASH] ?: true,
            themeMode = themeMode,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            dynamicPaletteKey = prefs[Keys.DYNAMIC_PALETTE_KEY] ?: "wallpaper_auto",
            includePreReleases = prefs[Keys.INCLUDE_PRERELEASES] ?: true,
            moveToTrashByDefault = prefs[Keys.MOVE_TO_TRASH_DEFAULT] ?: true,
            autoCheckUpdatesOnLaunch = prefs[Keys.AUTO_CHECK_UPDATES] ?: false,
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false
        )
    }
}
