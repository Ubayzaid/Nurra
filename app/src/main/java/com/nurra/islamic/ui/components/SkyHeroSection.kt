package com.nurra.islamic.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nurra.islamic.model.DailyPrayerSchedule
import com.nurra.islamic.model.PrayerType
import com.nurra.islamic.viewmodel.LiveCountdownState
import java.util.Calendar
import kotlin.math.sin
import kotlin.random.Random

enum class SkyPhase {
    SUBUH_FAJAR,   // Pagi: Subuh -> Dzuhur
    PAGI_SIANG,    // Siang: Dzuhur -> Ashar
    ASAR_SENJA,    // Sore: Ashar -> Maghrib
    MAGHRIB_ISYA   // Malam: Maghrib -> Subuh
}

private data class StarData(
    val xRatio: Float,
    val yRatio: Float,
    val baseRadiusDp: Float,
    val phaseOffset: Float,
    val speedFactor: Float,
    val isBrightFocus: Boolean
)

private fun calculateSkyPhaseFromSchedule(schedule: DailyPrayerSchedule?): SkyPhase {
    val now = Calendar.getInstance()
    val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

    fun parseTimeToMinutes(rawTime: String?, defaultMinutes: Int): Int {
        if (rawTime.isNullOrBlank()) return defaultMinutes
        val clean = rawTime.replace(" WIB", "").replace(" WITA", "").replace(" WIT", "").trim()
        val parts = clean.split(":")
        if (parts.size >= 2) {
            val h = parts[0].toIntOrNull() ?: return defaultMinutes
            val m = parts[1].toIntOrNull() ?: return defaultMinutes
            return h * 60 + m
        }
        return defaultMinutes
    }

    val subuhMin = parseTimeToMinutes(schedule?.prayerList?.find { it.type == PrayerType.SUBUH }?.time, 4 * 60 + 30)
    val dzuhurMin = parseTimeToMinutes(schedule?.prayerList?.find { it.type == PrayerType.DZUHUR }?.time, 12 * 60 + 5)
    val asharMin = parseTimeToMinutes(schedule?.prayerList?.find { it.type == PrayerType.ASHAR }?.time, 15 * 60 + 15)
    val maghribMin = parseTimeToMinutes(schedule?.prayerList?.find { it.type == PrayerType.MAGHRIB }?.time, 18 * 60 + 10)

    return when {
        nowMinutes in subuhMin until dzuhurMin -> SkyPhase.SUBUH_FAJAR
        nowMinutes in dzuhurMin until asharMin -> SkyPhase.PAGI_SIANG
        nowMinutes in asharMin until maghribMin -> SkyPhase.ASAR_SENJA
        else -> SkyPhase.MAGHRIB_ISYA
    }
}

private fun DrawScope.drawFluffyCloud(
    centerX: Float,
    centerY: Float,
    scale: Float,
    cloudColor: Color
) {
    val r = 18.dp.toPx() * scale
    // Left lobe
    drawCircle(color = cloudColor, radius = r * 0.85f, center = Offset(centerX - r * 1.1f, centerY + r * 0.1f))
    // Center top lobe
    drawCircle(color = cloudColor, radius = r * 1.25f, center = Offset(centerX, centerY - r * 0.4f))
    // Right lobe
    drawCircle(color = cloudColor, radius = r * 0.9f, center = Offset(centerX + r * 1.1f, centerY + r * 0.15f))
    // Base pill
    drawRoundRect(
        color = cloudColor,
        topLeft = Offset(centerX - r * 1.8f, centerY - r * 0.1f),
        size = Size(r * 3.6f, r * 1.1f),
        cornerRadius = CornerRadius(r * 0.5f)
    )
}

@Composable
fun SkyHeroSection(
    prayerSchedule: DailyPrayerSchedule?,
    liveCountdown: LiveCountdownState = LiveCountdownState(),
    isAnimationDisabled: Boolean = false,
    onLocationClick: () -> Unit,
    onCalendarClick: () -> Unit = {},
    onStatisticsClick: () -> Unit = {},
    onQiblaClick: () -> Unit,
    onSettingsClick: () -> Unit,
    overrideSkyPhase: SkyPhase? = null,
    modifier: Modifier = Modifier
) {
    // Determine current Sky Phase from real prayer times or override
    val skyPhase = overrideSkyPhase ?: calculateSkyPhaseFromSchedule(prayerSchedule)

    // Detect theme mode for optimal contrast on Light vs Dark/AMOLED modes
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Theme-adjusted colors for text and UI elements over SkyHero background
    val topPillBgColor = if (isDarkTheme) Color.Black.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.75f)
    val topPillContentColor = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface

    val timerTitleColor = if (isDarkTheme) Color.White.copy(alpha = 0.90f) else MaterialTheme.colorScheme.onSurface
    val timerNumberColor = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
    val timerUnitColor = if (isDarkTheme) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant

    val cardBgColor = if (isDarkTheme) Color.Black.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.85f)
    val cardBorderColor = if (isDarkTheme) Color.White.copy(alpha = 0.30f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val cardIconTint = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.primary
    val cardPrayerNameColor = if (isDarkTheme) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
    val cardPrayerTimeColor = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface

    val prevPrayerTextColor = if (isDarkTheme) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
    val nextPrayerTextColor = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
    val progressTrackColor = if (isDarkTheme) Color.White.copy(alpha = 0.30f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f)
    val progressIndicatorColor = if (isDarkTheme) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

    // Fixed deterministic star distribution (35 stars)
    val stars = remember {
        val r = Random(1337)
        List(35) { index ->
            StarData(
                xRatio = r.nextFloat(),
                yRatio = 0.10f + r.nextFloat() * 0.75f,
                baseRadiusDp = 1.2f + r.nextFloat() * 2.2f,
                phaseOffset = r.nextFloat() * 6.28f,
                speedFactor = 0.8f + r.nextFloat() * 1.5f,
                isBrightFocus = index % 6 == 0
            )
        }
    }

    // Infinite transitions for organic sky elements
    val infiniteTransition = if (!isAnimationDisabled) rememberInfiniteTransition(label = "SkyHeroInfiniteTransition") else null

    // Time progress (0..2PI) for smooth organic star twinkling
    val animTime = if (!isAnimationDisabled && infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 6.28318f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "SkyAnimTime"
        ).value
    } else 0f

    // Breathing Crescent Moon & Sun Glow Alpha
    val glowAlpha = if (!isAnimationDisabled && infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0.22f,
            targetValue = 0.50f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "GlowAlpha"
        ).value
    } else 0.35f

    // Gentle Floating Offset for Moon/Sun (2dp)
    val celestialFloatDp = if (!isAnimationDisabled && infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = -2.0f,
            targetValue = 2.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "CelestialFloatDp"
        ).value
    } else 0f

    // Cloud Horizontal Drifting Animation
    val cloudDriftRatio = if (!isAnimationDisabled && infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "CloudDriftRatio"
        ).value
    } else 0f

    // Occasional Shooting Star Progress
    val shootingStarProgress = if (!isAnimationDisabled && infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ShootingStarProgress"
        ).value
    } else 0f

    // Dynamic Rich Gradients for the 4 Time Phases
    val targetTopColor = when (skyPhase) {
        SkyPhase.SUBUH_FAJAR -> Color(0xFF1E293B)  // Soft Morning Slate
        SkyPhase.PAGI_SIANG -> Color(0xFF0284C7)   // Deep Sky Blue
        SkyPhase.ASAR_SENJA -> Color(0xFF2E1065)   // Deep Sunset Violet
        SkyPhase.MAGHRIB_ISYA -> Color(0xFF0B0F19)  // Deep Midnight Twilight
    }

    val targetMiddleColor = when (skyPhase) {
        SkyPhase.SUBUH_FAJAR -> Color(0xFF385E8A)  // Dawn Horizon Blue
        SkyPhase.PAGI_SIANG -> Color(0xFF0369A1)   // Azure Atmosphere
        SkyPhase.ASAR_SENJA -> Color(0xFFBE123C)   // Sunset Crimson Rose
        SkyPhase.MAGHRIB_ISYA -> Color(0xFF111827)  // Pitch Night Slate
    }

    val targetBottomColor = when (skyPhase) {
        SkyPhase.SUBUH_FAJAR -> Color(0xFFE07A5F)  // Morning Horizon Coral Gold
        SkyPhase.PAGI_SIANG -> Color(0xFF0F766E)   // Fresh Teal Atmosphere
        SkyPhase.ASAR_SENJA -> Color(0xFFF59E0B)   // Golden Sunset Horizon
        SkyPhase.MAGHRIB_ISYA -> Color(0xFF1E1B4B)  // Twilight Purple Horizon
    }

    val topColor = if (!isAnimationDisabled) {
        animateColorAsState(targetValue = targetTopColor, animationSpec = tween(1400), label = "TopSkyColor").value
    } else targetTopColor

    val middleColor = if (!isAnimationDisabled) {
        animateColorAsState(targetValue = targetMiddleColor, animationSpec = tween(1400), label = "MidSkyColor").value
    } else targetMiddleColor

    val bottomColor = if (!isAnimationDisabled) {
        animateColorAsState(targetValue = targetBottomColor, animationSpec = tween(1400), label = "BotSkyColor").value
    } else targetBottomColor

    val animatedProgress = if (!isAnimationDisabled) {
        animateFloatAsState(
            targetValue = liveCountdown.progress,
            animationSpec = tween(600, easing = FastOutSlowInEasing),
            label = "AnimatedTimelineProgress"
        ).value
    } else liveCountdown.progress

    // Smooth gradient transition dissolving to transparent at the bottom edge
    val skyGradient = Brush.verticalGradient(
        0.0f to topColor,
        0.40f to middleColor,
        0.78f to bottomColor,
        1.0f to Color.Transparent
    )

    val starVisibilityFactor = when (skyPhase) {
        SkyPhase.SUBUH_FAJAR -> 0.25f
        SkyPhase.PAGI_SIANG -> 0.0f
        SkyPhase.ASAR_SENJA -> 0.30f
        SkyPhase.MAGHRIB_ISYA -> 1.0f
    }

    val moonVisibilityFactor = when (skyPhase) {
        SkyPhase.MAGHRIB_ISYA -> 1.0f
        else -> 0.0f
    }

    // Full Width Sky Hero Container
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(brush = skyGradient)
    ) {
        // Native Compose Canvas: Celestial Sun/Moon, Soft Clouds & Stars
        Canvas(
            modifier = Modifier.matchParentSize()
        ) {
            val w = size.width
            val h = size.height

            // 1. Draw Stars & Shooting Star for Night / Dawn / Sunset
            if (starVisibilityFactor > 0f) {
                stars.forEach { star ->
                    val rawWave = sin(animTime * star.speedFactor + star.phaseOffset)
                    val alphaMultiplier = 0.35f + 0.65f * ((rawWave + 1f) / 2f)
                    val starAlpha = (alphaMultiplier * starVisibilityFactor).coerceIn(0f, 1f)

                    if (starAlpha > 0.05f) {
                        val x = star.xRatio * w
                        val y = star.yRatio * h
                        val radius = star.baseRadiusDp.dp.toPx()

                        if (star.isBrightFocus && starAlpha > 0.5f) {
                            drawCircle(
                                color = Color.White.copy(alpha = starAlpha * 0.30f),
                                radius = radius * 2.2f,
                                center = Offset(x, y)
                            )
                        }

                        drawCircle(
                            color = Color.White.copy(alpha = starAlpha),
                            radius = radius,
                            center = Offset(x, y)
                        )
                    }
                }

                // Shooting Star Streak during Night
                if (skyPhase == SkyPhase.MAGHRIB_ISYA && shootingStarProgress in 0.15f..0.32f) {
                    val progressLocal = (shootingStarProgress - 0.15f) / 0.17f
                    val startX = w * 0.85f - progressLocal * (w * 0.45f)
                    val startY = h * 0.15f + progressLocal * (h * 0.20f)
                    val streakLength = 65.dp.toPx()
                    val streakAlpha = (sin(progressLocal * 3.14159f) * starVisibilityFactor).coerceIn(0f, 0.85f)

                    if (streakAlpha > 0.05f) {
                        drawLine(
                            color = Color.White.copy(alpha = streakAlpha),
                            start = Offset(startX, startY),
                            end = Offset(startX - streakLength, startY + streakLength * 0.5f),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                }
            }

            // 2. Draw Sun / Moon Celestial Object in Middle Zone Sky Space (Y = 145.dp to sit lower in open sky!)
            val celestialY = 145.dp.toPx() + celestialFloatDp.dp.toPx()

            when (skyPhase) {
                SkyPhase.SUBUH_FAJAR -> {
                    // Rising Sun on Morning Horizon
                    val sunX = w - 56.dp.toPx()
                    val sunRadius = 24.dp.toPx()

                    drawCircle(color = Color(0xFFFED7AA).copy(alpha = glowAlpha * 0.45f), radius = sunRadius * 2.6f, center = Offset(sunX, celestialY))
                    drawCircle(color = Color(0xFFFDBA74).copy(alpha = 0.65f), radius = sunRadius * 1.6f, center = Offset(sunX, celestialY))
                    drawCircle(color = Color(0xFFFEF3C7), radius = sunRadius, center = Offset(sunX, celestialY))
                }
                SkyPhase.PAGI_SIANG -> {
                    // Bright Daylight Sun
                    val sunX = w - 56.dp.toPx()
                    val sunRadius = 26.dp.toPx()

                    drawCircle(color = Color(0xFFFEF08A).copy(alpha = glowAlpha * 0.5f), radius = sunRadius * 2.5f, center = Offset(sunX, celestialY))
                    drawCircle(color = Color(0xFFFDE047).copy(alpha = 0.6f), radius = sunRadius * 1.5f, center = Offset(sunX, celestialY))
                    drawCircle(color = Color.White, radius = sunRadius, center = Offset(sunX, celestialY))
                }
                SkyPhase.ASAR_SENJA -> {
                    // Golden Sunset Sun
                    val sunX = w - 56.dp.toPx()
                    val sunRadius = 26.dp.toPx()

                    drawCircle(color = Color(0xFFF43F5E).copy(alpha = glowAlpha * 0.55f), radius = sunRadius * 2.8f, center = Offset(sunX, celestialY))
                    drawCircle(color = Color(0xFFF97316).copy(alpha = 0.65f), radius = sunRadius * 1.7f, center = Offset(sunX, celestialY))
                    drawCircle(color = Color(0xFFFDE047), radius = sunRadius, center = Offset(sunX, celestialY))
                }
                else -> {}
            }

            // 3. Draw Crescent Moon (MALAM)
            if (moonVisibilityFactor > 0f) {
                val moonCenterX = w - 56.dp.toPx()

                // Breathing Outer Halo Aura
                drawCircle(
                    color = Color(0xFFFBBF24).copy(alpha = glowAlpha * moonVisibilityFactor),
                    radius = 38.dp.toPx(),
                    center = Offset(moonCenterX, celestialY)
                )
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = 0.38f * moonVisibilityFactor),
                    radius = 28.dp.toPx(),
                    center = Offset(moonCenterX, celestialY)
                )

                // Crescent Moon Body
                drawCircle(
                    color = Color(0xFFFEF08A).copy(alpha = moonVisibilityFactor),
                    radius = 20.dp.toPx(),
                    center = Offset(moonCenterX, celestialY)
                )

                // Crescent Moon Cut Shadow
                drawCircle(
                    color = middleColor.copy(alpha = moonVisibilityFactor),
                    radius = 16.dp.toPx(),
                    center = Offset(moonCenterX - 8.dp.toPx(), celestialY - 4.dp.toPx())
                )
            }

            // 4. Draw Fluffy Drifting Clouds for PAGI, SIANG, SORE, MALAM
            val cloudColor = when (skyPhase) {
                SkyPhase.SUBUH_FAJAR -> Color.White.copy(alpha = 0.50f)
                SkyPhase.PAGI_SIANG -> Color.White.copy(alpha = 0.75f)
                SkyPhase.ASAR_SENJA -> Color(0xFFFECDD3).copy(alpha = 0.55f)
                SkyPhase.MAGHRIB_ISYA -> Color.White.copy(alpha = 0.18f)
            }

            val driftX1 = (cloudDriftRatio * (w + 160.dp.toPx())) - 80.dp.toPx()
            val driftX2 = ((cloudDriftRatio + 0.5f) % 1.0f * (w + 160.dp.toPx())) - 80.dp.toPx()

            // Cloud 1 in Middle Sky Space (Y = 132dp)
            drawFluffyCloud(
                centerX = driftX1,
                centerY = 132.dp.toPx(),
                scale = 1.0f,
                cloudColor = cloudColor
            )

            // Cloud 2 in Middle Sky Space (Y = 155dp)
            drawFluffyCloud(
                centerX = driftX2,
                centerY = 155.dp.toPx(),
                scale = 0.80f,
                cloudColor = cloudColor.copy(alpha = cloudColor.alpha * 0.75f)
            )
        }

        // 3-ZONE STRUCTURAL COLUMN
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 16.dp)
        ) {
            // ZONE 1: TOP BAR ROW (Location, Qibla, Settings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Location Pill Badge (Left)
                Surface(
                    onClick = onLocationClick,
                    shape = RoundedCornerShape(18.dp),
                    color = topPillBgColor,
                    contentColor = topPillContentColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Lokasi",
                            tint = topPillContentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = prayerSchedule?.location?.cityName ?: "Jakarta",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = topPillContentColor,
                            maxLines = 1
                        )
                    }
                }

                // Action Icon Buttons on the Right (Statistics, Qibla & Settings)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Statistics Icon Button
                    Surface(
                        onClick = onStatisticsClick,
                        shape = CircleShape,
                        color = topPillBgColor,
                        contentColor = topPillContentColor,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = "Statistik",
                                tint = topPillContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Qibla Direction Icon Button
                    Surface(
                        onClick = onQiblaClick,
                        shape = CircleShape,
                        color = topPillBgColor,
                        contentColor = topPillContentColor,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Explore,
                                contentDescription = "Kompas Kiblat",
                                tint = topPillContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Settings Gear Icon Button
                    Surface(
                        onClick = onSettingsClick,
                        shape = CircleShape,
                        color = topPillBgColor,
                        contentColor = topPillContentColor,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Setelan",
                                tint = topPillContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // ZONE 2: MIDDLE ZONE (DEDICATED SKY ILLUSTRATION SPACE = 105.dp)
            Spacer(modifier = Modifier.height(105.dp))

            // ZONE 3: BOTTOM ZONE (PRAYER COUNTDOWN & TIMELINE PROGRESS GROUP)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${liveCountdown.nextPrayerName} Dalam",
                        style = MaterialTheme.typography.labelMedium,
                        color = timerTitleColor,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    // 1-LINE HORIZONTAL LIVE COUNTDOWN ROW WITH SECONDS
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Text(
                            text = liveCountdown.hoursFormatted,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = timerNumberColor,
                            lineHeight = 34.sp
                        )
                        Text(
                            text = "j ",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = timerUnitColor,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        Text(
                            text = liveCountdown.minutesFormatted,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = timerNumberColor,
                            lineHeight = 34.sp
                        )
                        Text(
                            text = "m ",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = timerUnitColor,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        Text(
                            text = liveCountdown.secondsFormatted,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = timerNumberColor,
                            lineHeight = 34.sp
                        )
                        Text(
                            text = "d",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = timerUnitColor,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }

                // Next Prayer Time Display Box (Transparent Glassmorphism)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBgColor,
                    contentColor = cardPrayerTimeColor,
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = cardBorderColor,
                        shape = RoundedCornerShape(16.dp)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mosque,
                            contentDescription = null,
                            tint = cardIconTint,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = liveCountdown.nextPrayerName,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = cardPrayerNameColor
                            )
                            Text(
                                text = liveCountdown.nextPrayerTime,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = cardPrayerTimeColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Time Journey Progress Timeline Bar
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${liveCountdown.prevPrayerName} ${liveCountdown.prevPrayerTime.replace(" WIB", "")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = prevPrayerTextColor
                    )
                    Text(
                        text = "${liveCountdown.nextPrayerName} ${liveCountdown.nextPrayerTime.replace(" WIB", "")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = nextPrayerTextColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = progressIndicatorColor,
                    trackColor = progressTrackColor
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Preview
@Composable
private fun SkyHeroSectionPreview() {
    SkyHeroSection(
        prayerSchedule = null,
        onLocationClick = {},
        onQiblaClick = {},
        onSettingsClick = {}
    )
}
