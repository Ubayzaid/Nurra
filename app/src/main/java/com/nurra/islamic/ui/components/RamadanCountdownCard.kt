package com.nurra.islamic.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private fun calculateRamadanDaysInfo(): Triple<Int, String, Boolean> {
    val zoneId = ZoneId.of("Asia/Jakarta")
    val today = LocalDate.now(zoneId)

    // Approximations for upcoming Ramadan start dates:
    // 1446 H: ~1 Maret 2025
    // 1447 H: ~18 Februari 2026
    // 1448 H: ~8 Februari 2027
    // 1449 H: ~28 Januari 2028
    val r1446Start = LocalDate.of(2025, 3, 1)
    val r1446End = r1446Start.plusDays(29)

    val r1447Start = LocalDate.of(2026, 2, 18)
    val r1447End = r1447Start.plusDays(29)

    val r1448Start = LocalDate.of(2027, 2, 8)
    val r1448End = r1448Start.plusDays(29)

    val formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("id", "ID"))

    return when {
        // Currently in Ramadan 1446 H
        !today.isBefore(r1446Start) && !today.isAfter(r1446End) -> {
            val dayNumber = ChronoUnit.DAYS.between(r1446Start, today).toInt() + 1
            Triple(dayNumber, "1446 H", true)
        }
        // Currently in Ramadan 1447 H
        !today.isBefore(r1447Start) && !today.isAfter(r1447End) -> {
            val dayNumber = ChronoUnit.DAYS.between(r1447Start, today).toInt() + 1
            Triple(dayNumber, "1447 H", true)
        }
        // Currently in Ramadan 1448 H
        !today.isBefore(r1448Start) && !today.isAfter(r1448End) -> {
            val dayNumber = ChronoUnit.DAYS.between(r1448Start, today).toInt() + 1
            Triple(dayNumber, "1448 H", true)
        }
        // Before 1446 H
        today.isBefore(r1446Start) -> {
            val days = ChronoUnit.DAYS.between(today, r1446Start).toInt().coerceAtLeast(0)
            Triple(days, r1446Start.format(formatter), false)
        }
        // Before 1447 H
        today.isBefore(r1447Start) -> {
            val days = ChronoUnit.DAYS.between(today, r1447Start).toInt().coerceAtLeast(0)
            Triple(days, r1447Start.format(formatter), false)
        }
        // Before 1448 H
        today.isBefore(r1448Start) -> {
            val days = ChronoUnit.DAYS.between(today, r1448Start).toInt().coerceAtLeast(0)
            Triple(days, r1448Start.format(formatter), false)
        }
        else -> {
            val r1449Start = LocalDate.of(2028, 1, 28)
            val days = ChronoUnit.DAYS.between(today, r1449Start).toInt().coerceAtLeast(0)
            Triple(days, r1449Start.format(formatter), false)
        }
    }
}

@Composable
fun RamadanCountdownCard(
    onNavigateToImsakiyah: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (daysLeft, targetDateFormatted, isRamadanActive) = remember {
        calculateRamadanDaysInfo()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header Row with Title & Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.NightsStay,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = if (isRamadanActive) "Bulan Suci Ramadan" else "Menuju Ramadan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isRamadanActive) "Ramadan Hari Ke-$daysLeft ($targetDateFormatted)" else "Perkiraan Awal • $targetDateFormatted",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ) {
                    Text(
                        text = "Perkiraan",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Highlight Box with Days Countdown
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.40f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (isRamadanActive) "Selamat Menjalankan Ibadah Puasa" else "Hitung Mundur Awal Ramadan",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isRamadanActive) "Hari Ke-$daysLeft Ramadan" else "$daysLeft Hari Lagi",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "* Penetapan awal Ramadan resmi mengikuti hasil sidang isbat Kementerian Agama RI.",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Action Button: Lihat Imsakiyah
            Button(
                onClick = onNavigateToImsakiyah,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.NightsStay,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Lihat Jadwal Imsakiyah",
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
