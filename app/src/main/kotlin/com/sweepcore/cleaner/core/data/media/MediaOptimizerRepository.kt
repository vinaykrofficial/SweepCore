package com.sweepcore.cleaner.core.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.sweepcore.cleaner.core.data.db.SweepCoreDatabase
import com.sweepcore.cleaner.core.model.CompressionPreview
import com.sweepcore.cleaner.core.model.DuplicateGroup
import com.sweepcore.cleaner.core.model.MediaCandidate
import com.sweepcore.cleaner.core.model.MediaGroupType
import com.sweepcore.cleaner.core.model.StorageNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.abs

data class MediaScanResult(
    val groups: List<DuplicateGroup>,
    val allPhotos: List<MediaCandidate>
)

class MediaOptimizerRepository(
    private val context: Context,
    private val db: SweepCoreDatabase
) {

    suspend fun scanMediaIssues(): MediaScanResult = withContext(Dispatchers.IO) {
        val images = queryMedia(isVideo = false)
        val videos = queryMedia(isVideo = true)
        val all = images + videos

        val groups = mutableListOf<DuplicateGroup>()

        // 1. Exact duplicates via size bucket + SHA-256
        val sizeBuckets = all.filter { it.sizeBytes > 1024L }.groupBy { it.sizeBytes }.filterValues { it.size > 1 }
        val shaBuckets = mutableMapOf<String, MutableList<MediaCandidate>>()
        for ((_, bucket) in sizeBuckets) {
            for (item in bucket) {
                if (db.isPathWhitelisted(item.path)) continue
                val hash = computeSha256(File(item.path)) ?: continue
                shaBuckets.getOrPut(hash) { mutableListOf() }.add(item)
            }
        }
        shaBuckets.filterValues { it.size > 1 }.forEach { (hash, items) ->
            val sorted = items.sortedBy { it.dateTakenMs }
            val marked = sorted.mapIndexed { index, candidate ->
                candidate.copy(selectedForRemoval = index > 0)
            }
            val reclaimable = marked.filter { it.selectedForRemoval }.sumOf { it.sizeBytes }
            groups += DuplicateGroup(
                groupId = "dup_${hash.take(10)}",
                type = MediaGroupType.EXACT_DUPLICATE,
                title = "${sorted.first().name} (${sorted.size} copies)",
                items = marked,
                reclaimableBytes = reclaimable
            )
        }

        // 2. Perceptual dHash (similar/burst) + Blur (Laplacian variance) + Darkness (mean luma)
        data class ImageAnalysis(
            val candidate: MediaCandidate,
            val dHash: Long,
            val sharpness: Float,
            val luminance: Float
        )

        val analyzed = mutableListOf<ImageAnalysis>()
        for (img in images.take(350)) {
            if (db.isPathWhitelisted(img.path)) continue
            val metrics = analyzeImage(img) ?: continue
            analyzed.add(ImageAnalysis(img, metrics.dHash, metrics.sharpness, metrics.luminance))
        }

        // Group similar / burst shots (Hamming distance <= 7)
        val visited = BooleanArray(analyzed.size)
        for (i in analyzed.indices) {
            if (visited[i]) continue
            val cluster = mutableListOf(analyzed[i])
            visited[i] = true
            for (j in (i + 1) until analyzed.size) {
                if (visited[j]) continue
                val dist = java.lang.Long.bitCount(analyzed[i].dHash xor analyzed[j].dHash)
                if (dist <= 7) {
                    cluster += analyzed[j]
                    visited[j] = true
                }
            }
            if (cluster.size > 1) {
                // Keep sharpest shot, mark others as selectable
                val sorted = cluster.sortedByDescending { it.sharpness }
                val marked = sorted.mapIndexed { idx, entry ->
                    entry.candidate.copy(
                        qualityScore = entry.sharpness,
                        selectedForRemoval = idx > 0
                    )
                }
                groups += DuplicateGroup(
                    groupId = "sim_${sorted.first().candidate.id}",
                    type = MediaGroupType.SIMILAR_BURST,
                    title = "Burst / Similar Group (${marked.size} photos)",
                    items = marked,
                    reclaimableBytes = marked.drop(1).sumOf { it.sizeBytes }
                )
            }
        }

        // Blurry shots
        val blurry = analyzed.filter { it.sharpness < 38f }.map {
            it.candidate.copy(qualityScore = it.sharpness, selectedForRemoval = true)
        }
        if (blurry.isNotEmpty()) {
            groups += DuplicateGroup(
                groupId = "blur_all",
                type = MediaGroupType.BLURRY_PHOTO,
                title = "Low-Sharpness / Blurry Shots (${blurry.size})",
                items = blurry,
                reclaimableBytes = blurry.sumOf { it.sizeBytes }
            )
        }

        // Dark / underexposed shots
        val dark = analyzed.filter { it.luminance < 32f }.map {
            it.candidate.copy(qualityScore = it.luminance, selectedForRemoval = true)
        }
        if (dark.isNotEmpty()) {
            groups += DuplicateGroup(
                groupId = "dark_all",
                type = MediaGroupType.DARK_PHOTO,
                title = "Dark / Underexposed Shots (${dark.size})",
                items = dark,
                reclaimableBytes = dark.sumOf { it.sizeBytes }
            )
        }

        MediaScanResult(groups = groups, allPhotos = images.take(80))
    }

    suspend fun buildCompressionPreview(path: String, jpegQuality: Int): CompressionPreview? =
        withContext(Dispatchers.IO) {
            val file = File(path)
            if (!file.exists()) return@withContext null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            val width = opts.outWidth
            val height = opts.outHeight

            val hasGps = runCatching {
                val exif = ExifInterface(path)
                exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE) != null
            }.getOrDefault(false)

            val estimatedBytes = if (width > 0 && height > 0) {
                val bmp = decodeSampledBitmap(path, 1920, 1920)
                if (bmp != null) {
                    val baos = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(30, 95), baos)
                    bmp.recycle()
                    baos.size().toLong()
                } else file.length()
            } else file.length()

            CompressionPreview(
                sourcePath = path,
                fileName = file.name,
                originalBytes = file.length(),
                estimatedBytes = estimatedBytes,
                width = width,
                height = height,
                hasGpsExif = hasGps,
                isVideo = false
            )
        }

    suspend fun compressPhoto(
        path: String,
        jpegQuality: Int,
        stripExif: Boolean,
        overwriteOriginal: Boolean
    ): Result<Pair<String, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val source = File(path)
            require(source.exists()) { "Source file missing" }
            val originalSize = source.length()
            val oldOrientation = runCatching {
                ExifInterface(path).getAttribute(ExifInterface.TAG_ORIENTATION)
            }.getOrNull()

            val bmp = decodeSampledBitmap(path, 2560, 2560)
                ?: error("Unable to decode image")

            val outFile = if (overwriteOriginal) {
                File(source.parentFile, "${source.nameWithoutExtension}_tmp_opt.jpg")
            } else {
                File(source.parentFile, "${source.nameWithoutExtension}_compressed.jpg")
            }

            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(30, 95), fos)
            }
            bmp.recycle()

            if (stripExif) {
                val newExif = ExifInterface(outFile.absolutePath)
                for (tag in SENSITIVE_EXIF_TAGS) {
                    newExif.setAttribute(tag, null)
                }
                if (oldOrientation != null) {
                    newExif.setAttribute(ExifInterface.TAG_ORIENTATION, oldOrientation)
                }
                newExif.saveAttributes()
            }

            val finalFile = if (overwriteOriginal) {
                val target = File(source.parentFile, "${source.nameWithoutExtension}.jpg")
                if (source.exists()) source.delete()
                outFile.renameTo(target)
                target
            } else {
                outFile
            }

            val saved = (originalSize - finalFile.length()).coerceAtLeast(0L)
            finalFile.absolutePath to saved
        }
    }

    suspend fun buildStorageTree(rootPath: String? = null): StorageNode = withContext(Dispatchers.IO) {
        val root = rootPath?.let { File(it) } ?: Environment.getExternalStorageDirectory()
        if (root == null || !root.exists()) {
            return@withContext StorageNode("Internal Storage", "/sdcard", 0L, true)
        }
        buildNode(root, depth = 0, maxDepth = 3)
    }

    private fun buildNode(file: File, depth: Int, maxDepth: Int): StorageNode {
        if (!file.isDirectory) {
            return StorageNode(
                name = file.name,
                path = file.absolutePath,
                sizeBytes = file.length(),
                isDirectory = false
            )
        }
        val rawChildren = file.listFiles() ?: emptyArray()
        if (depth >= maxDepth) {
            val size = fastFolderSize(file, maxSubDepth = 3)
            return StorageNode(
                name = file.name.ifEmpty { "Storage" },
                path = file.absolutePath,
                sizeBytes = size,
                isDirectory = true,
                childCount = rawChildren.size
            )
        }
        val childNodes = rawChildren
            .map { buildNode(it, depth + 1, maxDepth) }
            .sortedByDescending { it.sizeBytes }
        return StorageNode(
            name = file.name.ifEmpty { "Storage" },
            path = file.absolutePath,
            sizeBytes = childNodes.sumOf { it.sizeBytes },
            isDirectory = true,
            childCount = childNodes.size,
            children = childNodes
        )
    }

    private fun fastFolderSize(dir: File, maxSubDepth: Int, depth: Int = 0): Long {
        if (!dir.exists()) return 0L
        if (!dir.isDirectory) return dir.length()
        if (depth >= maxSubDepth) return 0L
        var total = 0L
        dir.listFiles()?.forEach { child ->
            total += if (child.isDirectory) fastFolderSize(child, maxSubDepth, depth + 1) else child.length()
        }
        return total
    }

    private fun queryMedia(isVideo: Boolean): List<MediaCandidate> {
        val list = mutableListOf<MediaCandidate>()
        val uri = if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DATA,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_TAKEN,
            MediaStore.MediaColumns.WIDTH,
            MediaStore.MediaColumns.HEIGHT
        )
        runCatching {
            context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val dataCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val dateCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_TAKEN)
                val wCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.WIDTH)
                val hCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.HEIGHT)
                while (c.moveToNext()) {
                    val path = c.getString(dataCol) ?: continue
                    val file = File(path)
                    if (!file.exists()) continue
                    list += MediaCandidate(
                        id = c.getLong(idCol),
                        path = path,
                        name = c.getString(nameCol) ?: file.name,
                        sizeBytes = c.getLong(sizeCol).takeIf { it > 0L } ?: file.length(),
                        dateTakenMs = c.getLong(dateCol),
                        width = c.getInt(wCol),
                        height = c.getInt(hCol),
                        isVideo = isVideo
                    )
                }
            }
        }
        return list
    }

    private fun computeSha256(file: File): String? {
        if (!file.exists() || !file.canRead()) return null
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buffer = ByteArray(16 * 1024)
                var read: Int
                while (fis.read(buffer).also { read = it } != -1) {
                    digest.update(buffer, 0, read)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }

    private data class RawImgMetrics(val dHash: Long, val sharpness: Float, val luminance: Float)

    private fun analyzeImage(candidate: MediaCandidate): RawImgMetrics? {
        val bmp = decodeSampledBitmap(candidate.path, 96, 96) ?: return null
        return try {
            // 1. dHash (9x8)
            val small = Bitmap.createScaledBitmap(bmp, 9, 8, true)
            var hash = 0L
            var bit = 0
            for (y in 0 until 8) {
                for (x in 0 until 8) {
                    val l1 = pixelLuma(small.getPixel(x, y))
                    val l2 = pixelLuma(small.getPixel(x + 1, y))
                    if (l1 > l2) hash = hash or (1L shl bit)
                    bit++
                }
            }
            small.recycle()

            // 2. Center Laplacian sharpness + mean luminance
            val w = bmp.width
            val h = bmp.height
            var lumaSum = 0.0
            var lapSum = 0.0
            var lapSqSum = 0.0
            var count = 0
            for (y in 1 until (h - 1)) {
                for (x in 1 until (w - 1)) {
                    val c = pixelLuma(bmp.getPixel(x, y))
                    val up = pixelLuma(bmp.getPixel(x, y - 1))
                    val dn = pixelLuma(bmp.getPixel(x, y + 1))
                    val lf = pixelLuma(bmp.getPixel(x - 1, y))
                    val rt = pixelLuma(bmp.getPixel(x + 1, y))
                    val lap = (4 * c - up - dn - lf - rt).toDouble()
                    lumaSum += c
                    lapSum += lap
                    lapSqSum += lap * lap
                    count++
                }
            }
            val meanLuma = if (count > 0) (lumaSum / count).toFloat() else 128f
            val lapMean = if (count > 0) lapSum / count else 0.0
            val lapVar = if (count > 0) ((lapSqSum / count) - lapMean * lapMean).toFloat() else 100f
            RawImgMetrics(hash, abs(lapVar), meanLuma)
        } finally {
            bmp.recycle()
        }
    }

    private fun pixelLuma(pixel: Int): Int {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return (299 * r + 587 * g + 114 * b) / 1000
    }

    private fun decodeSampledBitmap(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        var inSampleSize = 1
        val (height, width) = opts.outHeight to opts.outWidth
        if (height > reqHeight || width > reqWidth) {
            val halfH = height / 2
            val halfW = width / 2
            while ((halfH / inSampleSize) >= reqHeight && (halfW / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return runCatching { BitmapFactory.decodeFile(path, decodeOpts) }.getOrNull()
    }

    companion object {
        private val SENSITIVE_EXIF_TAGS = listOf(
            ExifInterface.TAG_GPS_LATITUDE,
            ExifInterface.TAG_GPS_LATITUDE_REF,
            ExifInterface.TAG_GPS_LONGITUDE,
            ExifInterface.TAG_GPS_LONGITUDE_REF,
            ExifInterface.TAG_GPS_ALTITUDE,
            ExifInterface.TAG_GPS_ALTITUDE_REF,
            ExifInterface.TAG_GPS_TIMESTAMP,
            ExifInterface.TAG_GPS_DATESTAMP,
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_MODEL,
            ExifInterface.TAG_SOFTWARE,
            ExifInterface.TAG_USER_COMMENT
        )
    }
}
