package com.sweepcore.cleaner

import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.data.media.FilePreviewHelper
import com.sweepcore.cleaner.core.data.update.AppUpdateInstallerRepository
import com.sweepcore.cleaner.core.model.DebloatRisk
import com.sweepcore.cleaner.core.model.ThemeMode
import com.sweepcore.cleaner.core.model.UadEntry
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SweepCoreUnitTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun formatBytes_scalesUnitsCorrectly() {
        assertEquals("0 B", Formatters.formatBytes(0L))
        assertEquals("512 B", Formatters.formatBytes(512L))
        assertEquals("2 KB", Formatters.formatBytes(2048L))
        assertEquals("1.50 MB", Formatters.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("2.00 GB", Formatters.formatBytes(2L * 1024L * 1024L * 1024L))
    }

    @Test
    fun uadJson_parsesVendorSafetySchema() {
        val sample = """
            {
              "com.example.bloat": {
                "list": "Oem",
                "description": "Preinstalled vendor bloatware.",
                "dependencies": ["com.example.helper"],
                "neededBy": [],
                "labels": ["Bloat"],
                "removal": "Recommended"
              }
            }
        """.trimIndent()
        val decoded = json.decodeFromString<Map<String, UadEntry>>(sample)
        val entry = decoded["com.example.bloat"]!!
        assertEquals("Oem", entry.list)
        assertEquals("Recommended", entry.removal)
        assertTrue(entry.dependencies.contains("com.example.helper"))
    }

    @Test
    fun debloatRisk_ordersSafestFirst() {
        val ordered = listOf(
            DebloatRisk.UNSAFE,
            DebloatRisk.RECOMMENDED,
            DebloatRisk.EXPERT,
            DebloatRisk.ADVANCED
        ).sortedBy { it.ordinal }
        assertEquals(
            listOf(DebloatRisk.RECOMMENDED, DebloatRisk.ADVANCED, DebloatRisk.EXPERT, DebloatRisk.UNSAFE),
            ordered
        )
    }

    @Test
    fun updateVersionComparator_handlesDevAndStableTags() {
        assertTrue(AppUpdateInstallerRepository.isRemoteTagNewer("v1.0.0-dev.2", "1.0.0-dev.1"))
        assertTrue(AppUpdateInstallerRepository.isRemoteTagNewer("v1.0.0", "1.0.0-dev.2"))
        assertTrue(AppUpdateInstallerRepository.isRemoteTagNewer("v1.1.0", "1.0.0"))
        assertFalse(AppUpdateInstallerRepository.isRemoteTagNewer("v1.0.0-dev.1", "1.0.0-dev.2"))
        assertFalse(AppUpdateInstallerRepository.isRemoteTagNewer("v1.0.0-dev.2", "1.0.0-dev.2"))
    }

    @Test
    fun themeMode_exposesAllOptions() {
        assertEquals(listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK), ThemeMode.entries)
    }

    @Test
    fun filePreviewHelper_classifiesImagesVideosAndMimeTypes() {
        assertTrue(FilePreviewHelper.isImageFile("/sdcard/DCIM/photo.JPG"))
        assertTrue(FilePreviewHelper.isImageFile("/sdcard/Pictures/shot.webp"))
        assertTrue(FilePreviewHelper.isVideoFile("/sdcard/Movies/clip.mp4"))
        assertTrue(FilePreviewHelper.isVideoFile("/sdcard/Movies/clip.mkv"))
        assertFalse(FilePreviewHelper.isImageFile("/sdcard/Movies/clip.mp4"))
        assertEquals("application/vnd.android.package-archive", FilePreviewHelper.resolveMimeType(File("app.apk")))
        assertEquals("text/plain", FilePreviewHelper.resolveMimeType(File("crash.log")))
    }
}
