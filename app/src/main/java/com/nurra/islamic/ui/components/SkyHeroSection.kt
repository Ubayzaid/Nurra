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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nurra.islamic.model.DailyPrayerSchedule
import com.nurra.islamic.viewmodel.LiveCountdownState
import java.util.Calendar
import kotlin.math.sin
import kotlin.random.Random

enum class SkyPhase {
    SUBUH_FAJAR,   // 03:00 - 05:59 (Fajr / Dawn)
    PAGI_SIANG,    // 06:00 - 14:59 (Daylight / Noon)
    ASAR_SENJA,    // 15:00 - 18:30 (Sunset / Dusk)
    MAGHRIB_ISYA   // 18:31 - 02:59 (Night / Isha)
}

private data class StarData(
    val xRatio: Float,
    val yRatio: Float,
    val baseRadiusDp: Float,
    val phaseOffset: Float,
    val speedFactor: Float,
    val isBrightFocus: Boolean
)

@Composable
fun SkyHeroSection(
    prayerSchedule: DailyPrayerSchedule?,
    liveCountdown: LiveCountdownState = LiveCountdownState(),
    onLocationClick: () -> Unit,
    onQiblaClick: () -> Unit,
    overrideSkyPhase: SkyPhase? = null,
    modifier: Modifier = Modifier
) {
    // Current Sky Phase based on local hour
    val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val skyPhase = overrideSkyPhase ?: when (currentHour) {
        in 3..5 -> SkyPhase.SUBUH_FAJAR
        in 6..14 -> SkyPhase.PAGI_SIANG
        in 15..18 -> SkyPhase.ASAR_SENJA
        else -> SkyPhase.MAGHRIB_ISYA
    }

    // Fixed deterministic star distribution (40 stars)
    val stars = remember {
        val r = Random(1337)
        List(40) { index ->
            StarData(
                xRatio = r.nextFloat(),
                yRatio = r.nextFloat() * 0.82f,
                baseRadiusDp = 1.2f + r.nextFloat() * 2.2f,
                phaseOffset = r.nextFloat() * 6.28f,
                speedFactor = 0.8f + r.nextFloat() * 1.5f,
                isBrightFocus = index % 7 == 0
            )
        }
    }

    // Infinite transitions for sky elements
    val infiniteTransition = rememberInfiniteTransition(label = "SkyHeroInfiniteTransition")

    // Time progress (0..2PI) for smooth organic wave twinkling
    val animTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SkyAnimTime"
    )

    // Breathing Crescent Moon Aura
    val moonGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "MoonGlowAlpha"
    )

    // Micro Vertical Float for Moon (1.5dp)
    val moonFloatDp by infiniteTransition.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "MoonFloatDp"
    )

    // Occasional Shooting Star Progress (0..1f over 8 seconds)
    val shootingStarProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ShootingStarProgress"
    )

    // Dynamic Time-Based Sky Gradient Colors
    val targetTopColor = when (skyPhase) {
        SkyPhase.SUBUH_FAJAR -> Color(0xFF0F172A)  // Deep Midnight Slate
        SkyPhase.PAGI_SIANG -> Color(0xFF0284C7)   // Deep Sky Blue
        SkyPhase.ASAR_SENJA -> Color(0xFF1E1B4B)   // Sunset Purple
        SkyPhase.MAGHRIB_ISYA -> Color(0xFF030712)  // Pure Twilight Pitch Black
    }

    val targetMiddleColor = when (skyPhase) {
        SkyPhase.SUBUH_FAJAR -> Color(0xFF1E293B)
        SkyPhase.PAGI_SIANG -> Color(0xFF0369A1)
        SkyPhase.ASAR_SENJA -> Color(0xFF9D174D)   // Warm Dusk Crimson
        SkyPhase.MAGHRIB_ISYA -> Color(0xFF0C1B33)
    }

    val targetBottomColor = when (skyPhase) {
        SkyPhase.SUBUH_FAJAR -> Color(0xFF1E3A8A)  // Dawn Horizon Blue
        SkyPhase.PAGI_SIANG -> Color(0xFF0F766E)   // Fresh Teal Atmosphere
        SkyPhase.ASAR_SENJA -> Color(0xFFB45309)   // Warm Amber Horizon
        SkyPhase.MAGHRIB_ISYA -> Color(0xFF0F172A)
    }

    val topColor by animateColorAsState(targetValue = targetTopColor, animationSpec = tween(1400), label = "TopSkyColor")
    val middleColor by animateColorAsState(targetValue = targetMiddleColor, animationSpec = tween(1400), label = "MidSkyColor")
    val bottomColor by animateColorAsState(targetValue = targetBottomColor, animationSpec = tween(1400), label = "BotSkyColor")

    val skyGradient = Brush.verticalGradient(
        colors = listOf(topColor, middleColor, bottomColor)
    )

    val starVisibilityFactor = when (skyPhase) {
        SkyPhase.SUBUH_FAJAR -> 0.45f
        SkyPhase.PAGI_SIANG -> 0.0f
        SkyPhase.ASAR_SENJA -> 0.35f
        SkyPhase.MAGHRIB_ISYA -> 1.0f
    }

    val moonVisibilityFactor = when (skyPhase) {
        SkyPhase.SUBUH_FAJAR -> 0.6f
        SkyPhase.PAGI_SIANG -> 0.0f
        SkyPhase.ASAR_SENJA -> 0.75f
        SkyPhase.MAGHRIB_ISYA -> 1.0f
    }

    // Smooth interpolated progress bar animation
    val animatedProgress by animateFloatAsState(
        targetValue = liveCountdown.progress,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "AnimatedTimelineProgress"
    )

    // Full Width Sky Hero Container (Starts at Y=0, true edge-to-edge status bar)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(brush = skyGradient)
    ) {
        // Celestial Canvas: Organic Twinkling Stars, Crescent Moon Breathing Glow, & Shooting Star
        Canvas(
            modifier = Modifier.matchParentSize()
        ) {
            // Draw Stars with unique phase offsets
            if (starVisibilityFactor > 0f) {
                stars.forEach { star ->
                    val rawWave = sin(animTime * star.speedFactor + star.phaseOffset)
                    val alphaMultiplier = 0.35f + 0.65f * ((rawWave + 1f) / 2f)
                    val starAlpha = (alphaMultiplier * starVisibilityFactor).coerceIn(0f, 1f)

                    if (starAlpha > 0.05f) {
                        val x = star.xRatio * size.width
                        val y = star.yRatio * size.height
                        val radius = star.baseRadiusDp.dp.toPx()

                        // Bright focus stars get an extra subtle halo
                        if (star.isBrightFocus && starAlpha > 0.5f) {
                            drawCircle(
                                color = Color.White.copy(alpha = starAlpha * 0.3f),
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

                // Occasional Shooting Star Streak (0.15..0.30 of 8s cycle)
                if (shootingStarProgress in 0.15f..0.32f) {
                    val progressLocal = (shootingStarProgress - 0.15f) / 0.17f
                    val startX = size.width * 0.85f - progressLocal * (size.width * 0.45f)
                    val startY = size.height * 0.12f + progressLocal * (size.height * 0.22f)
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

            // Draw Sun Aura if Daytime
            if (skyPhase == SkyPhase.PAGI_SIANG) {
                val sunX = size.width - 60.dp.toPx()
                val sunY = 75.dp.toPx()
                drawCircle(
                    color = Color(0xFFFDE047).copy(alpha = 0.28f),
                    radius = 48.dp.toPx(),
                    center = Offset(sunX, sunY)
                )
                drawCircle(
                    color = Color(0xFFFEF08A),
                    radius = 24.dp.toPx(),
                    center = Offset(sunX, sunY)
                )
            }

            // Draw Crescent Moon with Breathing Glow Aura & Floating Offset
            if (moonVisibilityFactor > 0f) {
                val moonCenterX = size.width - 64.dp.toPx()
                val moonCenterY = size.height * 0.46f + moonFloatDp.dp.toPx()

                // Breathing Outer Halo Aura
                drawCircle(
                    color = Color(0xFFFBBF24).copy(alpha = moonGlowAlpha * moonVisibilityFactor),
                    radius = 42.dp.toPx(),
                    center = Offset(moonCenterX, moonCenterY)
                )
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = 0.38f * moonVisibilityFactor),
                    radius = 30.dp.toPx(),
                    center = Offset(moonCenterX, moonCenterY)
                )

                // Crescent Moon Body
                drawCircle(
                    color = Color(0xFFFEF08A).copy(alpha = moonVisibilityFactor),
                    radius = 22.dp.toPx(),
                    center = Offset(moonCenterX, moonCenterY)
                )

                // Crescent Moon Cut Shadow
                drawCircle(
                    color = middleColor.copy(alpha = moonVisibilityFactor),
                    radius = 18.dp.toPx(),
                    center = Offset(moonCenterX - 9.dp.toPx(), moonCenterY - 5.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top Bar Row: Location Pill & Qibla Pill stacked vertically on the Left side
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Location Pill Badge (Top)
                    Surface(
                        onClick = onLocationClick,
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Black.copy(alpha = 0.30f),
                        contentColor = Color.White
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Lokasi",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = prayerSchedule?.location?.cityName ?: "Jakarta",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    // Qibla Direction Pill Badge (Below Location)
                    Surface(
                        onClick = onQiblaClick,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Explore,
                                contentDescription = "Arah Kiblat",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Arah Kiblat",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Hero Countdown Display (Real-Time Hours : Minutes : Seconds)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${liveCountdown.nextPrayerName} Dalam",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.90f),
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // 1-LINE HORIZONTAL LIVE COUNTDOWN ROW WITH SECONDS (Tabular Figures to prevent text jump)
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Text(
                            text = liveCountdown.hoursFormatted,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            lineHeight = 34.sp
                        )
                        Text(
                            text = "j ",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        Text(
                            text = liveCountdown.minutesFormatted,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            lineHeight = 34.sp
                        )
                        Text(
                            text = "m ",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        Text(
                            text = liveCountdown.secondsFormatted,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            lineHeight = 34.sp
                        )
                        Text(
                            text = "d",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }

                // Next Prayer Time Display
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.30f),
                    contentColor = Color.White,
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.30f),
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
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = liveCountdown.nextPrayerName,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = liveCountdown.nextPrayerTime,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = Color.White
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
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "${liveCountdown.nextPrayerName} ${liveCountdown.nextPrayerTime.replace(" WIB", "")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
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
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = Color.White.copy(alpha = 0.30f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
