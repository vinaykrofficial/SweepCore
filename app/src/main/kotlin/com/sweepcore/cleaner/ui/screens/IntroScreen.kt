package com.sweepcore.cleaner.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sweepcore.cleaner.ui.components.SweepIcons
import com.sweepcore.cleaner.ui.theme.StatusCyan
import com.sweepcore.cleaner.ui.theme.StatusHealthy
import com.sweepcore.cleaner.ui.theme.StatusInfo
import com.sweepcore.cleaner.ui.theme.StatusPurple
import com.sweepcore.cleaner.ui.theme.StatusWarning
import com.sweepcore.cleaner.ui.theme.SweepMotion
import com.sweepcore.cleaner.ui.theme.pressScale
import kotlinx.coroutines.launch
import kotlin.math.sin

private data class IntroPage(
    val badge: String,
    val title: String,
    val description: String,
    val highlights: List<String>,
    val accentColor: Color
)

private val INTRO_PAGES = listOf(
    IntroPage(
        badge = "ZERO PLACEBOS • SAFE TRASH",
        title = "Precision Storage Cleaner",
        description = "Reclaim space honestly by hunting obsolete APKs, empty directories, messaging media, and uninstalled app corpses—staged in a recoverable Trash bin.",
        highlights = listOf("Grace-period Trash recovery", "Global exclusion whitelist", "Dry-Run preview mode"),
        accentColor = StatusHealthy
    ),
    IntroPage(
        badge = "ON-DEVICE VISUAL AI",
        title = "Media Optimizer & Treemap",
        description = "Spot exact SHA-256 duplicates, similar burst shots, blurry or dark photos, compress with EXIF GPS stripping, and explore folders with a live treemap.",
        highlights = listOf("Image & video thumbnails", "Tap any file to Open With...", "Interactive folder treemap"),
        accentColor = StatusCyan
    ),
    IntroPage(
        badge = "NO ROOT REQUIRED",
        title = "Shizuku & UAD Debloater",
        description = "Connect Shizuku over Wireless Debugging to trim system caches, clean /Android/data leftovers, and disable OEM/carrier bloatware with 1-tap restore.",
        highlights = listOf("Bundled UAD-ng safety ratings", "Accessibility cache fallback", "APK backup exporter & installer"),
        accentColor = StatusPurple
    ),
    IntroPage(
        badge = "REAL TELEMETRY • ZERO ADS",
        title = "Hardware Health & Privacy",
        description = "Monitor live charging wattage, temperature, thermal throttling, dormant app permissions, clipboard hygiene, and WorkManager auto-clean schedules.",
        highlights = listOf("Battery & flash headroom", "Permission & hog audit", "Built-in GitHub app updater"),
        accentColor = StatusInfo
    )
)

@Composable
fun IntroScreen(
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { INTRO_PAGES.size })
    val scope = rememberCoroutineScope()
    val currentPage = INTRO_PAGES[pagerState.currentPage]
    val isLast = pagerState.currentPage == INTRO_PAGES.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = SweepIcons.LogoMark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "SweepCore",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            TextButton(onClick = onFinish, modifier = Modifier.pressScale()) {
                Text("Skip")
            }
        }

        // Pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { pageIndex ->
            val page = INTRO_PAGES[pageIndex]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                IntroHeroCanvas(
                    pageIndex = pageIndex,
                    accent = page.accentColor,
                    modifier = Modifier.size(220.dp)
                )

                Spacer(Modifier.height(26.dp))

                Surface(
                    color = page.accentColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = page.badge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = page.accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = page.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(20.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    page.highlights.forEach { bullet ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(page.accentColor)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated capsule page indicator
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            INTRO_PAGES.indices.forEach { idx ->
                val selected = idx == pagerState.currentPage
                val width by animateDpAsState(
                    targetValue = if (selected) 26.dp else 8.dp,
                    animationSpec = tween(SweepMotion.DURATION_UI_MEDIUM_MS, easing = SweepMotion.EaseOutStrong),
                    label = "dotWidth"
                )
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(
                            if (selected) currentPage.accentColor
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        AnimatedContent(
            targetState = isLast,
            transitionSpec = {
                (fadeIn(SweepMotion.uiTween()) + scaleIn(initialScale = 0.94f, animationSpec = SweepMotion.uiTween()))
                    .togetherWith(fadeOut(SweepMotion.uiTween()))
            },
            label = "ctaMorph"
        ) { last ->
            Button(
                onClick = {
                    if (last) {
                        onFinish()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(
                                pagerState.currentPage + 1,
                                animationSpec = tween(320, easing = SweepMotion.EaseOutStrong)
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .pressScale(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (last) "Get Started" else "Continue",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun IntroHeroCanvas(
    pageIndex: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "introHero")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = SweepMotion.EaseInOutStrong),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val secondary = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.42f

        // Soft glowing backdrop halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.25f * pulse
            ),
            radius = r * 1.25f * pulse,
            center = Offset(cx, cy)
        )

        when (pageIndex) {
            0 -> {
                // Orbital Storage Sweeper rings
                drawCircle(secondary, radius = r, center = Offset(cx, cy), style = Stroke(12.dp.toPx()))
                drawArc(
                    brush = Brush.sweepGradient(listOf(accent, StatusCyan, accent)),
                    startAngle = phase,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(12.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(
                    color = accent.copy(alpha = 0.16f),
                    radius = r * 0.56f * pulse,
                    center = Offset(cx, cy)
                )
                drawCircle(accent, radius = 10.dp.toPx(), center = Offset(cx, cy))
            }
            1 -> {
                // Konva-style treemap & media tiles
                val pad = 16.dp.toPx()
                val leftW = size.width * 0.48f - pad
                drawRoundRect(
                    color = accent.copy(alpha = 0.85f),
                    topLeft = Offset(pad, pad),
                    size = Size(leftW, size.height * 0.54f - pad),
                    cornerRadius = CornerRadius(18.dp.toPx())
                )
                drawRoundRect(
                    color = StatusInfo.copy(alpha = 0.82f),
                    topLeft = Offset(pad + leftW + 8.dp.toPx(), pad),
                    size = Size(size.width - (pad * 2 + leftW + 8.dp.toPx()), size.height * 0.34f),
                    cornerRadius = CornerRadius(18.dp.toPx())
                )
                drawRoundRect(
                    color = StatusPurple.copy(alpha = 0.82f),
                    topLeft = Offset(pad + leftW + 8.dp.toPx(), pad + size.height * 0.34f + 8.dp.toPx()),
                    size = Size(size.width - (pad * 2 + leftW + 8.dp.toPx()), size.height * 0.48f),
                    cornerRadius = CornerRadius(18.dp.toPx())
                )
                drawRoundRect(
                    color = StatusWarning.copy(alpha = 0.82f),
                    topLeft = Offset(pad, size.height * 0.54f + 8.dp.toPx()),
                    size = Size(leftW, size.height * 0.32f),
                    cornerRadius = CornerRadius(18.dp.toPx())
                )
            }
            2 -> {
                // Rootless Shizuku Shield + Bolt
                val shieldPath = Path().apply {
                    moveTo(cx, cy - r * 0.95f)
                    lineTo(cx + r * 0.82f, cy - r * 0.52f)
                    lineTo(cx + r * 0.82f, cy + r * 0.1f)
                    quadraticTo(cx + r * 0.82f, cy + r * 0.72f, cx, cy + r * 0.98f)
                    quadraticTo(cx - r * 0.82f, cy + r * 0.72f, cx - r * 0.82f, cy + r * 0.1f)
                    lineTo(cx - r * 0.82f, cy - r * 0.52f)
                    close()
                }
                drawPath(shieldPath, color = accent.copy(alpha = 0.18f))
                drawPath(shieldPath, color = accent, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                val bolt = Path().apply {
                    moveTo(cx + 8.dp.toPx(), cy - 32.dp.toPx())
                    lineTo(cx - 22.dp.toPx(), cy + 4.dp.toPx())
                    lineTo(cx + 2.dp.toPx(), cy + 4.dp.toPx())
                    lineTo(cx - 8.dp.toPx(), cy + 36.dp.toPx())
                    lineTo(cx + 24.dp.toPx(), cy - 4.dp.toPx())
                    lineTo(cx, cy - 4.dp.toPx())
                    close()
                }
                drawPath(bolt, color = accent)
            }
            else -> {
                // Live Telemetry Pulse Wave
                val wave = Path()
                val startX = 24.dp.toPx()
                val endX = size.width - 24.dp.toPx()
                val steps = 60
                val radPhase = (phase / 180f) * Math.PI
                for (i in 0..steps) {
                    val t = i.toFloat() / steps.toFloat()
                    val x = startX + (endX - startX) * t
                    val y = cy + (sin(t * 10.0 + radPhase) * 28.dp.toPx()).toFloat() *
                        sin(t * Math.PI).toFloat()
                    if (i == 0) wave.moveTo(x, y) else wave.lineTo(x, y)
                }
                drawPath(
                    path = wave,
                    brush = Brush.horizontalGradient(listOf(StatusHealthy, accent, StatusCyan)),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}
