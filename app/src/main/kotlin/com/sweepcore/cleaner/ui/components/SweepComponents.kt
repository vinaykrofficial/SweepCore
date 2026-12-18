package com.sweepcore.cleaner.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

enum class ActionButtonVariant {
    PRIMARY,
    TONAL,
    OUTLINED
}

/**
 * Action button displaying an animated inline progress bar fill & live percentage while running.
 */
@Composable
fun ProgressActionButton(
    label: String,
    runningLabel: String,
    isRunning: Boolean,
    progress: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    variant: ActionButtonVariant = ActionButtonVariant.PRIMARY
) {
    val targetProgress = when {
        !isRunning -> 0f
        progress != null -> progress.coerceIn(0.05f, 1f)
        else -> 0.55f
    }
    val animProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = SweepMotion.DURATION_UI_FAST_MS, easing = SweepMotion.EaseOutStrong),
        label = "btnProgress"
    )

    val containerColor = when (variant) {
        ActionButtonVariant.PRIMARY -> MaterialTheme.colorScheme.primary
        ActionButtonVariant.TONAL -> MaterialTheme.colorScheme.secondaryContainer
        ActionButtonVariant.OUTLINED -> Color.Transparent
    }
    val contentColor = when (variant) {
        ActionButtonVariant.PRIMARY -> MaterialTheme.colorScheme.onPrimary
        ActionButtonVariant.TONAL -> MaterialTheme.colorScheme.onSecondaryContainer
        ActionButtonVariant.OUTLINED -> MaterialTheme.colorScheme.primary
    }
    val fillOverlayColor = when (variant) {
        ActionButtonVariant.PRIMARY -> Color.White.copy(alpha = 0.22f)
        ActionButtonVariant.TONAL -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        ActionButtonVariant.OUTLINED -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    }
    val borderStroke = if (variant == ActionButtonVariant.OUTLINED) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    } else null

    val isEnabled = enabled && !isRunning
    val effectiveAlpha = if (enabled || isRunning) 1f else 0.45f

    Surface(
        modifier = modifier
            .defaultMinSize(minWidth = 88.dp, minHeight = 40.dp)
            .clip(RoundedCornerShape(50))
            .clickable(enabled = isEnabled, onClick = onClick),
        shape = RoundedCornerShape(50),
        color = containerColor.copy(alpha = if (containerColor == Color.Transparent) 0f else effectiveAlpha),
        border = borderStroke
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isRunning) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            scaleX = animProgress
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(fillOverlayColor)
                )
            }
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isRunning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = contentColor
                    )
                    Spacer(Modifier.width(7.dp))
                    val pct = (animProgress * 100).toInt().coerceIn(1, 100)
                    Text(
                        text = "$runningLabel $pct%",
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                } else {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = contentColor.copy(alpha = effectiveAlpha),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor.copy(alpha = effectiveAlpha),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeaderTitle(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StorageTreemap(
    nodes: List<StorageNode>,
    hasAnalyzed: Boolean,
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
            Text(
                text = if (hasAnalyzed) "No non-empty files in this folder"
                else "Tap 'Analyze' to render interactive treemap",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
                .weight(if (secondHalf.isEmpty()) 1f else firstWeight.coerceIn(0.35f, 0.72f)),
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
                        .fillMaxHeight()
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
                            .fillMaxHeight()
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

/**
 * Custom smartphone vector indicator with animated health level fill and percentage readout.
 */
@Composable
fun PhoneHealthBadge(
    score: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val fraction by animateFloatAsState(
        targetValue = (score / 100f).coerceIn(0.08f, 1f),
        animationSpec = tween(durationMillis = SweepMotion.DURATION_UI_FAST_MS, easing = SweepMotion.EaseOutStrong),
        label = "phoneHealthLevel"
    )
    Box(
        modifier = modifier.size(width = 58.dp, height = 78.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val insetX = size.width * 0.19f
            val insetTop = size.height * 0.10f
            val insetBottom = size.height * 0.10f
            val innerWidth = size.width - insetX * 2f
            val innerHeight = size.height - insetTop - insetBottom
            val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

            drawRoundRect(
                color = accentColor.copy(alpha = 0.08f),
                topLeft = Offset(insetX, insetTop),
                size = Size(innerWidth, innerHeight),
                cornerRadius = radius
            )

            val fillHeight = innerHeight * fraction
            drawRoundRect(
                color = accentColor.copy(alpha = 0.22f),
                topLeft = Offset(insetX, insetTop + (innerHeight - fillHeight)),
                size = Size(innerWidth, fillHeight),
                cornerRadius = radius
            )
        }
        Icon(
            imageVector = SweepIcons.PhoneHealthOutline,
            contentDescription = "Phone health $score%",
            tint = accentColor,
            modifier = Modifier.fillMaxSize()
        )
        Text(
            text = "$score%",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = accentColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

val LocalFloatingNavBottomInset = compositionLocalOf { 0.dp }

@Composable
fun floatingListPadding(
    horizontal: Dp = 16.dp,
    top: Dp = 16.dp
): PaddingValues {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return PaddingValues(
        start = horizontal,
        top = top,
        end = horizontal,
        bottom = 16.dp + LocalFloatingNavBottomInset.current + navBottom
    )
}

@Immutable
data class FloatingTabItem(
    val label: String,
    val icon: ImageVector,
    val badgeDot: Boolean = false
)

/**
 * Translucent iOS 27-inspired Liquid Glass capsule container with top specular rim & soft elevation.
 */
@Composable
fun LiquidGlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(50),
    elevation: Dp = 14.dp,
    content: @Composable () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassFill = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f)
    }
    val sheenBrush = Brush.verticalGradient(
        if (isDark) {
            listOf(Color.White.copy(alpha = 0.13f), Color.Transparent)
        } else {
            listOf(Color.White.copy(alpha = 0.65f), Color.Transparent)
        }
    )
    val rimBrush = Brush.verticalGradient(
        if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.25f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.92f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f)
            )
        }
    )

    Box(
        modifier = modifier
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .background(glassFill)
            .background(sheenBrush)
            .border(BorderStroke(1.dp, rimBrush), shape)
    ) {
        content()
    }
}

/**
 * Main app-wide floating glass dock + detached circular Settings orb inspired by iOS 27.
 */
@Composable
fun FloatingBottomNavDock(
    items: List<FloatingTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    hasUpdateBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val activePillBg = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    }
    val activePillRim = if (isDark) {
        Color.White.copy(alpha = 0.20f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidGlassContainer(
            modifier = Modifier
                .weight(1f)
                .height(66.dp),
            shape = CircleShape,
            elevation = 16.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                val count = items.size.coerceAtLeast(1)
                val slotWidth = maxWidth / count
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * selectedIndex.coerceIn(0, count - 1),
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 560f),
                    label = "floatingDockIndicator"
                )

                // Sliding active Liquid Glass capsule
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(activePillBg)
                        .border(BorderStroke(1.dp, activePillRim), CircleShape)
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEachIndexed { idx, item ->
                        val isSelected = idx == selectedIndex
                        val tint = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val interaction = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onSelect(idx) }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }

        // Detached circular Settings glass orb
        LiquidGlassContainer(
            modifier = Modifier.size(62.dp),
            shape = CircleShape,
            elevation = 16.dp
        ) {
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onOpenSettings
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SweepIcons.SettingsGear,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
                if (hasUpdateBadge) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(StatusDanger)
                    )
                }
            }
        }
    }
}

/**
 * Floating translucent pill bar replacing rigid top PrimaryTabRows across Cleaner, Media, Apps & Health.
 */
@Composable
fun FloatingGlassTabBar(
    tabs: List<FloatingTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val activePillBg = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    }
    val activePillRim = if (isDark) {
        Color.White.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
    }
    val compactStacked = tabs.size >= 4

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        LiquidGlassContainer(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compactStacked) 54.dp else 48.dp),
            shape = CircleShape,
            elevation = 8.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                val count = tabs.size.coerceAtLeast(1)
                val slotWidth = maxWidth / count
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * selectedIndex.coerceIn(0, count - 1),
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 560f),
                    label = "floatingSubTabIndicator"
                )

                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(activePillBg)
                        .border(BorderStroke(1.dp, activePillRim), CircleShape)
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEachIndexed { idx, tab ->
                        val isSelected = idx == selectedIndex
                        val tint = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val interaction = remember { MutableInteractionSource() }
                        if (compactStacked) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        onClick = { onSelect(idx) }
                                    )
                                    .padding(horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = tint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        onClick = { onSelect(idx) }
                                    )
                                    .padding(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = tint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
