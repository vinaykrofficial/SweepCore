package com.sweepcore.cleaner.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Brush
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
import com.sweepcore.cleaner.ui.theme.SweepMotion
import com.sweepcore.cleaner.ui.theme.TabularDisplayStyle
import com.sweepcore.cleaner.ui.theme.pressScale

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
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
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
            .pressScale()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = when (state) {
                    ShizukuState.READY -> "Shizuku Ready"
                    ShizukuState.PERMISSION_REQUIRED -> "Allow Shizuku"
                    ShizukuState.NOT_RUNNING -> "Shizuku Stopped"
                    ShizukuState.UNAVAILABLE -> "ADB / Shizuku"
                },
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
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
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
    isScanning: Boolean = false,
    modifier: Modifier = Modifier
) {
    val targetFraction = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val usedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = SweepMotion.SpringSnappy,
        label = "donutUsedFraction"
    )
    // Only allocate an infinite transition while actively scanning so idle Dashboard runs at 0 redraws
    val radarSweepAngle = if (isScanning) {
        val radarTransition = rememberInfiniteTransition(label = "radarPulse")
        radarTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "radarAngle"
        ).value
    } else {
        0f
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier.size(158.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(158.dp)) {
            val strokeWidth = 17.dp.toPx()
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
            val totalUsedSweep = 360f * usedFraction

            for (slice in slices) {
                val sweep = (slice.bytes.toFloat() / totalSlicesBytes.toFloat()) * totalUsedSweep
                if (sweep > 1.6f) {
                    drawArc(
                        color = categoryColor(slice.type),
                        startAngle = currentAngle,
                        sweepAngle = sweep - 1.6f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                }
                currentAngle += sweep
            }

            if (isScanning) {
                val outerPad = 2.dp.toPx()
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to Color.Transparent,
                        0.6f to primaryColor.copy(alpha = 0.25f),
                        1f to primaryColor
                    ),
                    startAngle = radarSweepAngle,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(outerPad, outerPad),
                    size = Size(size.width - outerPad * 2, size.height - outerPad * 2),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(usedFraction * 100).toInt()}%",
                style = TabularDisplayStyle
            )
            Text(
                text = if (isScanning) "Scanning..." else "Used",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = Formatters.formatBytes((totalBytes - usedBytes).coerceAtLeast(0L)) + " free",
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
                .height(148.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text("Tap 'Analyze' to render interactive treemap", style = MaterialTheme.typography.bodySmall)
        }
        return
    }

    val firstHalf = topNodes.take(3)
    val secondHalf = topNodes.drop(3)
    val firstWeight = firstHalf.sumOf { it.sizeBytes }.toFloat() / total.toFloat()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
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
                        .height(190.dp)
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
                            .height(190.dp)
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
            .pressScale()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    listOf(color.copy(alpha = 0.92f), color.copy(alpha = 0.72f))
                )
            )
            .clickable(onClick = onClick)
            .padding(9.dp)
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
                color = Color.White.copy(alpha = 0.92f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
    }
}
