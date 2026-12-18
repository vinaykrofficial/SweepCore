package com.sweepcore.cleaner.core.data.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.os.Build
import android.util.LruCache
import android.util.Size
import android.webkit.MimeTypeMap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.sweepcore.cleaner.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
object FilePreviewHelper {

    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp")
    private val VIDEO_EXTS = setOf("mp4", "mkv", "webm", "3gp", "mov", "avi", "m4v")

    private val decodeDispatcher = Dispatchers.IO.limitedParallelism(3)

    private val cacheSizeKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 10L)
        .toInt()
        .coerceIn(4096, 20480)

    private val bitmapSizeCache = mutableMapOf<String, Int>()
    private val thumbnailCache = object : LruCache<String, ImageBitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = bitmapSizeCache[key] ?: 64
    }

    fun isImageFile(path: String): Boolean {
        val ext = File(path).extension.lowercase()
        return ext in IMAGE_EXTS
    }

    fun isVideoFile(path: String): Boolean {
        val ext = File(path).extension.lowercase()
        return ext in VIDEO_EXTS
    }

    fun isMediaPreviewable(path: String): Boolean = isImageFile(path) || isVideoFile(path)

    fun getCachedThumbnail(path: String, sizePx: Int = 180): ImageBitmap? =
        thumbnailCache.get("$path@$sizePx")

    suspend fun loadThumbnail(path: String, sizePx: Int = 180): ImageBitmap? = withContext(decodeDispatcher) {
        val cacheKey = "$path@$sizePx"
        thumbnailCache.get(cacheKey)?.let { return@withContext it }

        val file = File(path)
        if (!file.exists() || !file.isFile || !file.canRead()) return@withContext null

        val bmp: Bitmap? = when {
            isImageFile(path) -> decodeImageThumb(file, sizePx)
            isVideoFile(path) -> decodeVideoThumb(file, sizePx)
            else -> null
        }

        if (bmp != null) {
            val imageBmp = bmp.asImageBitmap()
            synchronized(bitmapSizeCache) {
                bitmapSizeCache[cacheKey] = (bmp.byteCount / 1024).coerceAtLeast(1)
            }
            thumbnailCache.put(cacheKey, imageBmp)
            imageBmp
        } else {
            null
        }
    }

    private fun decodeImageThumb(file: File, targetPx: Int): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            while ((opts.outWidth / sampleSize) > targetPx * 2 && (opts.outHeight / sampleSize) > targetPx * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val raw = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return@runCatching null
            applyExifRotation(file.absolutePath, raw)
        }.getOrNull()
    }

    private fun applyExifRotation(path: String, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap

        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    private fun decodeVideoThumb(file: File, targetPx: Int): Bitmap? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ThumbnailUtils.createVideoThumbnail(file, Size(targetPx, targetPx), null)
            } else {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.frameAtTime
                } finally {
                    retriever.release()
                }
            }
        }.getOrNull()
    }

    fun openWith(context: Context, path: String): Result<Unit> = runCatching {
        val file = File(path)
        require(file.exists()) { "File no longer exists" }
        require(!file.isDirectory) { "Folders cannot be opened with external viewer" }

        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file
        )
        val mimeType = resolveMimeType(file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(viewIntent, "Open with").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareFile(context: Context, path: String): Result<Unit> = runCatching {
        val file = File(path)
        require(file.exists() && file.isFile) { "File unavailable for sharing" }
        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file
        )
        val mimeType = resolveMimeType(file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "Share ${file.name}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun resolveMimeType(file: File): String {
        val ext = file.extension.lowercase()
        return when (ext) {
            "apk" -> "application/vnd.android.package-archive"
            "log", "tmp", "txt", "json", "xml", "md", "csv" -> "text/plain"
            "pdf" -> "application/pdf"
            "zip", "rar", "7z" -> "application/zip"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
        }
    }
}
