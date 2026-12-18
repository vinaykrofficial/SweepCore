package com.sweepcore.cleaner.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.data.media.FilePreviewHelper
import com.sweepcore.cleaner.ui.theme.MonoDetailStyle
import com.sweepcore.cleaner.ui.theme.StatusCyan
import com.sweepcore.cleaner.ui.theme.StatusInfo
import com.sweepcore.cleaner.ui.theme.StatusPurple
import com.sweepcore.cleaner.ui.theme.StatusWarning
import java.io.File

@Composable
fun FileThumbnailBox(
    path: String,
    isDirectory: Boolean,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val isMedia = remember(path, isDirectory) {
        !isDirectory && FilePreviewHelper.isMediaPreviewable(path)
    }
    val isVideo = remember(path, isDirectory) {
        !isDirectory && FilePreviewHelper.isVideoFile(path)
    }
    var thumbBitmap by remember(path) {
        mutableStateOf<ImageBitmap?>(
            if (isMedia) FilePreviewHelper.getCachedThumbnail(path, sizePx = 192) else null
        )
    }

    LaunchedEffect(path, isMedia) {
        if (isMedia && thumbBitmap == null) {
            thumbBitmap = FilePreviewHelper.loadThumbnail(path, sizePx = 192)
        }
    }

    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), shape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = thumbBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "File preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isVideo) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Video",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        } else {
            val ext = remember(path) { File(path).extension.lowercase() }
            when {
                isDirectory -> Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = "Folder",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size * 0.52f)
                )
                ext in setOf("apk", "apks", "xapk") -> Icon(
                    imageVector = SweepIcons.ApkCube,
                    contentDescription = "APK",
                    tint = Color(0xFFEC4899),
                    modifier = Modifier.size(size * 0.5f)
                )
                ext in setOf("zip", "rar", "7z", "tar", "gz") -> Icon(
                    imageVector = Icons.Rounded.FolderZip,
                    contentDescription = "Archive",
                    tint = StatusWarning,
                    modifier = Modifier.size(size * 0.5f)
                )
                isVideo -> Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Video",
                    tint = StatusPurple,
                    modifier = Modifier.size(size * 0.55f)
                )
                FilePreviewHelper.isImageFile(path) -> Icon(
                    imageVector = SweepIcons.NavMedia,
                    contentDescription = "Image",
                    tint = StatusCyan,
                    modifier = Modifier.size(size * 0.5f)
                )
                else -> Icon(
                    imageVector = Icons.AutoMirrored.Rounded.InsertDriveFile,
                    contentDescription = "File",
                    tint = StatusInfo,
                    modifier = Modifier.size(size * 0.5f)
                )
            }
        }
    }
}

data class FileSheetTarget(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val detail: String,
    val isDirectory: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FileActionBottomSheet(
    target: FileSheetTarget,
    onDismiss: () -> Unit,
    onOpenWith: () -> Unit,
    onShare: () -> Unit,
    onWhitelist: (() -> Unit)? = null
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FileThumbnailBox(
                    path = target.path,
                    isDirectory = target.isDirectory,
                    size = 76.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = target.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${Formatters.formatBytes(target.sizeBytes)} • ${target.detail}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = target.path,
                    style = MonoDetailStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!target.isDirectory) {
                    Button(onClick = {
                        onOpenWith()
                        onDismiss()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open With...", maxLines = 1)
                    }
                    FilledTonalButton(onClick = {
                        onShare()
                        onDismiss()
                    }) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share", maxLines = 1)
                    }
                }
                if (onWhitelist != null) {
                    OutlinedButton(onClick = {
                        onWhitelist()
                        onDismiss()
                    }) {
                        Icon(Icons.Rounded.Block, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Whitelist", maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
