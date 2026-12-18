package com.sweepcore.cleaner.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sweepcore.cleaner.core.data.Formatters
import com.sweepcore.cleaner.core.model.DebloatRisk
import com.sweepcore.cleaner.core.model.ShizukuState
import com.sweepcore.cleaner.core.model.StorageCategorySlice
import com.sweepcore.cleaner.core.model.StorageCategoryType
import com.sweepcore.cleaner.core.model.StorageNode
import com.sweepcore.cleaner.ui.theme.StatusCyan
import com.sweepcore.cleaner.ui.theme.StatusDanger
import com.sweepcore.cleaner.ui.theme.StatusHealthy
import com.sweepcore.cleaner.ui.theme.StatusInfo
import com.sweepcore.cleaner.ui.theme.StatusPurple
import com.sweepcore.cleaner.ui.theme.StatusWarning

fun categoryColor(type: StorageCategoryType): Color = when (type) {
    StorageCategoryType.APPS -> StatusInfo
    StorageCategoryType.PHOTOS -> StatusHealthy
    StorageCategoryType.VIDEOS -> StatusPurple
    StorageCategoryType.AUDIO -> StatusCyan
    StorageCategoryType.DOCUMENTS -> StatusWarning
    StorageCategoryType.APKS -> Color(0xFFEC4899)
    StorageCategoryType.ARCHIVES -> Color(0xFFF97316)
    StorageCategoryType.OTHER -> Color(0xFF64748B)
}

@Composable
fun SweepBentoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val base = modifier.fillMaxWidth()
    val clickableModifier = if (onClick != null) base.clickable(onClick = onClick) else base
    Card(
        modifier = clickableModifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
fun ShizukuStatusPill(
    state: ShizukuState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (state) {
        ShizukuState.READY -> StatusHealthy.copy(alpha = 0.16f) to StatusHealthy
        ShizukuState.PERMISSION_REQUIRED -> StatusWarning.copy(alpha = 0.18f) to StatusWarning
        ShizukuState.NOT_RUNNING -> StatusInfo.copy(alpha = 0.16f) to StatusInfo
        ShizukuState.UNAVAILABLE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        color = bg,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = state.label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RiskBadge(risk: DebloatRisk) {
    val (bg, fg) = when (risk) {
        DebloatRisk.RECOMMENDED -> StatusHealthy.copy(alpha = 0.16f) to StatusHealthy
        DebloatRisk.ADVANCED -> StatusInfo.copy(alpha = 0.16f) to StatusInfo
        DebloatRisk.EXPERT -> StatusWarning.copy(alpha = 0.18f) to StatusWarning
        DebloatRisk.UNSAFE -> StatusDanger.copy(alpha = 0.18f) to StatusDanger
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = risk.label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StorageDonutChart(
    slices: List<StorageCategorySlice>,
    usedBytes: Long,
    totalBytes: Long,
    modifier: Modifier = Modifier
) {
    val usedFraction = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(700),
        label = "donutAnim"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier.size(156.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(156.dp)) {
            val strokeWidth = 18.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )

            val totalSlicesBytes = slices.sumOf { it.bytes }.coerceAtLeast(1L)
            var currentAngle = -90f
            val totalUsedSweep = 360f * usedFraction * animProgress

            for (slice in slices) {
                val sweep = (slice.bytes.toFloat() / totalSlicesBytes.toFloat()) * totalUsedSweep
                if (sweep > 1.2f) {
                    drawArc(
                        color = categoryColor(slice.type),
                        startAngle = currentAngle,
                        sweepAngle = sweep - 1.2f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                }
                currentAngle += sweep
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(usedFraction * 100).toInt()}%",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Used",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = Formatters.formatBytes(totalBytes - usedBytes) + " free",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun StorageTreemap(
    nodes: List<StorageNode>,
    onNodeClick: (StorageNode) -> Unit,
    modifier: Modifier = Modifier
) {
    val topNodes = nodes.filter { it.sizeBytes > 0L }.take(8)
    val total = topNodes.sumOf { it.sizeBytes }.coerceAtLeast(1L)
    val palette = listOf(
        StatusInfo, StatusHealthy, StatusPurple, StatusWarning,
        StatusCyan, Color(0xFFEC4899), Color(0xFFF97316), Color(0xFF64748B)
    )

    if (topNodes.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text("Tap 'Analyze Storage Tree' to build treemap", style = MaterialTheme.typography.bodySmall)
        }
        return
    }

    val firstHalf = topNodes.take(3)
    val secondHalf = topNodes.drop(3)
    val firstWeight = firstHalf.sumOf { it.sizeBytes }.toFloat() / total.toFloat()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(18.dp)),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(firstWeight.coerceIn(0.35f, 0.72f)),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val rowSum = firstHalf.sumOf { it.sizeBytes }.coerceAtLeast(1L)
            firstHalf.forEachIndexed { idx, node ->
                val w = (node.sizeBytes.toFloat() / rowSum.toFloat()).coerceAtLeast(0.15f)
                TreemapTile(
                    node = node,
                    color = palette[idx % palette.size],
                    onClick = { onNodeClick(node) },
                    modifier = Modifier
                        .weight(w)
                        .height(180.dp)
                )
            }
        }
        if (secondHalf.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight((1f - firstWeight).coerceIn(0.28f, 0.65f)),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val rowSum = secondHalf.sumOf { it.sizeBytes }.coerceAtLeast(1L)
                secondHalf.forEachIndexed { idx, node ->
                    val w = (node.sizeBytes.toFloat() / rowSum.toFloat()).coerceAtLeast(0.12f)
                    TreemapTile(
                        node = node,
                        color = palette[(idx + 3) % palette.size],
                        onClick = { onNodeClick(node) },
                        modifier = Modifier
                            .weight(w)
                            .height(180.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TreemapTile(
    node: StorageNode,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.85f))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Column {
            Text(
                text = node.name,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = Formatters.formatBytes(node.sizeBytes),
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
    }
}
