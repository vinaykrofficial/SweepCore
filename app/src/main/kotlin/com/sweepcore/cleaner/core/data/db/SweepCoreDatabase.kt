package com.sweepcore.cleaner.core.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.sweepcore.cleaner.core.model.DebloatLogItem
import com.sweepcore.cleaner.core.model.ScanHistoryEntry
import com.sweepcore.cleaner.core.model.TrashEntry
import com.sweepcore.cleaner.core.model.WhitelistRule

class SweepCoreDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE whitelist_rules (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pattern TEXT NOT NULL UNIQUE,
                note TEXT NOT NULL,
                created_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE trash_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                original_path TEXT NOT NULL,
                trashed_path TEXT NOT NULL,
                display_name TEXT NOT NULL,
                size_bytes INTEGER NOT NULL,
                category TEXT NOT NULL,
                trashed_at_ms INTEGER NOT NULL,
                expires_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE debloat_log (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                package_name TEXT NOT NULL,
                app_label TEXT NOT NULL,
                action TEXT NOT NULL,
                timestamp_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE scan_history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp_ms INTEGER NOT NULL,
                action_label TEXT NOT NULL,
                items_affected INTEGER NOT NULL,
                bytes_reclaimed INTEGER NOT NULL,
                was_dry_run INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Initial v1 schema
    }

    fun getWhitelistRules(): List<WhitelistRule> {
        val list = mutableListOf<WhitelistRule>()
        readableDatabase.rawQuery(
            "SELECT id, pattern, note, created_at_ms FROM whitelist_rules ORDER BY created_at_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += WhitelistRule(
                    id = c.getLong(0),
                    pattern = c.getString(1),
                    note = c.getString(2),
                    createdAtMs = c.getLong(3)
                )
            }
        }
        return list
    }

    fun addWhitelistRule(pattern: String, note: String): Long {
        val normalized = pattern.trim()
        if (normalized.isEmpty()) return -1L
        val cv = ContentValues().apply {
            put("pattern", normalized)
            put("note", note.trim().ifEmpty { "User exclusion" })
            put("created_at_ms", System.currentTimeMillis())
        }
        return writableDatabase.insertWithOnConflict(
            "whitelist_rules",
            null,
            cv,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteWhitelistRule(id: Long) {
        writableDatabase.delete("whitelist_rules", "id = ?", arrayOf(id.toString()))
    }

    fun isPathWhitelisted(path: String): Boolean {
        val rules = getWhitelistRules()
        return rules.any { rule ->
            path.equals(rule.pattern, ignoreCase = true) ||
                path.startsWith(rule.pattern.trimEnd('/') + "/", ignoreCase = true) ||
                path.contains(rule.pattern, ignoreCase = true)
        }
    }

    fun insertTrashEntry(entry: TrashEntry): Long {
        val cv = ContentValues().apply {
            put("original_path", entry.originalPath)
            put("trashed_path", entry.trashedPath)
            put("display_name", entry.displayName)
            put("size_bytes", entry.sizeBytes)
            put("category", entry.category)
            put("trashed_at_ms", entry.trashedAtMs)
            put("expires_at_ms", entry.expiresAtMs)
        }
        return writableDatabase.insert("trash_entries", null, cv)
    }

    fun getTrashEntries(): List<TrashEntry> {
        val list = mutableListOf<TrashEntry>()
        readableDatabase.rawQuery(
            "SELECT id, original_path, trashed_path, display_name, size_bytes, category, trashed_at_ms, expires_at_ms FROM trash_entries ORDER BY trashed_at_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += TrashEntry(
                    id = c.getLong(0),
                    originalPath = c.getString(1),
                    trashedPath = c.getString(2),
                    displayName = c.getString(3),
                    sizeBytes = c.getLong(4),
                    category = c.getString(5),
                    trashedAtMs = c.getLong(6),
                    expiresAtMs = c.getLong(7)
                )
            }
        }
        return list
    }

    fun deleteTrashEntry(id: Long) {
        writableDatabase.delete("trash_entries", "id = ?", arrayOf(id.toString()))
    }

    fun logDebloatAction(packageName: String, appLabel: String, action: String) {
        val cv = ContentValues().apply {
            put("package_name", packageName)
            put("app_label", appLabel)
            put("action", action)
            put("timestamp_ms", System.currentTimeMillis())
        }
        writableDatabase.insert("debloat_log", null, cv)
    }

    fun getDebloatLogs(): List<DebloatLogItem> {
        val list = mutableListOf<DebloatLogItem>()
        readableDatabase.rawQuery(
            "SELECT id, package_name, app_label, action, timestamp_ms FROM debloat_log ORDER BY timestamp_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += DebloatLogItem(
                    id = c.getLong(0),
                    packageName = c.getString(1),
                    appLabel = c.getString(2),
                    action = c.getString(3),
                    timestampMs = c.getLong(4)
                )
            }
        }
        return list
    }

    fun removeDebloatLogsForPackage(packageName: String) {
        writableDatabase.delete("debloat_log", "package_name = ?", arrayOf(packageName))
    }

    fun recordScanHistory(actionLabel: String, itemsAffected: Int, bytesReclaimed: Long, wasDryRun: Boolean) {
        val cv = ContentValues().apply {
            put("timestamp_ms", System.currentTimeMillis())
            put("action_label", actionLabel)
            put("items_affected", itemsAffected)
            put("bytes_reclaimed", bytesReclaimed)
            put("was_dry_run", if (wasDryRun) 1 else 0)
        }
        writableDatabase.insert("scan_history", null, cv)
    }

    fun getScanHistory(limit: Int = 30): List<ScanHistoryEntry> {
        val list = mutableListOf<ScanHistoryEntry>()
        readableDatabase.rawQuery(
            "SELECT id, timestamp_ms, action_label, items_affected, bytes_reclaimed, was_dry_run FROM scan_history ORDER BY timestamp_ms DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list += ScanHistoryEntry(
                    id = c.getLong(0),
                    timestampMs = c.getLong(1),
                    actionLabel = c.getString(2),
                    itemsAffected = c.getInt(3),
                    bytesReclaimed = c.getLong(4),
                    wasDryRun = c.getInt(5) == 1
                )
            }
        }
        return list
    }

    companion object {
        private const val DB_NAME = "sweepcore.db"
        private const val DB_VERSION = 1
    }
}
